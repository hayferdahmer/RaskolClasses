// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.hud;

import java.io.File;
import java.util.Locale;
import java.util.Map;
import java.util.OptionalLong;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

import org.bukkit.GameMode;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.EquipmentSlotGroup;

import dev.raskol.classes.RaskolClasses;
import dev.raskol.classes.ability.WarlockAbilities;
import dev.raskol.classes.attribute.AttributeMath;
import dev.raskol.classes.attribute.AttributeService;
import dev.raskol.classes.attribute.AttributeType;
import dev.raskol.classes.bootstrap.runtime.PlayerCallbackRuntimeOwner;
import dev.raskol.classes.classsystem.PlayerClass;
import dev.raskol.classes.config.RaskolConfig;
import dev.raskol.classes.event.CustomHealEvent;
import dev.raskol.classes.hud.channel.HudChannel;
import dev.raskol.classes.hud.channel.HudChannelCoordinator;
import dev.raskol.classes.hud.snapshot.WidgetFrame;
import dev.raskol.classes.resource.ResourceState;
import dev.raskol.classes.storage.DirtyStorageState;
import dev.raskol.classes.storage.SafeStorage;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

/**
 * 1.9.3-r: математика единиц HP живёт в AttributeService; здесь HUD, реген, персист.
 * 1.14.1: heal(target, amount, healer) + CustomHealEvent; saveAll() для onDisable.
 * 1.14.3 (3B): кэш дельты max-health-модификатора (нет сетевого спама).
 * 1.14.4-fix2: ОТЛОЖЕННОЕ восстановление HP на join (pendingRestore), т.к. LuckPerms
 *         отдаёт класс позже PlayerJoinEvent; иначе formula=100 и HP съедались релогом.
 * 1.14.6-fix (Спринт 1, P0-8d): onQuit НЕ перезаписывает health.yml, если pendingRestore
 *         ещё не применился (applies==0): ранее релог в первые ~5 с писал в файл
 *         неподтверждённый (клампнутый к 100) ratio и портил сохранённое здоровье.
 * 1.14.7 (Спринт 4, P1-7): дисковый IO health.yml переведён на dirty-flush.
 *         saveHealth() обновляет in-memory healthStore и помечает игрока dirty;
 *         flushDirty() пишет файл один раз при наличии dirty — периодически
 *         (storage.health-flush-seconds, дефолт 60) и при onDisable (saveAll).
 *         onQuit с применённым restore делает одиночный flush для надёжности
 *         против краша; onQuit до restore (applies==0) по-прежнему не пишет файл.
 * 1.14.7 (Спринт 4, P1-8): шкала ресурса в unified-actionbar нормируется на
 *         ResourceState.getEffectiveMax(), а не на константу MAX_VALUE=100.
 *         Текст рядом с баром показывает «res/effectiveMax» вместо «res/100»;
 *         gradientBar клампует fraction в [0,1], поэтому ресурс выше 100
 *         (через узлы resource_max + setCeiling) корректно растягивает бар.
 * 1.14.12 (Sprint 8, Волна 12C, P0-6-06): logger.warning с ключом конфига
 *         вместо пустого catch (IllegalArgumentException ignored) в color()
 *         и applyHearts() — битые значения цветов/hearts-scale логируются
 *         с указанием ключа, а не проглатываются молча.
 * 1.14.13 (Sprint 9, Волна 13D, P0-10-05): symbolOf читает символ ресурса из
 *         метаданных PlayerClass (pc.getResourceSymbol()) вместо switch —
 *         метаданные resourceName/resourceSymbol/combatWindowSeconds/resourceRegenPerTick
 *         теперь поля enum-значений, а не результат switch.
 * 1.15.6 (Волна 4, аудит 2.6-105): applyStrRegen уважает антихил («Печать Погибели»
 *         и запрет лечения Чернокнижника): регенерация от СИЛЫ — это лечение,
 *         раньше она шла мимо WarlockAbilities.isAntihealed и лечила защищённых целей.
 */
public final class HpBarService implements Listener {

