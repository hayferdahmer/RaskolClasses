// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.spec.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import dev.raskol.classes.classsystem.PlayerClass;

final class Spec2ServiceTest {

    @Test
    void allMutationEntryPointsShareCurrentClassAndMainSpecPolicy() {
        assertTrue(Spec2Service.mutationAllowed(PlayerClass.MAGE, "frost", "frost"));
        assertFalse(Spec2Service.mutationAllowed(PlayerClass.MAGE, "frost", "arcane"));
        assertFalse(Spec2Service.mutationAllowed(PlayerClass.WARRIOR, "frost", "frost"));
        assertFalse(Spec2Service.mutationAllowed(null, "frost", "frost"));
        assertFalse(Spec2Service.mutationAllowed(PlayerClass.MAGE, null, "frost"));
        assertFalse(Spec2Service.mutationAllowed(PlayerClass.MAGE, "frost", null));
    }
}
