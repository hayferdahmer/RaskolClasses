// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.attribute;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class HpPoolTest {

    @Test
    void rejectsNonFiniteAndNonPositiveFormulaHealing() {
        assertFalse(HpPool.isValidFormulaHealAmount(Double.NaN));
        assertFalse(HpPool.isValidFormulaHealAmount(Double.POSITIVE_INFINITY));
        assertFalse(HpPool.isValidFormulaHealAmount(Double.NEGATIVE_INFINITY));
        assertFalse(HpPool.isValidFormulaHealAmount(0.0));
        assertFalse(HpPool.isValidFormulaHealAmount(-1.0));
    }

    @Test
    void acceptsPositiveFiniteFormulaHealing() {
        assertTrue(HpPool.isValidFormulaHealAmount(0.001));
        assertTrue(HpPool.isValidFormulaHealAmount(100.0));
    }
}
