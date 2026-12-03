// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.effect;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import org.junit.jupiter.api.Test;

class ActiveEffectManagerTest {

    @Test
    void stealthAndAimedShotModifiersApplyBeforeCapsWithoutConsumingFlags() {
        ActiveEffectManager effects = new ActiveEffectManager(null);
        UUID attackerId = UUID.randomUUID();
        effects.addOneShot(attackerId, EffectType.STEALTH);
        effects.addOneShot(attackerId, EffectType.AIMED_SHOT);

        double modified = effects.modifyOutgoingDamageBeforeCaps(attackerId, true, 10.0);

        assertEquals(30.0, modified, 1.0e-9);
        assertTrue(effects.has(attackerId, EffectType.STEALTH));
        assertTrue(effects.has(attackerId, EffectType.AIMED_SHOT));
    }

    @Test
    void aimedShotMultiplierOnlyAppliesToArrowDamage() {
        ActiveEffectManager effects = new ActiveEffectManager(null);
        UUID attackerId = UUID.randomUUID();
        effects.addOneShot(attackerId, EffectType.AIMED_SHOT);

        double modified = effects.modifyOutgoingDamageBeforeCaps(attackerId, false, 10.0);

        assertEquals(10.0, modified, 1.0e-9);
        assertTrue(effects.has(attackerId, EffectType.AIMED_SHOT));
    }
}
