// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.resource;

import java.io.File;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.logging.Logger;

import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import dev.raskol.classes.RaskolClasses;
import dev.raskol.classes.ability.WarlockAbilities;
import dev.raskol.classes.attribute.Hp;
import dev.raskol.classes.classsystem.ClassProvider;
import dev.raskol.classes.classsystem.PlayerClass;
import dev.raskol.classes.config.RaskolConfig;
import dev.raskol.classes.event.CustomHealEvent;
import dev.raskol.classes.spec.Spec;
import dev.raskol.classes.spec.service.Spec2Service;
import dev.raskol.classes.storage.SafeStorage;

/**
 * Ресурсы классов (Ярость/Концентрация/Свет/Мана/Энергия/Скверна), по умолчанию 0–100.
 * 1.14.7 (P1-1): ресурс-он-хил через CustomHealEvent.
 * 1.14.8 (Волна 6.3b, P0-5-01): quit не пишет файл синхронно.
 * 1.14.12 (Волна 12A, P0-3-02): overflow-тик Скверны через Hp.max.
 * 1.14.13 (Волна 13D, финал, P0-4-05): switch по PlayerClass.RegenModel (OCP).
 * 1.15.5 (аудит 2.6-78): markResetOnJoin — оффлайн-смена класса (LuckPermsBackend)
 *         помечает игрока; onJoin обнуляет шкалу ВМЕСТО восстановления старого значения
 *         из resources.yml. Без флага поведение прежнее (restore из store).
 */
public final class ResourceService implements Listener {

    private static final Logger LOGGER = Logger.getLogger("RaskolClasses");
    private static final double MAX_VALUE = 100.0;
    private static final long DEBUFF_PURGE_TICKS = 600L;
    private static final String PENDING_RESETS_PATH = "pending-resets";

    private final RaskolClasses plugin;
    private final RaskolConfig config;
    private final ClassProvider classProvider;
    private final Map<UUID, ResourceState> states = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastGainMs = new ConcurrentHashMap<>();
    private final java.util.Set<UUID> resetOnJoin = ConcurrentHashMap.newKeySet();
    private final java.util.Set<UUID> deferredJoinRestores = ConcurrentHashMap.newKeySet();
    private final java.util.Set<UUID> restoredPlayers = ConcurrentHashMap.newKeySet();
    private final Map<UUID, Long> resetGenerations = new ConcurrentHashMap<>();
    private final File file;
    private final YamlConfiguration store;

    private long tickCounter = 0L;

    public ResourceService(RaskolClasses plugin, RaskolConfig config, ClassProvider classProvider) {
        this.plugin = plugin;
        this.config = config;
        this.classProvider = classProvider;
        this.file = new File(plugin.getDataFolder(), "resources.yml");
        this.store = SafeStorage.loadWithFallback(file, LOGGER);
        ConfigurationSection pendingResets = store.getConfigurationSection(PENDING_RESETS_PATH);
        if (pendingResets != null) {
            for (String key : pendingResets.getKeys(false)) {
                try {
                    UUID uuid = UUID.fromString(key);
                    if (pendingResets.getBoolean(key, false)) {
                        resetOnJoin.add(uuid);
                        resetGenerations.put(uuid, 1L);
                    }
                } catch (IllegalArgumentException ex) {
                    LOGGER.warning("resources.yml: некорректный UUID в pending-resets: " + key);
                }
            }
        }
    }

    /**
     * 1.15.5 (аудит 2.6-78): пометить игрока на обнуление шкалы при входе
     * (класс сменился оффлайн — старое значение ресурса не восстанавливаем).
     */
    public void markResetOnJoin(UUID uuid) {
        markResetOnJoinAndPersist(uuid);
    }

    /** Помечает оффлайн-смену класса и возвращает подтверждение записи pending-reset marker. */
    public CompletableFuture<Boolean> markResetOnJoinAndPersist(UUID uuid) {
        if (uuid == null) {
            return CompletableFuture.completedFuture(false);
        }
        markResetIntent(uuid);
        return persistResetMarkerOnMainThread(uuid);
    }

