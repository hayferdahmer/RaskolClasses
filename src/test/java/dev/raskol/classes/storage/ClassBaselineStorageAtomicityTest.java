// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import dev.raskol.classes.classsystem.ClassBaselineStorage;
import dev.raskol.classes.classsystem.PlayerClass;

class ClassBaselineStorageAtomicityTest {

    private static final Logger LOGGER = Logger.getLogger(ClassBaselineStorageAtomicityTest.class.getName());

    @TempDir
    Path tempDir;

    @Test
    void failedAtomicWriteKeepsPreviousDurableBaselineAndRemainsDirty() throws Exception {
        Path file = tempDir.resolve(ClassBaselineStorage.FILE_NAME);
        UUID playerId = UUID.randomUUID();

        try (AsyncStorageWriter writer = new AsyncStorageWriter(LOGGER)) {
            ClassBaselineStorage initial = new ClassBaselineStorage(file.toFile(), writer, LOGGER);
            assertTrue(initial.record(playerId, PlayerClass.WARRIOR).get(5, TimeUnit.SECONDS));
        }

        String previousSnapshot = Files.readString(file);
        try (AsyncStorageWriter failingWriter = new AsyncStorageWriter(LOGGER, (snapshot, target, logger) -> false)) {
            ClassBaselineStorage storage = new ClassBaselineStorage(file.toFile(), failingWriter, LOGGER);

            assertEquals(PlayerClass.WARRIOR, storage.get(playerId));
            assertFalse(storage.record(playerId, PlayerClass.MAGE).get(5, TimeUnit.SECONDS));
            assertEquals(previousSnapshot, Files.readString(file));
            assertFalse(storage.saveIfDirty().get(5, TimeUnit.SECONDS));
            assertEquals(previousSnapshot, Files.readString(file));
        }

        try (AsyncStorageWriter writer = new AsyncStorageWriter(LOGGER)) {
            ClassBaselineStorage recovered = new ClassBaselineStorage(file.toFile(), writer, LOGGER);
            assertTrue(recovered.isAvailable());
            assertEquals(PlayerClass.WARRIOR, recovered.get(playerId));
        }
    }

    @Test
    void failedFirstWriteDoesNotCreateAnAuthoritativeBaselineFile() throws Exception {
        Path file = tempDir.resolve(ClassBaselineStorage.FILE_NAME);
        UUID playerId = UUID.randomUUID();

        try (AsyncStorageWriter writer = new AsyncStorageWriter(LOGGER, (snapshot, target, logger) -> false)) {
            ClassBaselineStorage storage = new ClassBaselineStorage(file.toFile(), writer, LOGGER);

            assertFalse(storage.record(playerId, PlayerClass.MAGE).get(5, TimeUnit.SECONDS));
            assertFalse(Files.exists(file));
            assertFalse(storage.saveIfDirty().get(5, TimeUnit.SECONDS));
            assertFalse(Files.exists(file));
        }

        try (AsyncStorageWriter writer = new AsyncStorageWriter(LOGGER)) {
            ClassBaselineStorage restarted = new ClassBaselineStorage(file.toFile(), writer, LOGGER);
            assertTrue(restarted.isAvailable());
            assertNull(restarted.get(playerId));
        }
    }
}
