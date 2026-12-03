// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.ability.passive;

import java.util.UUID;

import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;

import dev.raskol.classes.RaskolClasses;
import dev.raskol.classes.classsystem.PlayerClass;
import dev.raskol.classes.combat.CombatService;
import dev.raskol.classes.combat.DamageProfile;

/**
 * 1.11.4 (P1): Чернокнижник — «Чёрная Месса» (black_mass).
 * Лифстил 6.66% только с урона способностей; рефлект 6.66% полученного
 * чистым уроном по врагам в r8 (союзники-игроки защищены гейтом).
 * S4: recoil/overflow/плата Слова идут через setHealth без события → рефлект молчит;
 * рефлект-урон помечен beginReflect/endReflect → без цепочек и без отката.
 *
 * 1.15.7 (Волна 7c): без изменений. 2.6-62 уже закрыт: рефлект Чёрной Мессы
 * бьёт вокруг ЖЕРТВЫ (victim.getLocation()), а не кастера.
 */
public final class WarlockPassives extends BaseClassPassive {

    public WarlockPassives(RaskolClasses plugin) {
        super(plugin);
    }

    @Override
    public PlayerClass playerClass() {
        return PlayerClass.WARLOCK;
    }

    @Override
    public void onAbilityDamageApplied(Player attacker, double formulaDamage) {
        if (!enabled("black_mass") || CombatService.reflectSuppressed()) {
            return;
        }
        if (!attacker.getUniqueId().equals(CombatService.abilitySourceMark())) {
            return;
        }
        if (!Double.isFinite(formulaDamage) || formulaDamage <= 0.0) {
            return;
        }
        double heal = blackMassHealAmount(formulaDamage, cfgD("black_mass", "lifesteal", 0.0666));
        if (heal > 0.0 && Double.isFinite(heal)) {
            // Считаем один раз после фактического применения обоих каналов урона.
            plugin.getHpBarService().heal(attacker, heal);
            plugin.getFx().procByKey(attacker, "☾ Чёрная Месса", "black_mass");
        }
    }

    static double blackMassHealAmount(double formulaDamage, double lifestealFraction) {
        if (!Double.isFinite(formulaDamage)
                || formulaDamage <= 0.0
                || !Double.isFinite(lifestealFraction)
                || lifestealFraction <= 0.0) {
            return 0.0;
        }
        double heal = formulaDamage * lifestealFraction;
        return Double.isFinite(heal) && heal > 0.0 ? heal : 0.0;
    }

    @Override
    public void onDamageIn(EntityDamageByEntityEvent event, Player victim, double damage) {
        if (CombatService.isOutgoingDamagePreapplied(event)) {
            return; // Path B reflection is dispatched once after both carrier channels are applied.
        }
        if (!enabled("black_mass") || CombatService.reflectSuppressed()) {
            return;
        }
        if (!(event.getDamager() instanceof LivingEntity)) {
            return;
        }
        UUID vid = victim.getUniqueId();
        int cd = cfgI("black_mass", "cooldown-seconds", 1);
        if (!procCdOk(vid, "black_mass_reflect", cd)) {
            return;
        }
        double reflCarrier = damage * cfgD("black_mass", "reflect", 0.0666);
        double scaleV = plugin.getAttributes().scale(victim);
        double reflFormula = scaleV > 0.0 ? reflCarrier / scaleV : reflCarrier;
        reflectAroundVictim(victim, reflFormula);
    }

    @Override
    public void onAbilityDamageTaken(Player victim, Entity source, double formulaDamage) {
        if (!enabled("black_mass") || CombatService.reflectSuppressed() || !(source instanceof LivingEntity)) {
            return;
        }
        int cd = cfgI("black_mass", "cooldown-seconds", 1);
        if (!procCdOk(victim.getUniqueId(), "black_mass_reflect", cd)) {
            return;
        }
        double reflFormula = blackMassReflectAmount(formulaDamage, cfgD("black_mass", "reflect", 0.0666));
        reflectAroundVictim(victim, reflFormula);
    }

    static double blackMassReflectAmount(double formulaDamage, double reflectFraction) {
        if (!Double.isFinite(formulaDamage)
                || formulaDamage <= 0.0
                || !Double.isFinite(reflectFraction)
                || reflectFraction <= 0.0) {
            return 0.0;
        }
        double amount = formulaDamage * reflectFraction;
        return Double.isFinite(amount) && amount > 0.0 ? amount : 0.0;
    }

    private void reflectAroundVictim(Player victim, double reflFormula) {
        if (!Double.isFinite(reflFormula) || reflFormula <= 0.0) {
            return;
        }
        double radius = cfgD("black_mass", "reflect-radius", 8.0);
        CombatService.beginReflect();
        try {
            for (Entity e : victim.getWorld().getNearbyEntities(victim.getLocation(), radius, radius, radius)) {
                if (!(e instanceof LivingEntity t) || t.equals(victim) || t.isDead()) {
                    continue;
                }
                if (!plugin.getCombat().canHit(victim, t)) {
                    continue;
                }
                plugin.getCombat().dealDamage(t, victim, new DamageProfile(0.0, 0.0, reflFormula));
            }
        } finally {
            CombatService.endReflect();
        }
        plugin.getFx().procByKey(victim, "☾ Чёрная Месса", "black_mass");
    }
}