    /**
     * 1.14.4 (3B): состояние ресурса с актуальным потолком из spec2-агрегата.
     */
    public ResourceState stateOf(UUID uuid) {
        ResourceState state = states.computeIfAbsent(uuid, ignored -> new ResourceState());
        Player player = Bukkit.getPlayer(uuid);
        PlayerClass playerClass = player == null ? null : classProvider.getClassOf(player);
        state.setCeiling(effectiveMax(uuid, playerClass));
        return state;
    }

    /**
     * Возвращает read-only проекцию ресурса без создания ResourceState и без изменения его потолка.
     * Если состояние игрока ещё не загружено, возвращает Optional.empty вместо фиктивного нуля.
     */
    public Optional<ResourceSnapshot> readSnapshot(UUID uuid, PlayerClass playerClass) {
        java.util.Objects.requireNonNull(uuid, "uuid");
        ResourceState state = states.get(uuid);
        if (state == null) {
            return Optional.empty();
        }
        double effectiveMax = effectiveMax(uuid, playerClass);
        double current = state.getValue();
        if (!Double.isFinite(current) || current < 0.0) {
            throw new IllegalStateException("ResourceState содержит некорректное значение для " + uuid);
        }
        current = Math.min(current, effectiveMax);
        long combatWindowMillis =
                playerClass == null ? 0L : Math.max(0L, config.combatWindowSeconds(playerClass)) * 1000L;
        boolean inCombat = combatWindowMillis > 0L && state.isInCombat(combatWindowMillis);
        return Optional.of(new ResourceSnapshot(current, effectiveMax, inCombat));
    }

    private double effectiveMax(UUID uuid, PlayerClass playerClass) {
        Spec2Service specializationService = plugin.getSpec2Service();
        double maxBonus = specializationService == null ? 0.0 : specializationService.resourceMaxBonus(uuid);
        if (!Double.isFinite(maxBonus) || maxBonus < 0.0) {
            maxBonus = 0.0;
        }
        Player player = Bukkit.getPlayer(uuid);
        if (player != null && plugin.getItems() != null) {
            PlayerClass resolvedClass = playerClass != null ? playerClass : classProvider.getClassOf(player);
            dev.raskol.classes.item.model.ItemStat maxStat = resolvedClass == PlayerClass.WARRIOR
                    ? dev.raskol.classes.item.model.ItemStat.MAX_RAGE
                    : resolvedClass == PlayerClass.ROGUE || resolvedClass == PlayerClass.HUNTER
                            ? dev.raskol.classes.item.model.ItemStat.MAX_ENERGY
                            : dev.raskol.classes.item.model.ItemStat.MAX_MANA;
            double itemBonus = plugin.getItems().value(uuid, maxStat);
            if (Double.isFinite(itemBonus) && itemBonus > 0.0) {
                maxBonus += itemBonus;
            }
        }
        double effectiveMax = MAX_VALUE + maxBonus;
        if (!Double.isFinite(effectiveMax) || effectiveMax <= 0.0) {
            throw new IllegalStateException("Не удалось вычислить эффективный максимум ресурса для " + uuid);
        }
        return effectiveMax;
    }

    /** Неизменяемая read-модель ресурса для потребителей отображения. */
    public record ResourceSnapshot(double current, double effectiveMax, boolean inCombat) {
        public ResourceSnapshot {
            if (!Double.isFinite(current) || current < 0.0) {
                throw new IllegalArgumentException("current должен быть конечным неотрицательным числом");
            }
            if (!Double.isFinite(effectiveMax) || effectiveMax <= 0.0 || current > effectiveMax) {
                throw new IllegalArgumentException("Некорректный effectiveMax/current ресурса");
            }
        }
    }

    public double getValue(UUID uuid) {
        return stateOf(uuid).getValue();
    }

