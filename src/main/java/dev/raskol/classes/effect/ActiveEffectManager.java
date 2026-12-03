// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.effect;

import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import dev.raskol.classes.RaskolClasses;
import dev.raskol.classes.combat.CombatService;
import dev.raskol.classes.combat.DamageProfile;

/**
 * Флаги активных способностей и слушатели, которые их потребляют.
 * Длительности приходят из config (D2); просрочка проверяется лениво,
 * записи чистятся на выходе и purge-тиком (O7).
 *
 * 1.15.6 (Волна 4, аудит 2.6-3): РАЗДЕЛЕНИЕ ПРИОРИТЕТОВ.
 * Раньше все боевые обработчики сидели на HIGH — ПОСЛЕ VanillaDamageListener
 * (NORMAL), который применяет резисты и капы: множители STEALTH ×1.5,
 * AIMED_SHOT ×2 и SHIELD_WALL ×0.2 обходили combat.max-single-hit-pct и
 * попадали в burst-окно уже изменёнными (связка с 2.6-40).
 * Новая схема:
 *  - LOW  (onIncomingEarly / onOutgoingEarly): отмены и МНОЖИТЕЛИ — до капов пути A;
 *  - HIGH (onIncomingLate / onOutgoingLate): потребления флагов и сайд-эффекты
 *    (срыв скрытности, расход AIMED_SHOT, замедление, BLOOD_FURY) — только после
 *    подтверждения попадания (ignoreCancelled=true: отменённый удар не тратит флаги).
 *
 * 1.15.6 (Волна 5, аудит 2.6-4): BLOOD_FURY маршрутизируется через
 * CombatService.dealDamage(aggressor, victim, physical(20% урона), false, fromProc=true):
 * возвратный урон теперь проходит canHit/школы/резисты/капы и suppress-флаги,
 * вместо прямого aggressor.damage(...) в обход всего боевого конвейера.
 * ThreadLocal-гард BLOOD_FURY_ACTIVE исключает бесконечную взаимную рекурсию
 * двух носителей эффекта (урон ×0.2 за итерацию сходился, но цепочка событий
 * была синхронной и глубокой).
 * Конструктор принимает RaskolClasses (инъекция вместо service-locator'а в обработчике).
 */
public final class ActiveEffectManager implements Listener {

    private final Map<UUID, Map<EffectType, Long>> expiresAt = new ConcurrentHashMap<>();

    /** 1.15.6 (2.6-4): рекурсион-гард взаимного BLOOD_FURY двух носителей. */
    private static final ThreadLocal<Boolean> BLOOD_FURY_ACTIVE = ThreadLocal.withInitial(() -> Boolean.FALSE);

    private final RaskolClasses plugin;

    public ActiveEffectManager(RaskolClasses plugin) {
        this.plugin = plugin;
    }

    public void addTimed(UUID playerId, EffectType type, long durationMillis) {
        byPlayer(playerId).put(type, System.currentTimeMillis() + durationMillis);
    }

    /** Разовый флаг: живёт до срабатывания (D3). */
    public void addOneShot(UUID playerId, EffectType type) {
        byPlayer(playerId).put(type, Long.MAX_VALUE);
    }

    public boolean has(UUID playerId, EffectType type) {
        Map<EffectType, Long> map = expiresAt.get(playerId);
        if (map == null) {
            return false;
        }
        Long expires = map.get(type);
        if (expires == null) {
            return false;
        }
        if (expires < System.currentTimeMillis()) {
            map.remove(type);
            return false;
        }
        return true;
    }

    public void remove(UUID playerId, EffectType type) {
        Map<EffectType, Long> map = expiresAt.get(playerId);
        if (map != null) {
            map.remove(type);
        }
    }

    public void clearPlayer(UUID playerId) {
        expiresAt.remove(playerId);
    }

    public void clear() {
        expiresAt.clear();
    }

    /** O7: удалить истёкшие флаги и опустевшие записи игроков. */
    public void purgeExpired() {
        long now = System.currentTimeMillis();
        expiresAt.forEach((playerId, map) -> {
            map.values().removeIf(expires -> expires != Long.MAX_VALUE && expires < now);
            if (map.isEmpty()) {
                expiresAt.remove(playerId);
            }
        });
    }

    /** Возвращает неистёкшие флаги игрока (для /rc debug). Без мутации. */
    public Map<EffectType, Long> getActiveEffects(UUID playerId) {
        Map<EffectType, Long> map = expiresAt.get(playerId);
        if (map == null) {
            return Map.of();
        }
        long now = System.currentTimeMillis();
        Map<EffectType, Long> result = new EnumMap<>(EffectType.class);
        map.forEach((type, expires) -> {
            if (expires == Long.MAX_VALUE || expires >= now) {
                result.put(type, expires);
            }
        });
        return result;
    }

    private Map<EffectType, Long> byPlayer(UUID playerId) {
        return expiresAt.computeIfAbsent(playerId, id -> new EnumMap<>(EffectType.class));
    }

    /**
     * Общий pre-cap множитель для Path B. Path A использует тот же метод из LOW event handler.
     * Флаги не потребляются здесь: расход остаётся в onOutgoingLate после подтверждения попадания.
     */
    public double modifyOutgoingDamageBeforeCaps(UUID attackerId, boolean arrow, double damage) {
        if (attackerId == null || !Double.isFinite(damage) || damage <= 0.0 || BLOOD_FURY_ACTIVE.get()) {
            return damage;
        }
        if (has(attackerId, EffectType.STEALTH)) {
            damage *= 1.5;
        }
        if (has(attackerId, EffectType.AIMED_SHOT) && arrow) {
            damage *= 2.0;
        }
        return damage;
    }