    private static final Logger LOGGER = Logger.getLogger("RaskolClasses");
    private static final String HUD_WIDGET_ID = "legacy-health-resource";
    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacySection();
    private static final double LEGACY_MAX_VALUE = 100.0;
    private static final long RESTORE_TIMEOUT_MS = 5_000L;
    private static final long REAPPLY_WINDOW_MS = 3_000L;
    private static final int REAPPLY_MAX = 3;
    private static final int DEFAULT_FLUSH_SECONDS = 60;

    private record State(double lastHp, double lastRes) {}

    private record Pending(double ratio, long joinedAt, long lastApplyAt, int applies) {}

    private final RaskolClasses plugin;
    private final PlayerCallbackRuntimeOwner respawnCallbacks;
    private final HudChannelCoordinator channelCoordinator;
    private final NamespacedKeyHolder maxHpKey;
    private final File healthFile;
    private final YamlConfiguration healthStore;

    private final Map<UUID, State> lastTick = new ConcurrentHashMap<>();
    private final Map<UUID, Double> lastAppliedDelta = new ConcurrentHashMap<>();
    private final Map<UUID, Pending> pendingRestore = new ConcurrentHashMap<>();

    /** 1.14.7 (P1-7): игроки, чьи HP-записи обновлены в памяти, но не записаны на диск. */
    private final DirtyStorageState storageDirty = new DirtyStorageState();

    private long tickCounter = 0L;
    private long lastFlushAt = System.currentTimeMillis();

    private record NamespacedKeyHolder(org.bukkit.NamespacedKey key) {}

    public HpBarService(RaskolClasses plugin, PlayerCallbackRuntimeOwner respawnCallbacks) {
        this(plugin, respawnCallbacks, null);
    }

    public HpBarService(
            RaskolClasses plugin,
            PlayerCallbackRuntimeOwner respawnCallbacks,
            HudChannelCoordinator channelCoordinator) {
        this.plugin = plugin;
        this.respawnCallbacks = respawnCallbacks;
        this.channelCoordinator = channelCoordinator;
        this.maxHpKey = new NamespacedKeyHolder(new org.bukkit.NamespacedKey(plugin, "max_hp"));
        this.healthFile = new File(plugin.getDataFolder(), "health.yml");
        this.healthStore = SafeStorage.loadWithFallback(healthFile, LOGGER);
        LOGGER.info("HpBarService: deferred-restore (1.14.4-fix2) + dirty-flush (1.14.7 P1-7) active");
    }

    private AttributeService attrs() {
        return plugin.getAttributes();
    }

    public double formulaMaxHp(UUID uuid) {
        return attrs().maxHp(uuid);
    }

    public double carrierMaxHp(Player player) {
        return attrs().carrierMaxHp(player);
    }

    public double scale(Player player) {
        return attrs().scale(player);
    }

    public double currentFormulaHp(Player player) {
        return attrs().currentFormulaHp(player);
    }

    public void heal(LivingEntity target, double formulaAmount, Player healer) {
        if (target == null || !Double.isFinite(formulaAmount) || formulaAmount <= 0.0) {
            return;
        }
        if (target instanceof Player p && WarlockAbilities.isAntihealed(p.getUniqueId())) {
            return;
        }
        CustomHealEvent event = new CustomHealEvent(healer, target, formulaAmount);
        plugin.getServer().getPluginManager().callEvent(event);
        if (event.isCancelled() || !Double.isFinite(event.getAmount()) || event.getAmount() <= 0.0) {
            return;
        }
        attrs().healFormula(target, event.getAmount());
    }

    public void heal(LivingEntity target, double formulaAmount) {
        heal(target, formulaAmount, null);
    }

    private String mode() {
        String configured = plugin.getConfig().getString("hp-display.mode");
        return java.util.Objects.requireNonNullElse(configured, "actionbar").toLowerCase(Locale.ROOT);
    }

    private double heartsScale() {
        double v = plugin.getConfig().getDouble("hp-display.hearts-scale", 20.0);
        if (!Double.isFinite(v) || v <= 0.0) {
            return 20.0;
        }
        return Math.min(20.0, v);
    }

    private boolean gaugeEnabled() {
        return plugin.getConfig().getBoolean("hp-display.gauge", true);
    }

    private int gaugeLength() {
        return Math.max(4, Math.min(20, plugin.getConfig().getInt("hp-display.gauge-length", 10)));
    }