    public boolean consume(UUID uuid, double amount) {
        return stateOf(uuid).consume(amount);
    }

    public void refund(UUID uuid, double amount) {
        stateOf(uuid).add(amount);
    }

    public void add(UUID uuid, double amount) {
        stateOf(uuid).add(amount);
    }

    /**
     * Сброс ресурса после фактической смены класса. Маркер записывается до
     * следующего входа/выхода, чтобы рестарт сервера не восстановил старую шкалу.
     */
    public void clear(UUID uuid) {
        clearAndPersist(uuid);
    }

    /** Сбрасывает ресурс и возвращает подтверждение записи маркера до фиксации class baseline. */
    public CompletableFuture<Boolean> clearAndPersist(UUID uuid) {
        if (uuid == null) {
            return CompletableFuture.completedFuture(false);
        }
        markResetIntent(uuid);
        clearRuntimeState(uuid);
        return persistResetMarkerOnMainThread(uuid);
    }

    private void clearRuntimeState(UUID uuid) {
        restoredPlayers.remove(uuid);
        states.remove(uuid);
        lastGainMs.remove(uuid);
    }

    private void markResetIntent(UUID uuid) {
        restoredPlayers.remove(uuid);
        resetOnJoin.add(uuid);
        resetGenerations.merge(uuid, 1L, Long::sum);
    }

    private long resetGeneration(UUID uuid) {
        return resetGenerations.computeIfAbsent(uuid, ignored -> 1L);
    }

    private void completeResetIntent(UUID uuid, long expectedGeneration) {
        if (resetGenerations.getOrDefault(uuid, 0L) == expectedGeneration) {
            resetOnJoin.remove(uuid);
        }
    }

    private void restoreResetIntent(UUID uuid) {
        resetOnJoin.add(uuid);
        store.set(PENDING_RESETS_PATH + "." + uuid, true);
    }

