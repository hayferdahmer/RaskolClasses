// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

import org.bukkit.entity.Entity;

import dev.raskol.classes.combat.school.School;
import org.junit.jupiter.api.Test;

final class CombatServiceTest {

    @Test
    void outgoingModifierRatioAppliesOnceToTheCombinedPhysicalAndMagicHit() {
        double ratio = CombatService.outgoingModifierRatio(100.0, 300.0);
        assertEquals(3.0, ratio, 1.0e-12);
        assertEquals(300.0, 30.0 * ratio + 70.0 * ratio, 1.0e-9);
    }

    @Test
    void outgoingModifierRatioPreservesOriginalChannelsForInvalidTotals() {
        assertEquals(1.0, CombatService.outgoingModifierRatio(0.0, 10.0));
        assertEquals(1.0, CombatService.outgoingModifierRatio(10.0, Double.NaN));
        assertEquals(1.0, CombatService.outgoingModifierRatio(10.0, Double.POSITIVE_INFINITY));
        assertEquals(1.0, CombatService.outgoingModifierRatio(10.0, -1.0));
    }

    @Test
    void carrierDamageConvertsBackToFormulaUnits() {
        assertEquals(100.0, CombatService.carrierToFormulaDamage(50.0, 0.5), 1.0e-9);
        assertEquals(50.0, CombatService.carrierToFormulaDamage(50.0, 1.0), 1.0e-9);
    }

    @Test
    void invalidScaleFallsBackWithoutDivision() {
        assertEquals(50.0, CombatService.carrierToFormulaDamage(50.0, 0.0), 1.0e-9);
        assertEquals(50.0, CombatService.carrierToFormulaDamage(50.0, Double.NaN), 1.0e-9);
    }

    @Test
    void damageIndicatorSchoolPrefersExplicitCastSchoolAndMapsLegacyChannels() {
        assertEquals(
                School.FIRE,
                CombatService.damageIndicatorSchool(new DamageProfile(8.0, 20.0, 0.0), School.FIRE));
        assertEquals(
                School.PHYSICAL,
                CombatService.damageIndicatorSchool(new DamageProfile(20.0, 0.0, 0.0), null));
        assertEquals(
                School.ARCANE,
                CombatService.damageIndicatorSchool(new DamageProfile(0.0, 20.0, 0.0), null));
        assertEquals(
                School.TRUE,
                CombatService.damageIndicatorSchool(new DamageProfile(0.0, 0.0, 20.0), null));
    }

    @Test
    void preAppliedScopeGuardIsFalseWithoutAnEventOrActiveScope() throws Exception {
        assertFalse(CombatService.isOutgoingDamagePreapplied(null));

        Method scopeFactory =
                CombatService.class.getDeclaredMethod("beginOutgoingDamagePreapplication", Entity.class, Entity.class);
        assertTrue(Modifier.isPrivate(scopeFactory.getModifiers()));
        assertTrue(AutoCloseable.class.isAssignableFrom(scopeFactory.getReturnType()));
    }
}
