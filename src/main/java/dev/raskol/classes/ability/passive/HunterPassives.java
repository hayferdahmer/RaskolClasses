// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.ability.passive;

import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

import dev.raskol.classes.RaskolClasses;
import dev.raskol.classes.classsystem.PlayerClass;
import dev.raskol.classes.combat.CombatService;

/** 1.11.4 (P1): Охотник — «Хищник» (predator). */
public final class HunterPassives extends BaseClassPassive {

    public HunterPassives(RaskolClasses plugin) {
        super(plugin);
    }

    @Override
    public PlayerClass playerClass() {
        return PlayerClass.HUNTER;
    }

    @Override
    public double modifyOutgoingDamageBeforeCaps(
            Player attacker, LivingEntity target, double damage) {
        if (!enabled("predator")) {
            return damage;
        }
        double threshold = cfgD("predator", "threshold", 0.80);
        if (hpFraction(attacker) >= threshold) {
            Runnable procEffect = () -> {
                try {
                    plugin.getFx().procByKey(attacker, "🐺 Хищник!", "predator");
                } catch (RuntimeException exception) {
                    plugin.getLogger()
                            .warning("Не удалось выполнить эффект пассивки Хищник: " + exception.getMessage());
                }
            };
            if (!CombatService.deferOutgoingProcEffect(procEffect, () -> {})) {
                procEffect.run();
            }
            return damage * cfgD("predator", "multiplier", 1.20);
        }
        return damage;
    }
}
