// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.ability;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class WarriorAbilitiesTest {

    @Test
    void bloodthirstUsesFormulaDamageForHealing() {
        assertEquals(15.0, WarriorAbilities.bloodthirstHealAmount(100.0), 1.0E-9);
    }

    @Test
    void bloodthirstRejectsInvalidDamage() {
        assertEquals(0.0, WarriorAbilities.bloodthirstHealAmount(Double.NaN));
        assertEquals(0.0, WarriorAbilities.bloodthirstHealAmount(-1.0));
    }
}
