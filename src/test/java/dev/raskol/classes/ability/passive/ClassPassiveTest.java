// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.ability.passive;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import dev.raskol.classes.classsystem.PlayerClass;

class ClassPassiveTest {

    @Test
    void postApplicationHookReceivesFormulaDamage() {
        AtomicReference<Double> received = new AtomicReference<>(0.0);
        ClassPassive passive = new ClassPassive() {
            @Override
            public PlayerClass playerClass() {
                return PlayerClass.WARLOCK;
            }

            @Override
            public void onAbilityDamageApplied(Player attacker, double formulaDamage) {
                received.set(formulaDamage);
            }

            @Override
            public void clear(UUID uuid) {}
        };

        passive.onAbilityDamageApplied(null, 123.5);

        assertEquals(123.5, received.get(), 1.0E-9);
    }
}
