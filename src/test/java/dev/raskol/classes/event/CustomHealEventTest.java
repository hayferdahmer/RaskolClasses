// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.event;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class CustomHealEventTest {

    @Test
    void nonFiniteAmountsAreRejected() {
        assertEquals(0.0, CustomHealEvent.normalizeAmount(Double.NaN));
        assertEquals(0.0, CustomHealEvent.normalizeAmount(Double.POSITIVE_INFINITY));
        assertEquals(0.0, CustomHealEvent.normalizeAmount(Double.NEGATIVE_INFINITY));
    }

    @Test
    void finiteAmountsAreClampedAtZero() {
        assertEquals(0.0, CustomHealEvent.normalizeAmount(-1.0));
        assertEquals(0.0, CustomHealEvent.normalizeAmount(0.0));
        assertEquals(12.5, CustomHealEvent.normalizeAmount(12.5));
    }
}