    private boolean gradientEnabled() {
        return plugin.getConfig().getBoolean("hp-display.gradient.enabled", true);
    }

    private boolean sparkEnabled() {
        return plugin.getConfig().getBoolean("hp-display.regen-spark.enabled", true);
    }

    private int period() {
        return Math.max(1, plugin.getConfig().getInt("hp-display.update-period-ticks", 10));
    }

    /** 1.14.7 (P1-7): интервал flush в миллисекундах (дефолт 60 с). */
    private long flushIntervalMillis() {
        int secs = plugin.getConfig().getInt("storage.health-flush-seconds", DEFAULT_FLUSH_SECONDS);
        if (secs <= 0) {
            secs = DEFAULT_FLUSH_SECONDS;
        }
        return secs * 1000L;
    }

    /**
     * 1.14.12 (Волна 12C, 6-06): битое значение цвета логируется с ключом конфига
     * (раньше IllegalArgumentException проглатывался молча — невозможно было понять,
     * какой именно HEX некорректен).
     */
    private TextColor color(String path, String fallback) {
        String hex = plugin.getConfig().getString(path, fallback);
        if (hex != null) {
            try {
                TextColor parsed = TextColor.fromHexString(hex);
                if (parsed != null) {
                    return parsed;
                }
            } catch (IllegalArgumentException e) {
                LOGGER.warning("HpBarService: битое значение цвета в ключе '" + path + "' = '" + hex
                        + "' — используется fallback '" + fallback + "'");
            }
        }
        return TextColor.fromHexString(fallback);
    }

    /** Выполняет один цикл HP runtime; планирование принадлежит HpBarRuntimeOwner. */
    public void tick() {
        tickCounter++;
        if (tickCounter % 600L == 0L) {
            long now = System.currentTimeMillis();
            pendingRestore.entrySet().removeIf(e -> now - e.getValue().joinedAt() > 60_000L);
        }
        boolean unified = !"vanilla".equals(mode());
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            UUID uuid = player.getUniqueId();
            if (player.getGameMode() == GameMode.SPECTATOR) {
                removeHudFrame(uuid);
                continue;
            }
            applyMaxHealth(player);
            applyStrRegen(player);
            tickPendingRestore(player, uuid);
            applyHearts(player, unified);
            if (unified) {
                sendUnifiedActionbar(player);
            } else {
                removeHudFrame(uuid);
            }
        }
        lastTick.keySet().removeIf(id -> plugin.getServer().getPlayer(id) == null);
        lastAppliedDelta.keySet().removeIf(id -> plugin.getServer().getPlayer(id) == null);
        pendingRestore.keySet().removeIf(id -> plugin.getServer().getPlayer(id) == null);
        storageDirty.removePlayersIf(id -> plugin.getServer().getPlayer(id) == null);

