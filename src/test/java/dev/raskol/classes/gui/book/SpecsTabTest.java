// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.gui.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import dev.raskol.classes.classsystem.PlayerClass;
import dev.raskol.classes.spec.Spec;

class SpecsTabTest {

    @Test
    void closingBookClearsPendingSpecializationResetConfirmation() {
        UUID playerId = UUID.randomUUID();
        SpecsTab.armResetConfirmation(playerId, System.currentTimeMillis());

        assertTrue(SpecsTab.hasPendingResetConfirmation(playerId));
        SpecsTab.clearSession(playerId);
        assertFalse(SpecsTab.hasPendingResetConfirmation(playerId));
    }

    @Test
    void specializationTabKeepsAllThreeMageTreesVisibleRegardlessOfMainSpec() {
        List<Spec> visible = SpecsTab.specsFor(PlayerClass.MAGE);

        assertEquals(
                List.of("arcane", "fire", "frost"),
                visible.stream().map(Spec::id).toList());
        assertTrue(visible.contains(Spec.FIRE));
        assertTrue(visible.contains(Spec.ARCANE));
        assertTrue(visible.contains(Spec.FROST));
    }

    @Test
    void everySupportedClassExposesExactlyThreeSpecializations() {
        for (PlayerClass playerClass : PlayerClass.values()) {
            assertEquals(3, SpecsTab.specsFor(playerClass).size(), playerClass.name());
        }
    }
}
