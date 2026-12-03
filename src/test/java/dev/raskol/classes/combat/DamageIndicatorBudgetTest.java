// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

final class DamageIndicatorBudgetTest {

    @Test
    void perTargetLimitEvictsOldestIndicatorsForThatTarget() {
        DamageIndicatorBudget budget = new DamageIndicatorBudget();
        UUID target = UUID.randomUUID();

        assertEquals(List.of(), budget.register(1L, target, 256, 6));
        assertEquals(List.of(), budget.register(2L, target, 256, 6));
        assertEquals(List.of(), budget.register(3L, target, 256, 6));
        assertEquals(List.of(), budget.register(4L, target, 256, 6));
        assertEquals(List.of(), budget.register(5L, target, 256, 6));
        assertEquals(List.of(), budget.register(6L, target, 256, 6));
        assertEquals(List.of(1L), budget.register(7L, target, 256, 6));

        assertEquals(6, budget.countFor(target));
        assertEquals(6, budget.size());
    }

    @Test
    void globalLimitBoundsLargeBurstsAcrossManyTargets() {
        DamageIndicatorBudget budget = new DamageIndicatorBudget();
        List<Long> allEvicted = new java.util.ArrayList<>();

        for (long id = 0; id < 300; id++) {
            UUID target = UUID.nameUUIDFromBytes(("target-" + id).getBytes(StandardCharsets.UTF_8));
            allEvicted.addAll(budget.register(id, target, 256, 6));
        }

        assertEquals(256, budget.size());
        assertEquals(44, allEvicted.size());
        assertEquals(List.of(0L, 1L, 2L), allEvicted.subList(0, 3));
    }

    @Test
    void removedEntriesDoNotConsumeTheBudget() {
        DamageIndicatorBudget budget = new DamageIndicatorBudget();
        UUID target = UUID.randomUUID();
        budget.register(10L, target, 2, 2);
        budget.remove(10L);
        assertEquals(List.of(), budget.register(11L, target, 2, 2));
        assertEquals(1, budget.size());
    }

    @Test
    void rejectsDuplicateIdsAndInvalidLimits() {
        DamageIndicatorBudget budget = new DamageIndicatorBudget();
        UUID target = UUID.randomUUID();
        budget.register(1L, target, 2, 2);
        assertThrows(IllegalArgumentException.class, () -> budget.register(1L, target, 2, 2));
        assertThrows(IllegalArgumentException.class, () -> budget.register(2L, target, 0, 2));
    }
}
