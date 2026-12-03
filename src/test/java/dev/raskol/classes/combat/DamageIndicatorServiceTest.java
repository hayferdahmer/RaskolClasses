// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import dev.raskol.classes.combat.school.School;

import net.kyori.adventure.text.format.NamedTextColor;

class DamageIndicatorServiceTest {

    @Test
    void eachDamageSchoolHasItsOwnPresentationColor() {
        assertEquals(NamedTextColor.WHITE, DamageIndicatorService.colorFor(School.PHYSICAL));
        assertEquals(NamedTextColor.RED, DamageIndicatorService.colorFor(School.FIRE));
        assertEquals(NamedTextColor.AQUA, DamageIndicatorService.colorFor(School.FROST));
        assertEquals(NamedTextColor.GREEN, DamageIndicatorService.colorFor(School.NATURE));
        assertEquals(NamedTextColor.DARK_PURPLE, DamageIndicatorService.colorFor(School.SHADOW));
        assertEquals(NamedTextColor.YELLOW, DamageIndicatorService.colorFor(School.HOLY));
        assertEquals(NamedTextColor.LIGHT_PURPLE, DamageIndicatorService.colorFor(School.ARCANE));
        assertEquals(NamedTextColor.GOLD, DamageIndicatorService.colorFor(School.TRUE));
    }

    @Test
    void cancelledSuppressedZeroAndNonFiniteDamageNeverProduceIndicators() {
        assertFalse(DamageIndicatorService.isEligible(12.0, true, false));
        assertFalse(DamageIndicatorService.isEligible(12.0, false, true));
        assertFalse(DamageIndicatorService.isEligible(0.0, false, false));
        assertFalse(DamageIndicatorService.isEligible(-1.0, false, false));
        assertFalse(DamageIndicatorService.isEligible(Double.NaN, false, false));
        assertFalse(DamageIndicatorService.isEligible(Double.POSITIVE_INFINITY, false, false));
        assertTrue(DamageIndicatorService.isEligible(0.1, false, false));
    }

    @Test
    void cancelledSuppressedZeroAndNonFiniteDamageNeverProduceIndicators() {
        assertFalse(DamageIndicatorService.isEligible(12.0, true, false));
        assertFalse(DamageIndicatorService.isEligible(12.0, false, true));
        assertFalse(DamageIndicatorService.isEligible(0.0, false, false));
        assertFalse(DamageIndicatorService.isEligible(-1.0, false, false));
        assertFalse(DamageIndicatorService.isEligible(Double.NaN, false, false));
        assertFalse(DamageIndicatorService.isEligible(Double.POSITIVE_INFINITY, false, false));
        assertTrue(DamageIndicatorService.isEligible(0.1, false, false));
    }

    @Test
    void damageFormattingIsLocaleIndependentAndKeepsTenths() {
        assertEquals("12.3", DamageIndicatorService.formatDamage(12.34));
        assertEquals("0.5", DamageIndicatorService.formatDamage(0.5));
    }
}