    /* ------------------------- слушатели ------------------------- */

    /**
     * 1.15.6 (2.6-3): ВХОДЯЩИЕ отмены/снижения ДО капов пути A (LOW).
     * Стальная кожа уменьшает урон до того, как VanillaDamageListener посчитает
     * single-hit/burst-капы — burst-окно видит финальную цифру.
     */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onIncomingEarly(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        UUID id = player.getUniqueId();

        if (event.getCause() == EntityDamageEvent.DamageCause.FALL && has(id, EffectType.NO_FALL_DAMAGE)) {
            event.setCancelled(true);
            return;
        }

        // Урон пустотой не отменяем — не ломаем ванильную механику
        if (has(id, EffectType.EVASION) && event.getCause() != EntityDamageEvent.DamageCause.VOID) {
            event.setCancelled(true);
            return;
        }

        if (has(id, EffectType.SHIELD_WALL)) {
            event.setDamage(event.getDamage() * 0.2); // −80% (Стальная кожа)
        }
    }

    /**
     * 1.15.6 (2.6-3): срыв скрытности полученным уроном — ПОСЛЕ подтверждения
     * попадания (HIGH + ignoreCancelled): уклонённый/отменённый удар не срывает стелс.
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onIncomingLate(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        if (has(player.getUniqueId(), EffectType.STEALTH)) {
            breakStealth(player);
        }
    }

    /**
     * 1.15.6 (2.6-3): ИСХОДЯЩИЕ множители ДО капов пути A (LOW).
     * Бонус первого удара из скрытности и прицельный выстрел умножают базу,
     * которую затем ограничивают combat.max-single-hit-pct и burst-окно.
     */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onOutgoingEarly(EntityDamageByEntityEvent event) {
        // Path B уже применил эти множители до cap; не умножаем synthetic event второй раз.
        if (CombatService.isOutgoingDamagePreapplied(event)) {
            return;
        }
        Player attacker = resolveAttacker(event.getDamager());
        if (attacker == null) {
            return;
        }
        double modified = modifyOutgoingDamageBeforeCaps(
                attacker.getUniqueId(), event.getDamager() instanceof AbstractArrow, event.getDamage());
        event.setDamage(modified);
    }

    /**
     * 1.15.6 (2.6-3): потребления флагов и сайд-эффекты ПОСЛЕ подтверждения
     * попадания (HIGH + ignoreCancelled): отменённый удар (альянс-гейт, регион,
     * уклонение) НЕ тратит скрытность и AIMED_SHOT.
     * 1.15.6 (Волна 5, 2.6-4): BLOOD_FURY — через combat.dealDamage с fromProc=true
     * (canHit/школы/капы/suppress применяются) + ThreadLocal-гард рекурсии.
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onOutgoingLate(EntityDamageByEntityEvent event) {
        Player attacker = resolveAttacker(event.getDamager());
        // Не расходуем STEALTH/AIMED_SHOT на автоматическом возвратном proc-ударе.
        if (attacker != null && !BLOOD_FURY_ACTIVE.get()) {
            UUID id = attacker.getUniqueId();

            if (has(id, EffectType.STEALTH)) {
                breakStealth(attacker);
            }

            if (has(id, EffectType.AIMED_SHOT) && event.getDamager() instanceof AbstractArrow) {
                remove(id, EffectType.AIMED_SHOT);
                if (event.getEntity() instanceof LivingEntity target) {
                    // Замедление от прицельного выстрела — фиксированные 3 с (механика 1.0)
                    target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 60, 1));
                }
            }
        }

        // Кровавое безумие: 20% входящего урона возвращается агрессору —
        // теперь через боевой конвейер (2.6-4), с гардом взаимной рекурсии
        if (event.getEntity() instanceof Player victim
                && has(victim.getUniqueId(), EffectType.BLOOD_FURY)
                && event.getDamager() instanceof LivingEntity aggressor
                && !BLOOD_FURY_ACTIVE.get()) {
            BLOOD_FURY_ACTIVE.set(Boolean.TRUE);
            try {
                plugin.getCombat()
                        .dealDamage(aggressor, victim, DamageProfile.physical(event.getDamage() * 0.2), false, true);
            } finally {
                BLOOD_FURY_ACTIVE.set(Boolean.FALSE);
            }
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        clearPlayer(event.getPlayer().getUniqueId());
    }

    /* ------------------------- служебное ------------------------- */

    private Player resolveAttacker(Entity damager) {
        if (damager instanceof Player player) {
            return player;
        }
        if (damager instanceof Projectile projectile && projectile.getShooter() instanceof Player shooter) {
            return shooter;
        }
        return null;
    }

    private void breakStealth(Player player) {
        remove(player.getUniqueId(), EffectType.STEALTH);
        player.removePotionEffect(PotionEffectType.INVISIBILITY);
    }

    private double maxHealth(LivingEntity entity) {
        AttributeInstance attribute = entity.getAttribute(Attribute.MAX_HEALTH);
        return attribute != null ? attribute.getValue() : 20.0;
    }
}