    private CompletableFuture<Boolean> persistResetMarkerOnMainThread(UUID uuid) {
        if (Bukkit.isPrimaryThread()) {
            return persistResetMarker(uuid);
        }
        CompletableFuture<Boolean> result = new CompletableFuture<>();
        try {
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                try {
                    persistResetMarker(uuid).whenComplete((saved, error) -> complete(result, saved, error));
                } catch (RuntimeException exception) {
                    result.completeExceptionally(exception);
                }
            });
        } catch (RuntimeException exception) {
            result.completeExceptionally(exception);
        }
        return result;
    }

    private CompletableFuture<Boolean> persistResetMarker(UUID uuid) {
        resetOnJoin.add(uuid);
        resetGenerations.putIfAbsent(uuid, 1L);
        store.set(uuid.toString(), null);
        store.set(PENDING_RESETS_PATH + "." + uuid, true);
        return persistAsync("маркер сброса ресурса для " + uuid, null);
    }

    private void runOnMainThread(Runnable action) {
        if (Bukkit.isPrimaryThread()) {
            action.run();
        } else {
            plugin.getServer().getScheduler().runTask(plugin, action);
        }
    }

    /**
     * Формирует YAML-снимок на основном потоке и передаёт в общий последовательный writer.
     * Фоновый поток получает только неизменяемую строку и файл.
     */
    private CompletableFuture<Boolean> persistAsync(String operation, Consumer<Boolean> completion) {
        String snapshot = store.saveToString();
        CompletableFuture<Boolean> result = new CompletableFuture<>();
        persistResourceSnapshot(plugin.storageWriter(), file, snapshot).whenComplete((saved, error) -> {
            boolean successful = error == null && Boolean.TRUE.equals(saved);
            if (!successful) {
                LOGGER.severe("Не удалось асинхронно сохранить resources.yml (" + operation
                        + "); состояние останется доступным для следующего сохранения");
            }
            result.complete(successful);
            if (completion != null) {
                try {
                    runOnMainThread(() -> completion.accept(successful));
                } catch (RuntimeException exception) {
                    LOGGER.severe(
                            "Не удалось обработать результат сохранения resources.yml: " + exception.getMessage());
                }
            }
        });
        return result;
    }

    static CompletableFuture<Boolean> persistResourceSnapshot(
            dev.raskol.classes.storage.AsyncStorageWriter writer, File file, String snapshot) {
        return writer.submit(file, snapshot);
    }

    private static void complete(CompletableFuture<Boolean> target, Boolean saved, Throwable error) {
        if (error != null) {
            target.completeExceptionally(error);
        } else {
            target.complete(Boolean.TRUE.equals(saved));
        }
    }

    public void saveAll() {
        java.util.Set<UUID> onlinePlayers = new java.util.HashSet<>();
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            onlinePlayers.add(player.getUniqueId());
        }
        Map<UUID, Long> resolvedMarkers =
                ResourceResetPersistence.prepareSave(store, states, resetOnJoin, onlinePlayers, resetGenerations);
        persistAsync("пакетное сохранение ресурсов", successful -> {
            if (successful) {
                ResourceResetPersistence.completeSave(resolvedMarkers, resetOnJoin, resetGenerations);
            } else {
                ResourceResetPersistence.restoreAfterFailedSave(resolvedMarkers, store, resetOnJoin);
                LOGGER.severe("Маркеры сброса ресурсов восстановлены в памяти для следующей попытки сохранения");
            }
        });
    }

    /** Не позволяет обычному join-handler восстановить ресурс до завершения Class Lock. */
    public void deferJoinRestore(UUID uuid) {
        if (uuid != null) {
            deferredJoinRestores.add(uuid);
        }
    }

    /** Снимает gate, если игрок успел выйти до завершения асинхронной сверки. */
    public void cancelDeferredJoinRestore(UUID uuid) {
        if (uuid != null) {
            deferredJoinRestores.remove(uuid);
        }
    }

    /** Завершает отложенное восстановление после class baseline/Spec2 reconciliation. */
    public void restoreDeferredJoin(Player player) {
        if (player == null) {
            return;
        }
        deferredJoinRestores.remove(player.getUniqueId());
        restorePlayer(player);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        if (deferredJoinRestores.contains(uuid)) {
            return;
        }
        restorePlayer(event.getPlayer());
    }

    private void restorePlayer(Player player) {
        UUID uuid = player.getUniqueId();
        if (!restoredPlayers.add(uuid)) {
            return;
        }
        String key = uuid.toString();
        // 1.15.5 (аудит 2.6-78): класс сменился оффлайн — шкала стартует с нуля
        if (resetOnJoin.contains(uuid) || store.getBoolean(PENDING_RESETS_PATH + "." + uuid, false)) {
            long resetGeneration = resetGeneration(uuid);
            clearRuntimeState(uuid);
            restoredPlayers.add(uuid);
            store.set(key, null);
            store.set(PENDING_RESETS_PATH + "." + uuid, null);
            persistAsync("завершение сброса ресурса при входе " + uuid, successful -> {
                if (successful) {
                    completeResetIntent(uuid, resetGeneration);
                } else {
                    restoreResetIntent(uuid);
                    LOGGER.severe("Маркер сброса ресурса при входе " + uuid + " восстановлен для следующей попытки");
                }
            });
            return;
        }
        ResourceState st = stateOf(uuid);
        if (store.isSet(key)) {
            double v = Math.max(0.0, store.getDouble(key, 0.0));
            st.setValue(v);
        }
    }

    /**
     * 1.14.8-fix (Волна 6.3b, P0-5-01): синхронная запись файла на выходе убрана.
     */
    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        restoredPlayers.remove(uuid);
        store.set(uuid.toString(), stateOf(uuid).getValue());
        boolean pendingReset = resetOnJoin.contains(uuid);
        long resetGeneration = pendingReset ? resetGeneration(uuid) : -1L;
        if (pendingReset) {
            store.set(PENDING_RESETS_PATH + "." + uuid, null);
        }
        persistAsync("выход игрока " + uuid, successful -> {
            if (pendingReset) {
                if (successful) {
                    completeResetIntent(uuid, resetGeneration);
                } else {
                    restoreResetIntent(uuid);
                }
            }
        });
        clearRuntimeState(uuid);
    }

    private Spec spec2Spec(UUID uuid) {
        Spec2Service svc = plugin.getSpec2Service();
        if (svc == null) {
            return null;
        }
        String main = svc.mainSpec(uuid);
        return main == null ? null : Spec.fromId(main);
    }

    /** Выполняет один цикл регенерации и обслуживания ресурсов. */
    public void tick() {
        tickCounter++;
        if (tickCounter % DEBUFF_PURGE_TICKS == 0) {
            WarlockAbilities.purgeStaleDebuffs();
        }
        Spec2Service svc = plugin.getSpec2Service();
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            UUID uuid = player.getUniqueId();
            PlayerClass pc = classProvider.getClassOf(player);
            if (pc == null) {
                continue;
            }
            ResourceState st = stateOf(uuid);
            long windowMs = config.combatWindowSeconds(pc) * 1000L;
            boolean inCombat = st.isInCombat(windowMs);
            Spec spec = spec2Spec(uuid);

            // 1.14.13 (Волна 13D, финал, 4-05): switch по МОДЕЛИ регена, а не по классу.
            double rate;
            switch (pc.regenModel()) {
                case COMBAT_PAUSE -> rate = inCombat ? 0.0 : config.resourceRegen(pc);
                case TIERED -> {
                    double v = st.getValue();
                    rate = v < 25
                            ? config.mageRegenTier1()
                            : v < 50
                                    ? config.mageRegenTier2()
                                    : v < 75 ? config.mageRegenTier3() : config.mageRegenTier4();
                }
                case FLOOR_DECAY -> {
                    double v = st.getValue();
                    double floor = config.warlockResourceFloor();
                    if (floor > 0.0 && v < floor) {
                        rate = config.warlockResourceFloorRegen();
                    } else if (v > floor && !inCombat) {
                        rate = (spec == Spec.DEMONOLOGY)
                                ? plugin.getConfig().getDouble("classes.WARLOCK.specs.demonology.decay", -2.0)
                                : config.warlockResourceDecay();
                    } else {
                        rate = 0.0;
                    }
                }
                default -> rate = config.resourceRegen(pc); // PLAIN: PRIEST, ROGUE
            }
            if (rate > 0 && plugin.getItems() != null)
                rate += plugin.getItems().value(uuid, dev.raskol.classes.item.model.ItemStat.RESOURCE_REGEN);
            // 1.14.0 (Б7): regen-бонусы только из spec2-агрегата (узлы regen)
            if (svc != null) {
                rate += svc.regenBonus(uuid);
            }
            // 1.14.4 (3B): множитель положительного rate из spec2 (узлы resource_regen_pct).
            if (rate > 0.0 && svc != null) {
                double regenPct = svc.resourceRegenPercent(uuid);
                if (Double.isFinite(regenPct) && regenPct > 0.0) {
                    rate *= (1.0 + regenPct / 100.0);
                }
            }

            // 1.14.13 (Волна 13D, финал): кламп пола — по модели FLOOR_DECAY
            if (pc.regenModel() == PlayerClass.RegenModel.FLOOR_DECAY) {
                double floor = config.warlockResourceFloor();
                double v = st.getValue();
                double next = v + rate;
                if (rate < 0.0 && v >= floor && next < floor) {
                    next = floor;
                }
                if (rate > 0.0 && v <= floor && next > floor) {
                    next = floor;
                }
                st.setValue(next);
            } else if (rate != 0.0) {
                st.tickDelta(rate);
            }

            // 1.14.12 (Волна 12A, 3-02) + 1.14.13: carrier через Hp.max; overflow по FLOOR_DECAY.
            if (pc.regenModel() == PlayerClass.RegenModel.FLOOR_DECAY
                    && st.getValue() >= config.warlockThresholdOverflow()) {
                double carrier = Hp.max(player);
                double tickDmg = carrier * 0.01;
                double newHp = Math.max(1.0, player.getHealth() - tickDmg);
                player.setHealth(newHp);
            }
        }
    }

    private boolean gainAllowed(UUID uuid) {
        long now = System.currentTimeMillis();
        Long prev = lastGainMs.get(uuid);
        if (prev != null && now - prev < 1000L) {
            return false;
        }
        lastGainMs.put(uuid, now);
        return true;
    }

    private boolean isFarmPair(Player damager, Entity victim) {
        if (!(victim instanceof Player victimPlayer)) {
            return false;
        }
        if (victimPlayer.getUniqueId().equals(damager.getUniqueId())) {
            return true;
        }
        return !plugin.getCombat().canHit(damager, victimPlayer);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamageByEntity(EntityDamageByEntityEvent event) {
        Player damager = resolvePlayer(event.getDamager());
        if (damager != null) {
            boolean farm = isFarmPair(damager, event.getEntity());
            if (!farm) {
                stateOf(damager.getUniqueId()).markCombat();
                PlayerClass pc = classProvider.getClassOf(damager);
                if (pc != null) {
                    double onDeal = config.resourceOnDeal(pc);
                    if (onDeal != 0.0 && gainAllowed(damager.getUniqueId())) {
                        stateOf(damager.getUniqueId()).add(onDeal);
                    }
                }
            }
        }
        if (event.getEntity() instanceof Player victim) {
            boolean farm = damager != null && isFarmPair(damager, victim);
            if (!farm) {
                stateOf(victim.getUniqueId()).markCombat();
                PlayerClass pc = classProvider.getClassOf(victim);
                if (pc != null) {
                    double onTake = config.resourceOnTake(pc);
                    if (onTake != 0.0 && gainAllowed(victim.getUniqueId())) {
                        stateOf(victim.getUniqueId()).add(onTake);
                    }
                }
            }
        }
    }

    /**
     * 1.14.7 (Sprint 2, P1-1): ресурс-он-хил через CustomHealEvent.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCustomHeal(CustomHealEvent event) {
        Player healer = event.getHealer();
        if (healer == null || event.getAmount() <= 0.0) {
            return;
        }
        PlayerClass pc = classProvider.getClassOf(healer);
        if (pc == null) {
            return;
        }
        double onHeal = config.resourceOnHeal(pc);
        if (onHeal != 0.0 && gainAllowed(healer.getUniqueId())) {
            stateOf(healer.getUniqueId()).add(onHeal);
        }
    }

    /**
     * OnKill-ресурс: привязан к WARLOCK (конфиг-ключ warlockResourceOnKill).
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityDeath(EntityDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity == null || entity.getWorld() == null) {
            return;
        }
        org.bukkit.Location deathLoc = entity.getLocation();
        double radiusSq = 10.0 * 10.0;
        for (Player player : entity.getWorld().getPlayers()) {
            PlayerClass pc = classProvider.getClassOf(player);
            if (pc != PlayerClass.WARLOCK) {
                continue;
            }
            if (player.getLocation().distanceSquared(deathLoc) <= radiusSq) {
                double onKill = config.warlockResourceOnKill();
                if (onKill != 0.0 && gainAllowed(player.getUniqueId())) {
                    stateOf(player.getUniqueId()).markCombat();
                    stateOf(player.getUniqueId()).add(onKill);
                }
            }
        }
    }

    private Player resolvePlayer(Entity damager) {
        if (damager instanceof Player p) {
            return p;
        }
        if (damager instanceof Projectile proj && proj.getShooter() instanceof Player p) {
            return p;
        }
        return null;
    }
}
