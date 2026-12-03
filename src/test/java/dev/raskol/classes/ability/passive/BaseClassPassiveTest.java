// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.ability.passive;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

import org.junit.jupiter.api.Test;

import dev.raskol.classes.classsystem.PlayerClass;

class BaseClassPassiveTest {

    @Test
    void immediateProcRunsEffectAndConsumesCooldownOutsidePathB() {
        TestPassive passive = new TestPassive();
        UUID playerId = UUID.randomUUID();
        AtomicBoolean effectRan = new AtomicBoolean();

        assertTrue(passive.reserve(playerId, () -> effectRan.set(true)));
        assertTrue(effectRan.get());
        assertFalse(passive.reserve(playerId, () -> {}));
    }

    @Test
    void clearingPlayerStateResetsProcCooldown() {
        TestPassive passive = new TestPassive();
        UUID playerId = UUID.randomUUID();

        assertTrue(passive.tryProc(playerId));
        assertFalse(passive.tryProc(playerId));

        passive.clear(playerId);

        assertTrue(passive.tryProc(playerId));
    }

    private static final class TestPassive extends BaseClassPassive {
        private TestPassive() {
            super(null);
        }

        @Override
        public PlayerClass playerClass() {
            return PlayerClass.WARRIOR;
        }

        private boolean reserve(UUID playerId, Runnable effect) {
            return procCdOkAfterApplied(playerId, "test_proc", 60, effect);
        }

        private boolean tryProc(UUID playerId) {
            return procCdOk(playerId, "test_proc", 60);
        }
    }
}
