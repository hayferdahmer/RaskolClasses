// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.classsystem;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import dev.raskol.classes.storage.AsyncStorageWriter;

class ClassBaselineStorageTest {

    private static final Logger LOGGER = Logger.getLogger(ClassBaselineStorageTest.class.getName());

    @TempDir
    Path tempDir;

    @Test
    void persistsLastReconciledClassAcrossStorageRecreation() throws Exception {
        Path file = tempDir.resolve(ClassBaselineStorage.FILE_NAME);
        UUID playerId = UUID.randomUUID();

        try (AsyncStorageWriter writer = new AsyncStorageWriter(LOGGER)) {
            ClassBaselineStorage storage = new ClassBaselineStorage(file.toFile(), writer, LOGGER);

            assertTrue(storage.isAvailable());
            assertNull(storage.get(playerId));
            assertTrue(storage.record(playerId, PlayerClass.WARRIOR).get(5, TimeUnit.SECONDS));
            assertTrue(storage.record(playerId, PlayerClass.WARRIOR).get(5, TimeUnit.SECONDS));
            assertTrue(storage.record(playerId, PlayerClass.MAGE).get(5, TimeUnit.SECONDS));
        }

        try (AsyncStorageWriter writer = new AsyncStorageWriter(LOGGER)) {
            ClassBaselineStorage reloaded = new ClassBaselineStorage(file.toFile(), writer, LOGGER);
            assertTrue(reloaded.isAvailable());
            assertEquals(PlayerClass.MAGE, reloaded.get(playerId));
        }
    }

    @Test
    void detectsWarriorToMageChangeAfterStorageRecreation() throws Exception {
        Path file = tempDir.resolve(ClassBaselineStorage.FILE_NAME);
        UUID playerId = UUID.randomUUID();

        try (AsyncStorageWriter writer = new AsyncStorageWriter(LOGGER)) {
            ClassBaselineStorage beforeRestart = new ClassBaselineStorage(file.toFile(), writer, LOGGER);
            assertTrue(beforeRestart.record(playerId, PlayerClass.WARRIOR).get(5, TimeUnit.SECONDS));
        }

        try (AsyncStorageWriter writer = new AsyncStorageWriter(LOGGER)) {
            ClassBaselineStorage afterRestart = new ClassBaselineStorage(file.toFile(), writer, LOGGER);
            ClassGroupResolver.Resolution current =
                    ClassGroupResolver.resolve("class_mage", java.util.List.of("class_mage"));

            assertEquals(PlayerClass.WARRIOR, afterRestart.get(playerId));
            assertEquals(
                    ClassTransitionPolicy.Decision.CLEANUP,
                    ClassTransitionPolicy.decide(afterRestart.isAvailable(), afterRestart.get(playerId), current));
        }
    }

    @Test
    void missingBaselineFileStartsEmptyWithoutTreatingItAsCorrupt() {
        try (AsyncStorageWriter writer = new AsyncStorageWriter(LOGGER)) {
            ClassBaselineStorage storage = new ClassBaselineStorage(
                    tempDir.resolve(ClassBaselineStorage.FILE_NAME).toFile(), writer, LOGGER);

            assertTrue(storage.isAvailable());
            assertNull(storage.get(UUID.randomUUID()));
        }
    }

    @Test
    void corruptBaselineDisablesReconciliationAndIsNotOverwritten() throws Exception {
        Path file = tempDir.resolve(ClassBaselineStorage.FILE_NAME);
        String damaged = "schema-version: [broken\nplayers:\n";
        Files.writeString(file, damaged);

        try (AsyncStorageWriter writer = new AsyncStorageWriter(LOGGER)) {
            ClassBaselineStorage storage = new ClassBaselineStorage(file.toFile(), writer, LOGGER);

            assertFalse(storage.isAvailable());
            assertNull(storage.get(UUID.randomUUID()));
            assertFalse(storage.record(UUID.randomUUID(), PlayerClass.WARRIOR).get(5, TimeUnit.SECONDS));
            assertEquals(damaged, Files.readString(file));
        }
    }

    @Test
    void unknownClassValueDisablesBaselineWritesInsteadOfDiscardingUnknownData() throws Exception {
        Path file = tempDir.resolve(ClassBaselineStorage.FILE_NAME);
        UUID playerId = UUID.randomUUID();
        String original = "schema-version: 1\nplayers:\n  " + playerId + ": class_future\n";
        Files.writeString(file, original);

        try (AsyncStorageWriter writer = new AsyncStorageWriter(LOGGER)) {
            ClassBaselineStorage storage = new ClassBaselineStorage(file.toFile(), writer, LOGGER);

            assertFalse(storage.isAvailable());
            assertNull(storage.get(playerId));
            assertFalse(storage.record(playerId, PlayerClass.WARRIOR).get(5, TimeUnit.SECONDS));
            assertEquals(original, Files.readString(file));
        }
    }

    @Test
    void removingBaselinePersistsAnAuthoritativeNoClassObservation() throws Exception {
        Path file = tempDir.resolve(ClassBaselineStorage.FILE_NAME);
        UUID playerId = UUID.randomUUID();

        try (AsyncStorageWriter writer = new AsyncStorageWriter(LOGGER)) {
            ClassBaselineStorage storage = new ClassBaselineStorage(file.toFile(), writer, LOGGER);
            assertTrue(storage.record(playerId, PlayerClass.PRIEST).get(5, TimeUnit.SECONDS));
            assertTrue(storage.remove(playerId).get(5, TimeUnit.SECONDS));
        }

        try (AsyncStorageWriter writer = new AsyncStorageWriter(LOGGER)) {
            ClassBaselineStorage reloaded = new ClassBaselineStorage(file.toFile(), writer, LOGGER);
            assertTrue(reloaded.isAvailable());
            assertNull(reloaded.get(playerId));
        }
    }
}
