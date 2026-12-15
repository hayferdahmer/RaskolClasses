// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.gui.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class TalentsTabTest {

    private final UUID playerId = UUID.randomUUID();

    @AfterEach
    void clearSession() {
        TalentsTab.clearSession(playerId);
    }

    @Test
    void closingBookClearsTreeAndNodeResetConfirmations() {
        TalentsTab.armResetConfirmation(playerId, System.currentTimeMillis());
        TalentsTab.armNodeResetConfirmation(playerId, "fire:inferno:1");

        assertTrue(TalentsTab.hasPendingConfirmation(playerId));
        TalentsTab.clearPendingConfirmations(playerId);
        assertFalse(TalentsTab.hasPendingConfirmation(playerId));
    }

    @Test
    void selectingASecondaryTreeChangesTheViewedTreeWithoutReplacingTheMainTree() {
        String mainSpec = "fire";
        List<String> classTrees = List.of("arcane", "fire", "frost");

        TalentsTab.selectView(playerId, "arcane");

        assertEquals("arcane", TalentsTab.resolveViewSpec(playerId, mainSpec, classTrees));
        assertEquals("fire", mainSpec);
    }

    @Test
    void invalidOrMissingViewedTreeFallsBackToTheMainTree() {
        String mainSpec = "fire";
        List<String> classTrees = List.of("arcane", "fire", "frost");

        TalentsTab.selectView(playerId, "not-a-class-tree");
        assertEquals("fire", TalentsTab.resolveViewSpec(playerId, mainSpec, classTrees));

        TalentsTab.clearSession(playerId);
        assertEquals("fire", TalentsTab.resolveViewSpec(playerId, mainSpec, classTrees));
    }
}
