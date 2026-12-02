// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.ability;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class RogueAbilitiesTest {

    @Test
    void envenomHealingUsesFormulaDamage() {
        assertEquals(20.0, RogueAbilities.envenomHealAmount(100.0), 1.0E-9);
    }

    @Test
    void envenomRejectsInvalidDamage() {
        assertEquals(0.0, RogueAbilities.envenomHealAmount(Double.NaN));
        assertEquals(0.0, RogueAbilities.envenomHealAmount(-1.0));
    }
}
