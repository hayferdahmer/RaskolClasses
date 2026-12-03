// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.ability.passive;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;

import dev.raskol.classes.RaskolClasses;
import dev.raskol.classes.classsystem.PlayerClass;
import dev.raskol.classes.combat.CombatService;
import dev.raskol.classes.event.CustomHealEvent;

/**
 * 1.11.4 (P1): ТОНКИЙ диспетчер пассивок. Вся логика — в ClassPassive-файлах.
 * 1.14.0 (Б8): +MagePassives (mana_soaked) — ранее файл отсутствовал.
 *
 * 1.14.7 (Sprint 4, P1-1/P1-2): ПОЛНОЕ удаление глобального состояния лечения.
 *   - static volatile healerMark, markHealer/pollHealerMark/peekHealerMark — удалены;
 *   - обработчик onRegainHealth удалён: композиция исходящего лечения (heal_out_pct,
 *     роль HEALER) живёт ТОЛЬКО в Spec2RoleListener.onCustomHeal (CustomHealEvent),
 *     входящий множитель роли (heal_received_pct, TANK) — в Spec2RoleListener.onRegain,
 *     ресурс-он-хил — в ResourceService.onCustomHeal (Sprint 2);
 *   - ClassPassive.onHealOut остаётся в интерфейсе как @Deprecated-пустой.
 *
 * 1.14.7 (Sprint 4, P1-1 миграция): onCustomHeal — диспетчер пассивок на пути
 *   лечения китов (CustomHealEvent). Приоритет HIGHEST — срабатывает ДО
 *   Spec2RoleListener.onCustomHeal (HIGH), поэтому пассивка (напр. «Благодать» Жреца)
 *   умножает базовый amount первым, а spec2-множители — вторым.
 *   Диспетчеризация — по классу ЦЕЛИТЕЛЯ (Player healer из события).
 *   Цели-игроки не диспетчерятся: их входящие модификаторы — в Spec2RoleListener.
 */
public final class PassiveListener implements Listener {

    private final RaskolClasses plugin;
    private final Map<PlayerClass, ClassPassive> passives = new EnumMap<>(PlayerClass.class);

    public PassiveListener(RaskolClasses plugin) {
        this.plugin = plugin;
        for (ClassPassive p : List.of(
                new WarriorPassives(plugin),
                new HunterPassives(plugin),
                new RoguePassives(plugin),
                new PriestPassives(plugin),
                new MagePassives(plugin),
                new WarlockPassives(plugin))) {
            passives.put(p.playerClass(), p);
        }
    }

    public void clear(UUID uuid) {
        passives.values().forEach(p -> p.clear(uuid));
    }

    /** Диспетчеризация постфактум после измерения реально применённого Path B урона. */
    public void onAbilityDamageApplied(Player attacker, double formulaDamage) {
        if (!isValidAppliedDamage(attacker, formulaDamage)) {
            return;
        }
        ClassPassive passive = passives.get(plugin.getClassProvider().getClassOf(attacker));
        if (passive != null) {
            passive.onAbilityDamageApplied(attacker, formulaDamage);
        }
    }

    /** Диспетчеризация входящего Path B урона после измерения фактического пула цели. */
    public void onAbilityDamageTaken(Player victim, Entity source, double formulaDamage) {
        if (!isValidAppliedDamage(victim, formulaDamage) || !(source instanceof LivingEntity)) {
            return;
        }
        ClassPassive passive = passives.get(plugin.getClassProvider().getClassOf(victim));
        if (passive != null) {
            passive.onAbilityDamageTaken(victim, source, formulaDamage);
        }
    }

    static boolean isValidAppliedDamage(Player player, double formulaDamage) {
        return player != null && Double.isFinite(formulaDamage) && formulaDamage > 0.0;
    }

    /** Применяет классовый модификатор к одному компоненту урона до ограничителей. */
    public double modifyOutgoingDamageBeforeCaps(Player attacker, LivingEntity target, double damage) {
        if (attacker == null || target == null || !Double.isFinite(damage) || damage <= 0.0) {
            return damage;
        }
        ClassPassive passive = passives.get(plugin.getClassProvider().getClassOf(attacker));
        if (passive == null) {
            return damage;
        }
        double modified = passive.modifyOutgoingDamageBeforeCaps(attacker, target, damage);
        return Double.isFinite(modified) && modified >= 0.0 ? modified : damage;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamageByEntity(EntityDamageByEntityEvent event) {
        CombatService.markOutgoingProcEligible(event);
        Player attacker = BaseClassPassive.resolvePlayer(event.getDamager());
        if (attacker != null && event.getEntity() instanceof LivingEntity target) {
            ClassPassive p = passives.get(plugin.getClassProvider().getClassOf(attacker));
            if (p != null) {
                p.onDamageOut(event, attacker, target, event.getDamage());
                if (!CombatService.isOutgoingDamagePreapplied(event)) {
                    double modified = p.modifyOutgoingDamageBeforeCaps(attacker, target, event.getDamage());
                    if (Double.isFinite(modified) && modified >= 0.0 && modified != event.getDamage()) {
                        event.setDamage(modified);
                    }
                }
            }
        }
        if (event.getEntity() instanceof Player victim) {
            ClassPassive pv = passives.get(plugin.getClassProvider().getClassOf(victim));
            if (pv != null) {
                pv.onDamageIn(event, victim, event.getDamage());
            }
        }
    }

    /**
     * 1.14.7 (Sprint 4, P1-1): диспетчер пассивок-целителей на пути лечения китов.
     * Приоритет HIGHEST: этот обработчик срабатывает ДО Spec2RoleListener.onCustomHeal
     * (HIGH), поэтому пассивка класса (например, «Благодать» Жреца ×1.15) применяется
     * к базовому heal-amount, а spec2-множители (heal_out_pct × HEALER) — после.
     * Диспетчеризация — по классу ЦЕЛИТЕЛЯ (Player healer). Если healer null или
     * не игрок — диспетчеризации нет (лечение без атрибуции).
     */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onCustomHeal(CustomHealEvent event) {
        Player healer = event.getHealer();
        if (healer == null) {
            return;
        }
        if (event.getAmount() <= 0.0) {
            return;
        }
        PlayerClass healerClass = plugin.getClassProvider().getClassOf(healer);
        if (healerClass == null) {
            return;
        }
        ClassPassive p = passives.get(healerClass);
        if (p != null) {
            p.onCustomHealOut(event, healer);
        }
    }
}
