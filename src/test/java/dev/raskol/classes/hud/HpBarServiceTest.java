// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class HpBarServiceTest {

    @Test
    void invalidStoredRatiosRestoreToFullHealth() {
        assertEquals(1.0, HpBarService.normalizeHealthRatio(Double.NaN));
        assertEquals(1.0, HpBarService.normalizeHealthRatio(Double.POSITIVE_INFINITY));
        assertEquals(1.0, HpBarService.normalizeHealthRatio(Double.NEGATIVE_INFINITY));
    }

    @Test
    void storedRatiosAreClampedToValidRange() {
        assertEquals(0.0, HpBarService.normalizeHealthRatio(-0.5));
        assertEquals(0.25, HpBarService.normalizeHealthRatio(0.25));
        assertEquals(1.0, HpBarService.normalizeHealthRatio(1.5));
    }
}
