// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.ability.passive;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class WarlockPassivesTest {

    @Test
    void blackMassUsesAppliedFormulaDamageExactlyOnce() {
        assertEquals(6.66, WarlockPassives.blackMassHealAmount(100.0, 0.0666), 1.0E-9);
    }

    @Test
    void blackMassReflectUsesCombinedAppliedFormulaDamage() {
        assertEquals(6.66, WarlockPassives.blackMassReflectAmount(100.0, 0.0666), 1.0e-9);
    }

    @Test
    void blackMassReflectRejectsInvalidInputs() {
        assertEquals(0.0, WarlockPassives.blackMassReflectAmount(Double.NaN, 0.0666));
        assertEquals(0.0, WarlockPassives.blackMassReflectAmount(100.0, Double.POSITIVE_INFINITY));
        assertEquals(0.0, WarlockPassives.blackMassReflectAmount(-1.0, 0.0666));
    }

    @Test
    void blackMassRejectsNonFiniteOrNonPositiveInputs() {
        assertEquals(0.0, WarlockPassives.blackMassHealAmount(Double.NaN, 0.0666));
        assertEquals(0.0, WarlockPassives.blackMassHealAmount(100.0, Double.POSITIVE_INFINITY));
        assertEquals(0.0, WarlockPassives.blackMassHealAmount(-1.0, 0.0666));
    }
}
