// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.classsystem;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

class ClassTransitionPolicyTest {

    @Test
    void firstKnownClassSeedsBaselineWithoutCleanup() {
        ClassGroupResolver.Resolution current =
                ClassGroupResolver.resolve("class_mage", List.of("class_mage"));

        assertEquals(
                ClassTransitionPolicy.Decision.INITIALIZE,
                ClassTransitionPolicy.decide(true, null, current));
    }

    @Test
    void warriorToMageRequiresClassScopedCleanup() {
        ClassGroupResolver.Resolution current =
                ClassGroupResolver.resolve("class_mage", List.of("class_mage"));

        assertEquals(
                ClassTransitionPolicy.Decision.CLEANUP,
                ClassTransitionPolicy.decide(true, PlayerClass.WARRIOR, current));
    }

    @Test
    void repeatedSameClassObservationIsIdempotent() {
        ClassGroupResolver.Resolution current =
                ClassGroupResolver.resolve("class_warrior", List.of("class_warrior"));

        assertEquals(
                ClassTransitionPolicy.Decision.UNCHANGED,
                ClassTransitionPolicy.decide(true, PlayerClass.WARRIOR, current));
    }

    @Test
    void authoritativeNoClassAfterKnownClassRequiresCleanup() {
        ClassGroupResolver.Resolution current =
                ClassGroupResolver.resolve("default", List.of("default"));

        assertEquals(
                ClassTransitionPolicy.Decision.CLEANUP,
                ClassTransitionPolicy.decide(true, PlayerClass.WARRIOR, current));
    }

    @Test
    void conflictDoesNotTriggerDestructiveCleanup() {
        ClassGroupResolver.Resolution current =
                ClassGroupResolver.resolve("class_mage", List.of("class_mage", "class_warrior"));

        assertEquals(
                ClassTransitionPolicy.Decision.SKIP,
                ClassTransitionPolicy.decide(true, PlayerClass.WARRIOR, current));
    }

    @Test
    void unavailableLuckPermsSnapshotDoesNotTriggerCleanup() {
        assertEquals(
                ClassTransitionPolicy.Decision.SKIP,
                ClassTransitionPolicy.decide(
                        true, PlayerClass.WARRIOR, ClassGroupResolver.unavailable()));
    }

    @Test
    void corruptBaselineStorageDoesNotTriggerCleanupOrInitialization() {
        ClassGroupResolver.Resolution current =
                ClassGroupResolver.resolve("class_mage", List.of("class_mage"));

        assertEquals(
                ClassTransitionPolicy.Decision.SKIP,
                ClassTransitionPolicy.decide(false, null, current));
    }
}
