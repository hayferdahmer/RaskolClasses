// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.ability;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class WarlockAbilitiesTest {

    @Test
    void hungerCorruptionDrainUsesFormulaDamageAndConfiguredCap() {
        assertEquals(50.0, WarlockMath.drainHeal(100.0, 0.666, 0.5), 1.0E-9);
        assertEquals(66.6, WarlockMath.drainHeal(100.0, 0.666, 1.0), 1.0E-9);
    }
}
