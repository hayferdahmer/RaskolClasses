// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.gui;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import dev.raskol.classes.classsystem.PlayerClass;

class ClassBookTest {

    @Test
    void actionsAreBoundToTheClassUsedForRendering() {
        assertTrue(ClassBook.classMatches(PlayerClass.WARRIOR, PlayerClass.WARRIOR));
        assertFalse(ClassBook.classMatches(PlayerClass.WARRIOR, PlayerClass.MAGE));
        assertFalse(ClassBook.classMatches(PlayerClass.WARRIOR, null));
        assertFalse(ClassBook.classMatches(null, PlayerClass.WARRIOR));
    }
}
