// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.combat.dot;

import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

import dev.raskol.classes.combat.school.School;

/**
 * Единая граница между расчётом DoT-тика и атрибутированным применением урона.
 * Здесь восстанавливается carrier damage из formula damage и runtime scale;
 * фактическое измерение defensive pools и публикация индикатора принадлежат CombatService.
 */
final class DotTickDamage {

    @FunctionalInterface
    interface AttributedDamage {
        double apply(LivingEntity target, Player owner, double carrierDamage, School school);
    }

    private DotTickDamage() {}

    static boolean dispatch(
            LivingEntity target,
            Player owner,
            double formulaDamage,
            double capFactor,
            double tickSeconds,
            double scale,
            School school,
            AttributedDamage attributedDamage) {
        if (target == null
                || owner == null
                || school == null
                || attributedDamage == null
                || !positiveFinite(formulaDamage)
                || !positiveFinite(capFactor)
                || !positiveFinite(tickSeconds)
                || !positiveFinite(scale)) {
            return false;
        }

        double carrierDamage = formulaDamage * capFactor * tickSeconds * scale;
        if (!positiveFinite(carrierDamage)) {
            return false;
        }

        attributedDamage.apply(target, owner, carrierDamage, school);
        return true;
    }

    private static boolean positiveFinite(double value) {
        return Double.isFinite(value) && value > 0.0;
    }
}
