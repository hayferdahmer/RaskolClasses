// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.resource;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.file.Path;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import dev.raskol.classes.storage.AsyncStorageWriter;
import dev.raskol.classes.storage.SafeStorage;

class ResourceServiceTest {

    private static final Logger LOGGER = Logger.getLogger(ResourceServiceTest.class.getName());

    @TempDir
    Path tempDir;

    @Test
    void resetMarkerCompletionMeansThePendingIntentWasAtomicallyPersisted() throws Exception {
        File file = tempDir.resolve("resources.yml").toFile();
        UUID playerId = UUID.randomUUID();
        YamlConfiguration snapshot = new YamlConfiguration();
        snapshot.set("pending-resets." + playerId, true);

        try (AsyncStorageWriter writer = new AsyncStorageWriter(LOGGER)) {
            boolean persisted = ResourceService.persistResourceSnapshot(
                            writer, file, snapshot.saveToString())
                    .get(5, TimeUnit.SECONDS);

            assertTrue(
                    persisted, "completion must not report success before the atomic file write succeeds");
        }

        YamlConfiguration reloaded = SafeStorage.loadWithFallback(file, LOGGER);
        assertTrue(reloaded.getBoolean("pending-resets." + playerId));
    }
}