        long now = System.currentTimeMillis();
        if (storageDirty.isDirty() && now - lastFlushAt >= flushIntervalMillis()) {
            flushDirty();
        }
    }

    /**
     * 1.14.7 (P1-7): обновляет in-memory healthStore для всех онлайн-игроков
     * и выполняет один flush на диск. Вызывается из onDisable.
     */
    public void saveAll() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            saveHealth(player);
        }
        flushDirty();
    }

    private void tickPendingRestore(Player player, UUID uuid) {
        Pending p = pendingRestore.get(uuid);
        if (p == null) {
            return;
        }
        long now = System.currentTimeMillis();
        boolean classKnown = plugin.getClassProvider().getClassOf(player) != null;
        boolean timedOut = now - p.joinedAt() > RESTORE_TIMEOUT_MS;
        if (!classKnown && !timedOut) {
            return;
        }
        double formula = attrs().maxHp(uuid);
        if (formula <= 0.0) {
            return;
        }
        double target = Math.max(1.0, p.ratio() * formula);
        double current = attrs().currentFormulaHp(player);
        boolean firstApply = p.applies() == 0;
        boolean needsReapply = !firstApply
                && now - p.lastApplyAt() <= REAPPLY_WINDOW_MS
                && p.applies() < REAPPLY_MAX
                && target - current > 1.0;
        if (firstApply || needsReapply) {
            double hpVanilla = target * attrs().scale(player);
            double carrier = attrs().carrierMaxHp(player);
            player.setHealth(Math.min(hpVanilla, carrier));
            pendingRestore.put(uuid, new Pending(p.ratio(), p.joinedAt(), now, p.applies() + 1));
            if (firstApply) {
                LOGGER.info("[hp-restore] " + player.getName() + ": ratio="
                        + String.format(Locale.ROOT, "%.3f", p.ratio())
                        + " formula=" + (int) formula + " hp=" + (int) target
                        + (classKnown ? " (class ready)" : " (timeout)"));
            }
            return;
        }
        if (p.applies() > 0
                && (Math.abs(target - current) <= 1.0
                        || p.applies() >= REAPPLY_MAX
                        || now - p.lastApplyAt() > REAPPLY_WINDOW_MS)) {
            pendingRestore.remove(uuid);
        }
    }

    /** Единственная точка синхронизации carrier max-health для остальных runtime owners. */
    public void syncMaxHealth(Player player) {
        if (player != null && player.isOnline()) {
            applyMaxHealth(player);
        }
    }

    private void applyMaxHealth(Player player) {
        if (AttributeService.maxHealthAttr() == null) {
            return;
        }
        AttributeInstance instance = player.getAttribute(AttributeService.maxHealthAttr());
        if (instance == null) {
            return;
        }
        double target = attrs().targetCarrier(player.getUniqueId());

        AttributeModifier ours = null;
        for (AttributeModifier m : instance.getModifiers()) {
            if (maxHpKey.key().equals(m.getKey())) {
                ours = m;
                break;
            }
        }
        double ourAmount = ours != null ? ours.getAmount() : 0.0;
        double othersValue = instance.getValue() - ourAmount;
        double delta = target - othersValue;

        Double cachedDelta = lastAppliedDelta.get(player.getUniqueId());
        boolean needsUpdate = ours == null || cachedDelta == null || Math.abs(cachedDelta - delta) > 0.01;

        if (needsUpdate) {
            if (ours != null) {
                instance.removeModifier(ours);
            }
            if (Math.abs(delta) > 0.01) {
                instance.addModifier(new AttributeModifier(
                        maxHpKey.key(), delta, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.ANY));
            }
            lastAppliedDelta.put(player.getUniqueId(), delta);
        }
        double carrier = instance.getValue();
        if (player.getHealth() > carrier) {
            player.setHealth(carrier);
        }
    }

    /**
     * 1.14.7 (P1-7): in-memory обновление healthStore + dirty-mark.
     * Файл на диск НЕ пишется — flushDirty() сделает это один раз при следующем
     * периодическом flush или на saveAll/onQuit-с-applies.
     */
    private void saveHealth(Player player) {
        double formula = attrs().maxHp(player.getUniqueId());
        if (formula <= 0.0) {
            return;
        }
        double current = attrs().currentFormulaHp(player);
        if (!Double.isFinite(formula) || formula <= 0.0 || !Double.isFinite(current) || current < 0.0) {
            return;
        }
        double ratio = normalizeHealthRatio(current / formula);
        healthStore.set(player.getUniqueId().toString(), ratio);
        storageDirty.markDirty(player.getUniqueId());
    }

    /**
     * Ставит атомарный снимок health.yml в общий writer.
     * Dirty-маркеры очищаются только после успешной записи и подтверждения
     * актуальности поколения снимка; более новые изменения сохраняются отдельно.
     */
    private void flushDirty() {
        if (!storageDirty.isDirty()) {
            return;
        }

        long snapshotGeneration = storageDirty.generation();
        String snapshot = healthStore.saveToString();
        lastFlushAt = System.currentTimeMillis();

        plugin.storageWriter().submit(healthFile, snapshot).whenComplete((saved, error) -> {
            boolean successful = error == null && Boolean.TRUE.equals(saved);
            if (!successful) {
                LOGGER.severe("HpBarService: не удалось асинхронно сохранить health.yml; dirty-маркеры сохранены");
                return;
            }

            try {
                plugin.getServer().getScheduler().runTask(plugin, () -> {
                    if (!storageDirty.clearIfUnchanged(snapshotGeneration) && storageDirty.isDirty()) {
                        // Пока снимок записывался, появились новые значения HP — сохраняем актуальный снимок.
                        flushDirty();
                    }
                });
            } catch (RuntimeException exception) {
                LOGGER.warning("HpBarService: не удалось подтвердить сохранение health.yml: " + exception.getMessage());
            }
        });
    }

    static double normalizeHealthRatio(double ratio) {
        return Double.isFinite(ratio) ? Math.max(0.0, Math.min(1.0, ratio)) : 1.0;
    }

    private double readRatio(UUID uuid) {
        String key = uuid.toString();
        if (!healthStore.isSet(key)) {
            return 1.0;
        }
        return normalizeHealthRatio(healthStore.getDouble(key, 1.0));
    }

    /**
     * 1.15.6 (Волна 4, аудит 2.6-105): регенерация от СИЛЫ — это лечение и она
     * уважает антихил: цели под «Печатью Погибели»/запретом лечения Чернокнижника
     * не восстанавливают HP через strRegen (раньше реген шёл мимо isAntihealed).
     */
    private void applyStrRegen(Player player) {
        if (player.isDead()) {
            return;
        }
        UUID uuid = player.getUniqueId();
        if (WarlockAbilities.isAntihealed(uuid)) {
            return;
        }
        double formula = attrs().maxHp(uuid);
        double hpFormula = attrs().currentFormulaHp(player);
        if (hpFormula >= formula) {
            return;
        }
        double str = attrs().value(uuid, AttributeType.STR);
        double perStr = plugin.getConfig().getDouble("attributes.hp.regen-per-str", 0.025);
        double combatFactor = plugin.getConfig().getDouble("attributes.hp.regen-combat-factor", 0.35);
        double capPct = plugin.getConfig().getDouble("attributes.hp.regen-cap-pct", 1.5);

        PlayerClass pc = plugin.getClassProvider().getClassOf(player);
        long windowMs = (pc != null ? plugin.getRaskolConfig().combatWindowSeconds(pc) : 5) * 1000L;
        boolean inCombat = plugin.getResources().stateOf(uuid).isInCombat(windowMs);

        double perSec = AttributeMath.strRegenPerSecond(str, perStr, formula, inCombat, combatFactor, capPct);
        if (perSec <= 0.0) {
            return;
        }
        double perTick = perSec * period() / 20.0;
        double newHpFormula = Math.min(formula, hpFormula + perTick);
        double newHpVanilla = newHpFormula * attrs().scale(player);
        double carrier = attrs().carrierMaxHp(player);
        if (newHpVanilla > player.getHealth()) {
            player.setHealth(Math.min(newHpVanilla, carrier));
        }
    }

    /**
     * 1.14.12 (Волна 12C, 6-06): битое значение hearts-scale логируется с ключом
     * и именем игрока; health scaling отключается для этого игрока.
     */
    private void applyHearts(Player player, boolean unified) {
        if (!unified) {
            if (player.isHealthScaled()) {
                player.setHealthScaled(false);
            }
            return;
        }
        double scale = heartsScale();
        if (!player.isHealthScaled() || Math.abs(player.getHealthScale() - scale) > 0.001) {
            try {
                player.setHealthScaled(true);
                player.setHealthScale(scale);
            } catch (IllegalArgumentException e) {
                LOGGER.warning("HpBarService: битое значение hp-display.hearts-scale = " + scale
                        + " — health scaling отключен для " + player.getName());
                player.setHealthScaled(false);
            }
        }
    }

    /**
     * 1.14.7 (P1-8): шкала ресурса нормируется на ResourceState.getEffectiveMax(),
     * а не на константу MAX_VALUE=100. Текст рядом с баром показывает
     * «res/effectiveMax» — корректно растягивает бар для потолка > 100
     * (через узлы resource_max + setCeiling из spec2).
     */
    private void sendUnifiedActionbar(Player player) {
        UUID uuid = player.getUniqueId();
        double formula = attrs().maxHp(uuid);
        double hpFormula = attrs().currentFormulaHp(player);
        ResourceState state = plugin.getResources().stateOf(uuid);
        double res = state.getValue();
        double effectiveMax = state.getEffectiveMax();
        // Защита от деления на ноль: ResourceState инициализирует effectiveMax=100
        // и setCeiling игнорирует ≤ 0 / NaN — но на всякий случай.
        if (effectiveMax <= 0.0 || !Double.isFinite(effectiveMax)) {
            effectiveMax = LEGACY_MAX_VALUE;
        }
        PlayerClass pc = plugin.getClassProvider().getClassOf(player);
        int len = gaugeLength();
        boolean gauge = gaugeEnabled();
        double hpFraction = formula <= 0 ? 0 : hpFormula / formula;
        double resFraction = Math.max(0.0, Math.min(1.0, res / effectiveMax));

        TextColor frame = color("hp-display.colors.frame", "#8B5A3C");
        TextColor empty = color("hp-display.colors.gauge-empty", "#6E5232");
        TextColor hpEnd = color("hp-display.gradient.hp-end", "#C82020");
        TextColor numbers = color("hp-display.colors.numbers", "#D6CDBE");
        TextColor spark = color("hp-display.regen-spark.color", "#F5E6B8");
        TextColor hpStart = color("hp-display.gradient.hp-start", "#5C0F0F");

        RaskolConfig.ClassTheme theme = plugin.getRaskolConfig().themeOf(pc);
        TextColor resStart = theme != null && theme.primary() != null
                ? theme.primary()
                : color("hp-display.gradient.res-start", "#8B5A3C");
        TextColor resEnd = theme != null && theme.secondary() != null
                ? theme.secondary()
                : color("hp-display.gradient.res-end", "#D6A642");
        TextColor resSymbol = theme != null && theme.secondary() != null ? theme.secondary() : numbers;
        String symbol = symbolOf(pc);

        State prev = lastTick.get(uuid);
        boolean sparkActive = sparkEnabled() && prev != null;
        boolean hpRegen = sparkActive && hpFormula > prev.lastHp() + 0.5;
        boolean resRegen = sparkActive && res > prev.lastRes() + 0.5;
        lastTick.put(uuid, new State(hpFormula, res));

        Component line = Component.text("❬ ", frame).append(Component.text("❤ ", hpEnd));
        if (gauge) {
            line = line.append(gradientBar(
                            hpFraction, len, gradientEnabled() ? hpStart : hpEnd, hpEnd, empty, hpRegen ? spark : null))
                    .append(Component.text(" ", frame));
        }
        line = line.append(Component.text((int) hpFormula + "/" + (int) formula, numbers))
                .append(Component.text(" ❭ ❬ ", frame))
                .append(Component.text(symbol + " ", resSymbol));
        if (gauge) {
            line = line.append(gradientBar(
                            resFraction,
                            len,
                            gradientEnabled() ? resStart : resEnd,
                            resEnd,
                            empty,
                            resRegen ? spark : null))
                    .append(Component.text(" ", frame));
        }
        line = line.append(Component.text((int) res + "/" + (int) effectiveMax, numbers))
                .append(Component.text(" ❭", frame));
        if (channelCoordinator != null) {
            try {
                channelCoordinator.upsertPersistentFrame(
                        uuid,
                        new WidgetFrame(
                                HUD_WIDGET_ID,
                                HudChannel.ACTION_BAR.name(),
                                50,
                                LEGACY.serialize(line),
                                OptionalLong.empty()));
            } catch (RuntimeException ignored) {
                // Ошибка presentation не должна прерывать HP, регенерацию или сохранение.
            }
        }
    }

    private void removeHudFrame(UUID playerId) {
        if (channelCoordinator != null) {
            try {
                channelCoordinator.removePersistentFrame(playerId, HUD_WIDGET_ID);
            } catch (RuntimeException ignored) {
                // Channel coordinator журналирует ошибку; HP lifecycle продолжается.
            }
        }
    }

    private static Component gradientBar(
            double fraction, int len, TextColor start, TextColor end, TextColor empty, TextColor sparkColor) {
        double clamped = Math.max(0.0, Math.min(1.0, fraction));
        int filled = (int) Math.round(clamped * len);
        Component c = Component.empty();
        int lastFilledIndex = filled - 1;
        for (int i = 0; i < len; i++) {
            if (i < filled) {
                TextColor segColor;
                if (sparkColor != null && i == lastFilledIndex) {
                    segColor = sparkColor;
                } else if (len == 1) {
                    segColor = end;
                } else {
                    float t = (float) i / (float) (len - 1);
                    segColor = lerpRgb(t, start, end);
                }
                c = c.append(Component.text("▰", segColor));
            } else {
                c = c.append(Component.text("▱", empty));
            }
        }
        return c;
    }

    private static TextColor lerpRgb(float t, TextColor a, TextColor b) {
        float tt = Math.max(0f, Math.min(1f, t));
        int ar = (a.value() >> 16) & 0xFF, ag = (a.value() >> 8) & 0xFF, ab = a.value() & 0xFF;
        int br = (b.value() >> 16) & 0xFF, bg = (b.value() >> 8) & 0xFF, bb = b.value() & 0xFF;
        int r = Math.round(ar + (br - ar) * tt);
        int g = Math.round(ag + (bg - ag) * tt);
        int bl = Math.round(ab + (bb - ab) * tt);
        return TextColor.color(r, g, bl);
    }

    /**
     * 1.14.13 (Волна 13D, 10-05): символ ресурса читается из метаданных PlayerClass
     * (pc.getResourceSymbol()) вместо switch. Конфиг-переопределение
     * classes.<CLASS>.theme.symbol сохранено для кастомизации без перекомпиляции.
     */
    private String symbolOf(PlayerClass pc) {
        if (pc == null) {
            return "✦";
        }
        String s = plugin.getConfig().getString("classes." + pc.name() + ".theme.symbol", "");
        if (s != null && !s.isEmpty()) {
            return s;
        }
        return pc.getResourceSymbol();
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (player.getGameMode() == GameMode.SPECTATOR) {
            return;
        }
        UUID uuid = player.getUniqueId();
        removeHudFrame(uuid);
        applyMaxHealth(player);
        pendingRestore.put(uuid, new Pending(readRatio(uuid), System.currentTimeMillis(), 0L, 0));
        applyHearts(player, !"vanilla".equals(mode()));
    }

    /**
     * 1.14.6-fix (P0-8d): если pendingRestore ещё не применился (applies==0),
     * здоровье в health.yml НЕ перезаписывается: текущее значение — артефакт
     * клампа к formula=100 до загрузки класса, а не реальное HP игрока.
     * Старый ratio из файла переживёт релог и применится при следующем входе.
     *
     * 1.14.7 (P1-7): при applies > 0 помечаем dirty и делаем одиночный flush —
     * это защищает от потери данных при внезапном краше сервера между
     * периодическими flush. Массовый выход (shutdown) идёт через saveAll() →
     * один flush на всех.
     */
    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();
        removeHudFrame(uuid);
        try {
            respawnCallbacks.cancel(uuid);
        } catch (RuntimeException exception) {
            LOGGER.log(
                    java.util.logging.Level.WARNING,
                    "Не удалось отменить HP bar respawn callback для " + uuid,
                    exception);
        }
        Pending p = pendingRestore.remove(uuid);
        if (p != null && p.applies() == 0) {
            LOGGER.info("[hp-restore] " + player.getName()
                    + ": выход до применения restore — health.yml не перезаписан (ratio="
                    + String.format(Locale.ROOT, "%.3f", p.ratio()) + ")");
            lastTick.remove(uuid);
            lastAppliedDelta.remove(uuid);
            return;
        }
        saveHealth(player);
        // 1.14.7 (P1-7): одиночный flush на диск при выходе игрока с применённым restore.
        flushDirty();
        lastTick.remove(uuid);
        lastAppliedDelta.remove(uuid);
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        UUID playerId = event.getPlayer().getUniqueId();
        respawnCallbacks.schedule(playerId, 0L, id -> {
            Player current = plugin.getServer().getPlayer(id);
            if (current == null || !current.isOnline() || current.getGameMode() == GameMode.SPECTATOR) {
                return;
            }
            pendingRestore.remove(id);
            applyMaxHealth(current);
            current.setHealth(attrs().carrierMaxHp(current));
            applyHearts(current, !"vanilla".equals(mode()));
        });
    }
}
