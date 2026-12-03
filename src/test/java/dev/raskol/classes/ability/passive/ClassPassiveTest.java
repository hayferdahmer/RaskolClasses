// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.ability.passive;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.UUID;

import org.junit.jupiter.api.Test;

import dev.raskol.classes.classsystem.PlayerClass;

final class ClassPassiveTest {

    @Test
    void defaultPreCapModifierLeavesDamageUnchanged() {
        ClassPassive passive = new ClassPassive() {
            @Override
            public PlayerClass playerClass() {
                return PlayerClass.MAGE;
            }

            @Override
            public void clear(UUID uuid) {}
        };

        assertEquals(17.5, passive.modifyOutgoingDamageBeforeCaps(null, null, 17.5));
    }
}
