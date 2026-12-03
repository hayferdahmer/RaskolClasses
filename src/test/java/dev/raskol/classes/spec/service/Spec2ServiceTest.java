// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.spec.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import dev.raskol.classes.spec.model.Spec2ClassState;

final class Spec2ServiceTest {

    @Test
    void mutationPolicyAcceptsOnlyThePersistedMainSpecialization() {
        assertTrue(Spec2ClassState.isSelectedMainSpec("frost", "frost"));
        assertFalse(Spec2ClassState.isSelectedMainSpec("frost", "arcane"));
        assertFalse(Spec2ClassState.isSelectedMainSpec(null, "frost"));
        assertFalse(Spec2ClassState.isSelectedMainSpec("frost", null));
    }
}
