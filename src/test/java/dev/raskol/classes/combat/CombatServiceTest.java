// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class CombatServiceTest {

    @Test
    void carrierDamageConvertsBackToFormulaUnits() {
        assertEquals(100.0, CombatService.carrierToFormulaDamage(50.0, 0.5), 1.0E-9);
        assertEquals(50.0, CombatService.carrierToFormulaDamage(50.0, 1.0), 1.0E-9);
    }

    @Test
    void invalidScaleFallsBackWithoutDivision() {
        assertEquals(50.0, CombatService.carrierToFormulaDamage(50.0, 0.0), 1.0E-9);
        assertEquals(50.0, CombatService.carrierToFormulaDamage(50.0, Double.NaN), 1.0E-9);
    }
}
