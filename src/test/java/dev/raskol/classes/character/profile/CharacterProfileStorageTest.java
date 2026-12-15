// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.character.profile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.File;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import dev.raskol.classes.storage.AsyncStorageWriter;

class CharacterProfileStorageTest {

    private static final Logger LOGGER = Logger.getLogger("CharacterProfileStorageTest");

    @TempDir
    Path tempDir;

    @Test
    void createsLegacyPlayerAtLevelOneExactlyOnce() {
        UUID playerId = UUID.fromString("d5c2d5c2-5c2d-4d5c-8c2d-5c2d5c2d5c2d");
        try (AsyncStorageWriter writer = new AsyncStorageWriter(LOGGER)) {
            File file = new File(tempDir.toFile(), "characters.yml");
            CharacterProfileStorage storage = new CharacterProfileStorage(file, writer, LOGGER, () -> 100L);

            CharacterProfile first = storage.ensureProfile(playerId);
            CharacterProfile second = storage.ensureProfile(playerId);

            assertEquals(1, first.level());
            assertEquals(0, first.experienceIntoLevel());
            assertEquals(first, second);
            assertEquals(100L, first.createdAtMillis());
            assertEquals(100L, first.updatedAtMillis());
        }
    }

    @Test
    void persistsProfileAndReloadsItWithoutResettingProgress() throws Exception {
        UUID playerId = UUID.fromString("8a4d8a4d-4d8a-4d8a-8d4a-4d8a4d8a4d8a");
        File file = new File(tempDir.toFile(), "characters.yml");
        CharacterProfile expected;
        try (AsyncStorageWriter writer = new AsyncStorageWriter(LOGGER)) {
            CharacterProfileStorage storage = new CharacterProfileStorage(file, writer, LOGGER, () -> 100L);
            storage.ensureProfile(playerId);
            expected = new CharacterProfile(playerId, 1, 7, 425L, 100L, 200L);
            storage.upsert(expected);
            org.junit.jupiter.api.Assertions.assertTrue(storage.saveIfDirty());
            org.junit.jupiter.api.Assertions.assertTrue(writer.closeAndAwait(java.time.Duration.ofSeconds(5)));
        }

        try (AsyncStorageWriter writer = new AsyncStorageWriter(LOGGER)) {
            CharacterProfileStorage reloaded = new CharacterProfileStorage(file, writer, LOGGER, () -> 300L);

            assertEquals(expected, reloaded.find(playerId).orElseThrow());
            assertNotEquals(300L, reloaded.find(playerId).orElseThrow().createdAtMillis());
        }
    }

    @Test
    void migratesLegacySchemaWithoutResettingExistingProfileFields() throws Exception {
        UUID playerId = UUID.fromString("7b3a7b3a-3a7b-4a3a-8b3a-3a7b3a7b3a7b");
        File file = new File(tempDir.toFile(), "characters.yml");
        YamlConfiguration legacy = new YamlConfiguration();
        legacy.set("profiles." + playerId + ".level", 23);
        java.nio.file.Files.writeString(file.toPath(), legacy.saveToString());

        try (AsyncStorageWriter writer = new AsyncStorageWriter(LOGGER)) {
            CharacterProfileStorage storage = new CharacterProfileStorage(file, writer, LOGGER, () -> 500L);
            CharacterProfile migrated = storage.find(playerId).orElseThrow();

            assertEquals(23, migrated.level());
            assertEquals(0L, migrated.experienceIntoLevel());
            assertEquals(500L, migrated.createdAtMillis());
            assertEquals(500L, migrated.updatedAtMillis());
            org.junit.jupiter.api.Assertions.assertTrue(storage.isDirty());
            org.junit.jupiter.api.Assertions.assertTrue(storage.saveIfDirty());
            org.junit.jupiter.api.Assertions.assertTrue(writer.closeAndAwait(java.time.Duration.ofSeconds(5)));
        }

        try (AsyncStorageWriter writer = new AsyncStorageWriter(LOGGER)) {
            CharacterProfileStorage reloaded = new CharacterProfileStorage(file, writer, LOGGER, () -> 900L);
            assertEquals(23, reloaded.find(playerId).orElseThrow().level());
            org.junit.jupiter.api.Assertions.assertFalse(reloaded.isDirty());
        }
    }

    @Test
    void loadsValidBackupWhenPrimaryFileIsCorrupt() throws Exception {
        UUID playerId = UUID.fromString("6a5d6a5d-5d6a-4a5d-8d6a-5d6a5d6a5d6a");
        File file = new File(tempDir.toFile(), "characters.yml");
        YamlConfiguration backup = new YamlConfiguration();
        String base = "profiles." + playerId;
        backup.set("schema-version", 1);
        backup.set(base + ".schema-version", 1);
        backup.set(base + ".level", 12);
        backup.set(base + ".experience", 200L);
        backup.set(base + ".created-at", 100L);
        backup.set(base + ".updated-at", 200L);
        File backupFile = new File(tempDir.toFile(), "characters.yml.bak");
        java.nio.file.Files.writeString(backupFile.toPath(), backup.saveToString());
        java.nio.file.Files.writeString(file.toPath(), "schema-version: [broken");

        try (AsyncStorageWriter writer = new AsyncStorageWriter(LOGGER)) {
            CharacterProfileStorage storage = new CharacterProfileStorage(file, writer, LOGGER, () -> 300L);

            CharacterProfile restored = storage.find(playerId).orElseThrow();
            assertEquals(12, restored.level());
            assertEquals(200L, restored.experienceIntoLevel());
            org.junit.jupiter.api.Assertions.assertTrue(storage.isDirty());
            org.junit.jupiter.api.Assertions.assertTrue(storage.saveIfDirty());
            org.junit.jupiter.api.Assertions.assertTrue(writer.closeAndAwait(java.time.Duration.ofSeconds(5)));
        }

        YamlConfiguration restored = YamlConfiguration.loadConfiguration(file);
        assertEquals(3, restored.getInt("schema-version"));
        assertEquals(12, restored.getInt("profiles." + playerId + ".level"));
        assertEquals(200L, restored.getLong("profiles." + playerId + ".experience"));
    }

    @Test
    void rejectsUnsupportedFutureSchemaWithoutRewritingIt() throws Exception {
        File file = new File(tempDir.toFile(), "characters.yml");
        String original = "schema-version: 99\nprofiles: {}\n";
        java.nio.file.Files.writeString(file.toPath(), original);

        try (AsyncStorageWriter writer = new AsyncStorageWriter(LOGGER)) {
            assertThrows(
                    IllegalStateException.class, () -> new CharacterProfileStorage(file, writer, LOGGER, () -> 100L));
        }
        assertEquals(original, java.nio.file.Files.readString(file.toPath()));
    }

    @Test
    void rejectsOutOfRangeProfileInsteadOfClampingItToLevelOne() throws Exception {
        UUID playerId = UUID.fromString("2c4e2c4e-4e2c-4c4e-8c4e-4e2c4e2c4e2c");
        File file = new File(tempDir.toFile(), "characters.yml");
        YamlConfiguration yaml = new YamlConfiguration();
        String base = "profiles." + playerId;
        yaml.set("schema-version", 1);
        yaml.set(base + ".schema-version", 1);
        yaml.set(base + ".level", 0);
        yaml.set(base + ".experience", 0L);
        yaml.set(base + ".created-at", 100L);
        yaml.set(base + ".updated-at", 100L);
        java.nio.file.Files.writeString(file.toPath(), yaml.saveToString());

        try (AsyncStorageWriter writer = new AsyncStorageWriter(LOGGER)) {
            assertThrows(
                    IllegalStateException.class, () -> new CharacterProfileStorage(file, writer, LOGGER, () -> 200L));
        }
    }

    @Test
    void rejectsMalformedExistingProfileInsteadOfSilentlyResettingIt() throws Exception {
        File file = new File(tempDir.toFile(), "characters.yml");
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("schema-version", 1);
        yaml.set("profiles.not-a-uuid.level", 42);
        java.nio.file.Files.writeString(file.toPath(), yaml.saveToString());

        try (AsyncStorageWriter writer = new AsyncStorageWriter(LOGGER)) {
            assertThrows(
                    IllegalStateException.class, () -> new CharacterProfileStorage(file, writer, LOGGER, () -> 100L));
        }
    }

    @Test
    void rejectsMalformedProfilesSectionInsteadOfTreatingItAsEmpty() throws Exception {
        File file = new File(tempDir.toFile(), "characters.yml");
        String original = "schema-version: 3\nprofiles: 42\n";
        java.nio.file.Files.writeString(file.toPath(), original);

        try (AsyncStorageWriter writer = new AsyncStorageWriter(LOGGER)) {
            assertThrows(
                    IllegalStateException.class, () -> new CharacterProfileStorage(file, writer, LOGGER, () -> 100L));
        }
        assertEquals(original, java.nio.file.Files.readString(file.toPath()));
    }

    @Test
    void rejectsUnknownTopLevelFieldsInsteadOfDroppingThemOnSave() throws Exception {
        File file = new File(tempDir.toFile(), "characters.yml");
        String original = "schema-version: 3\nprofiles: {}\nunrelated-section:\n  value: 42\n";
        java.nio.file.Files.writeString(file.toPath(), original);

        try (AsyncStorageWriter writer = new AsyncStorageWriter(LOGGER)) {
            assertThrows(
                    IllegalStateException.class, () -> new CharacterProfileStorage(file, writer, LOGGER, () -> 100L));
        }
        assertEquals(original, java.nio.file.Files.readString(file.toPath()));
    }

    @Test
    void rejectsUnknownProfileFieldsInsteadOfDroppingThemOnSave() throws Exception {
        UUID playerId = UUID.fromString("9d8c7b6a-5f4e-4d3c-8b2a-1f0e9d8c7b6a");
        File file = new File(tempDir.toFile(), "characters.yml");
        YamlConfiguration yaml = new YamlConfiguration();
        String base = "profiles." + playerId;
        yaml.set("schema-version", 3);
        yaml.set(base + ".schema-version", 1);
        yaml.set(base + ".level", 12);
        yaml.set(base + ".experience", 50L);
        yaml.set(base + ".created-at", 100L);
        yaml.set(base + ".updated-at", 200L);
        yaml.set(base + ".future-field", "must-not-be-lost");
        String original = yaml.saveToString();
        java.nio.file.Files.writeString(file.toPath(), original);

        try (AsyncStorageWriter writer = new AsyncStorageWriter(LOGGER)) {
            assertThrows(
                    IllegalStateException.class, () -> new CharacterProfileStorage(file, writer, LOGGER, () -> 300L));
        }
        assertEquals(original, java.nio.file.Files.readString(file.toPath()));
    }

    @Test
    void recordsQuestRewardAndProfileInOneDurableSnapshot() throws Exception {
        UUID playerId = UUID.fromString("4a8d4a8d-8d4a-4a8d-8d4a-4a8d4a8d4a8d");
        String rewardId = "quest:crypt-depths:4a8d4a8d-8d4a-4a8d-8d4a-4a8d4a8d4a8d";
        File file = new File(tempDir.toFile(), "characters.yml");
        CharacterProfile expected = new CharacterProfile(playerId, 1, 3, 42L, 100L, 200L);

        try (AsyncStorageWriter writer = new AsyncStorageWriter(LOGGER)) {
            CharacterProfileStorage storage = new CharacterProfileStorage(file, writer, LOGGER, () -> 100L);
            storage.ensureProfile(playerId);

            org.junit.jupiter.api.Assertions.assertTrue(
                    storage.recordQuestRewardIfAbsent(playerId, rewardId, expected));
            org.junit.jupiter.api.Assertions.assertFalse(storage.recordQuestRewardIfAbsent(
                    playerId, rewardId, new CharacterProfile(playerId, 1, 4, 0L, 100L, 300L)));
            assertEquals(expected, storage.find(playerId).orElseThrow());
            org.junit.jupiter.api.Assertions.assertTrue(storage.saveIfDirty());
            org.junit.jupiter.api.Assertions.assertTrue(writer.closeAndAwait(java.time.Duration.ofSeconds(5)));
        }

        try (AsyncStorageWriter writer = new AsyncStorageWriter(LOGGER)) {
            CharacterProfileStorage reloaded = new CharacterProfileStorage(file, writer, LOGGER, () -> 400L);

            org.junit.jupiter.api.Assertions.assertFalse(
                    reloaded.recordQuestRewardIfAbsent(playerId, rewardId, expected));
            assertEquals(expected, reloaded.find(playerId).orElseThrow());
            org.junit.jupiter.api.Assertions.assertFalse(reloaded.isDirty());
        }
    }

    @Test
    void migratesStorageSchemaOneToThreeWithoutChangingProfileData() throws Exception {
        UUID playerId = UUID.fromString("5b9e5b9e-9e5b-4b9e-9e5b-9e5b9e5b9e5b");
        File file = new File(tempDir.toFile(), "characters.yml");
        YamlConfiguration yaml = new YamlConfiguration();
        String base = "profiles." + playerId;
        yaml.set("schema-version", 1);
        yaml.set(base + ".schema-version", 1);
        yaml.set(base + ".level", 27);
        yaml.set(base + ".experience", 1234L);
        yaml.set(base + ".created-at", 100L);
        yaml.set(base + ".updated-at", 200L);
        java.nio.file.Files.writeString(file.toPath(), yaml.saveToString());

        try (AsyncStorageWriter writer = new AsyncStorageWriter(LOGGER)) {
            CharacterProfileStorage storage = new CharacterProfileStorage(file, writer, LOGGER, () -> 500L);

            assertEquals(27, storage.find(playerId).orElseThrow().level());
            assertEquals(1234L, storage.find(playerId).orElseThrow().experienceIntoLevel());
            org.junit.jupiter.api.Assertions.assertTrue(storage.isDirty());
            org.junit.jupiter.api.Assertions.assertTrue(storage.saveIfDirty());
            org.junit.jupiter.api.Assertions.assertTrue(writer.closeAndAwait(java.time.Duration.ofSeconds(5)));
        }

        YamlConfiguration migrated = YamlConfiguration.loadConfiguration(file);
        assertEquals(3, migrated.getInt("schema-version"));
        assertEquals(1, migrated.getInt(base + ".schema-version"));
        assertEquals(27, migrated.getInt(base + ".level"));
        assertEquals(1234L, migrated.getLong(base + ".experience"));
    }

    @Test
    void persistsSpecializationStateInsideTheCharacterProfileSnapshot() throws Exception {
        UUID playerId = UUID.fromString("1a2b3c4d-5e6f-4a2b-8c3d-4e5f6a7b8c9d");
        File file = new File(tempDir.toFile(), "characters.yml");

        try (AsyncStorageWriter writer = new AsyncStorageWriter(LOGGER)) {
            CharacterProfileStorage storage = new CharacterProfileStorage(file, writer, LOGGER, () -> 100L);
            storage.ensureProfile(playerId);
            storage.setSpecializationMain(playerId, "fire");
            storage.setSpecializationRanks(playerId, "fire", Map.of("fireball", 2, "pyroblast", 1));

            org.junit.jupiter.api.Assertions.assertTrue(storage.saveIfDirty());
            org.junit.jupiter.api.Assertions.assertTrue(writer.closeAndAwait(java.time.Duration.ofSeconds(5)));
        }

        YamlConfiguration saved = YamlConfiguration.loadConfiguration(file);
        String profile = "profiles." + playerId;
        assertEquals(3, saved.getInt("schema-version"));
        assertEquals("fire", saved.getString(profile + ".specialization.main"));
        assertEquals(2, saved.getInt(profile + ".specialization.ranks.fire.fireball"));
        assertEquals(1, saved.getInt(profile + ".specialization.ranks.fire.pyroblast"));

        try (AsyncStorageWriter writer = new AsyncStorageWriter(LOGGER)) {
            CharacterProfileStorage reloaded = new CharacterProfileStorage(file, writer, LOGGER, () -> 300L);
            assertEquals("fire", reloaded.getSpecializationMain(playerId));
            assertEquals(Map.of("fireball", 2, "pyroblast", 1), reloaded.getSpecializationRanks(playerId, "fire"));
            org.junit.jupiter.api.Assertions.assertFalse(reloaded.isDirty());
        }
    }

    @Test
    void clearsAllSelectedSpecializationTreesAtomicallyAndPreservesMainSpec() throws Exception {
        UUID playerId = UUID.fromString("6b5c4d3e-2f1a-4b6c-8d7e-9f0a1b2c3d4e");
        File file = new File(tempDir.toFile(), "characters.yml");

        try (AsyncStorageWriter writer = new AsyncStorageWriter(LOGGER)) {
            CharacterProfileStorage storage = new CharacterProfileStorage(file, writer, LOGGER, () -> 100L);
            storage.ensureProfile(playerId);
            storage.setSpecializationMain(playerId, "fire");
            storage.setSpecializationRanks(playerId, "fire", Map.of("inferno", 1));
            storage.setSpecializationRanks(playerId, "arcane", Map.of("arcane_blast", 2));
            storage.setSpecializationRanks(playerId, "frost", Map.of("ice_lance", 1));

            storage.clearSpecializationRanks(playerId, List.of("fire", "arcane", "frost"));

            assertEquals("fire", storage.getSpecializationMain(playerId));
            assertEquals(List.of(), storage.storedSpecializationTreeIds(playerId));
            assertEquals(Map.of(), storage.getSpecializationRanks(playerId, "fire"));
            org.junit.jupiter.api.Assertions.assertTrue(storage.saveIfDirty());
            org.junit.jupiter.api.Assertions.assertTrue(writer.closeAndAwait(java.time.Duration.ofSeconds(5)));
        }

        try (AsyncStorageWriter writer = new AsyncStorageWriter(LOGGER)) {
            CharacterProfileStorage reloaded = new CharacterProfileStorage(file, writer, LOGGER, () -> 300L);
            assertEquals("fire", reloaded.getSpecializationMain(playerId));
            assertEquals(List.of(), reloaded.storedSpecializationTreeIds(playerId));
            org.junit.jupiter.api.Assertions.assertFalse(reloaded.isDirty());
        }
    }

    @Test
    void resetSpecializationAtomicallyClearsMainAndAllSelectedTreesAcrossReload() throws Exception {
        UUID playerId = UUID.fromString("4a3b2c1d-0e9f-4a3b-8c7d-6e5f4a3b2c1d");
        File file = new File(tempDir.toFile(), "reset-specialization.yml");

        try (AsyncStorageWriter writer = new AsyncStorageWriter(LOGGER)) {
            CharacterProfileStorage storage = new CharacterProfileStorage(file, writer, LOGGER, () -> 100L);
            storage.ensureProfile(playerId);
            storage.setSpecializationMain(playerId, "fire");
            storage.setSpecializationRanks(playerId, "fire", Map.of("inferno", 1));
            storage.setSpecializationRanks(playerId, "arcane", Map.of("arcane_blast", 2));
            storage.setSpecializationRanks(playerId, "frost", Map.of("ice_lance", 1));

            storage.resetSpecialization(playerId, List.of("fire", "arcane", "frost"));

            assertEquals(null, storage.getSpecializationMain(playerId));
            assertEquals(List.of(), storage.storedSpecializationTreeIds(playerId));
            org.junit.jupiter.api.Assertions.assertTrue(storage.saveIfDirty());
            org.junit.jupiter.api.Assertions.assertTrue(writer.closeAndAwait(java.time.Duration.ofSeconds(5)));
        }

        try (AsyncStorageWriter writer = new AsyncStorageWriter(LOGGER)) {
            CharacterProfileStorage reloaded = new CharacterProfileStorage(file, writer, LOGGER, () -> 300L);
            assertEquals(null, reloaded.getSpecializationMain(playerId));
            assertEquals(List.of(), reloaded.storedSpecializationTreeIds(playerId));
            org.junit.jupiter.api.Assertions.assertFalse(reloaded.isDirty());
        }
    }

    @Test
    void invalidTreeIdPreventsPartialMainSpecializationReset() throws Exception {
        UUID playerId = UUID.fromString("3b2c1d0e-9f8a-4b3c-8d7e-6f5a4b3c2d1e");
        File file = new File(tempDir.toFile(), "invalid-reset-specialization.yml");

        try (AsyncStorageWriter writer = new AsyncStorageWriter(LOGGER)) {
            CharacterProfileStorage storage = new CharacterProfileStorage(file, writer, LOGGER, () -> 100L);
            storage.ensureProfile(playerId);
            storage.setSpecializationMain(playerId, "fire");
            storage.setSpecializationRanks(playerId, "fire", Map.of("inferno", 1));
            storage.setSpecializationRanks(playerId, "arcane", Map.of("arcane_blast", 2));

            assertThrows(
                    IllegalArgumentException.class,
                    () -> storage.resetSpecialization(playerId, List.of("fire", "invalid tree")));

            assertEquals("fire", storage.getSpecializationMain(playerId));
            assertEquals(Map.of("inferno", 1), storage.getSpecializationRanks(playerId, "fire"));
            assertEquals(Map.of("arcane_blast", 2), storage.getSpecializationRanks(playerId, "arcane"));
        }
    }

    @Test
    void clearingOneSpecializationTreePreservesOtherTreesAndMainSpecAcrossReload() throws Exception {
        UUID playerId = UUID.fromString("5d4c3b2a-1f0e-4d5c-8b7a-6c5d4e3f2a1b");
        File file = new File(tempDir.toFile(), "single-specialization-reset.yml");

        try (AsyncStorageWriter writer = new AsyncStorageWriter(LOGGER)) {
            CharacterProfileStorage storage = new CharacterProfileStorage(file, writer, LOGGER, () -> 100L);
            storage.ensureProfile(playerId);
            storage.setSpecializationMain(playerId, "fire");
            storage.setSpecializationRanks(playerId, "fire", Map.of("inferno", 1));
            storage.setSpecializationRanks(playerId, "arcane", Map.of("arcane_blast", 2));
            storage.setSpecializationRanks(playerId, "frost", Map.of("ice_lance", 1));

            storage.clearSpecializationRanks(playerId, List.of("fire"));

            assertEquals("fire", storage.getSpecializationMain(playerId));
            assertEquals(Map.of(), storage.getSpecializationRanks(playerId, "fire"));
            assertEquals(Map.of("arcane_blast", 2), storage.getSpecializationRanks(playerId, "arcane"));
            assertEquals(Map.of("ice_lance", 1), storage.getSpecializationRanks(playerId, "frost"));
            org.junit.jupiter.api.Assertions.assertTrue(storage.saveIfDirty());
            org.junit.jupiter.api.Assertions.assertTrue(writer.closeAndAwait(java.time.Duration.ofSeconds(5)));
        }

        try (AsyncStorageWriter writer = new AsyncStorageWriter(LOGGER)) {
            CharacterProfileStorage reloaded = new CharacterProfileStorage(file, writer, LOGGER, () -> 300L);
            assertEquals("fire", reloaded.getSpecializationMain(playerId));
            assertEquals(Map.of(), reloaded.getSpecializationRanks(playerId, "fire"));
            assertEquals(Map.of("arcane_blast", 2), reloaded.getSpecializationRanks(playerId, "arcane"));
            assertEquals(Map.of("ice_lance", 1), reloaded.getSpecializationRanks(playerId, "frost"));
            org.junit.jupiter.api.Assertions.assertFalse(reloaded.isDirty());
        }
    }

    @Test
    void invalidTreeIdPreventsPartialSpecializationReset() throws Exception {
        UUID playerId = UUID.fromString("7c6d5e4f-3a2b-4c5d-9e8f-0a1b2c3d4e5f");
        File file = new File(tempDir.toFile(), "invalid-specialization-reset.yml");

        try (AsyncStorageWriter writer = new AsyncStorageWriter(LOGGER)) {
            CharacterProfileStorage storage = new CharacterProfileStorage(file, writer, LOGGER, () -> 100L);
            storage.ensureProfile(playerId);
            storage.setSpecializationMain(playerId, "fire");
            storage.setSpecializationRanks(playerId, "fire", Map.of("inferno", 1));
            storage.setSpecializationRanks(playerId, "arcane", Map.of("arcane_blast", 2));

            org.junit.jupiter.api.Assertions.assertThrows(
                    IllegalArgumentException.class,
                    () -> storage.clearSpecializationRanks(playerId, List.of("fire", "invalid tree")));

            assertEquals(Map.of("inferno", 1), storage.getSpecializationRanks(playerId, "fire"));
            assertEquals(Map.of("arcane_blast", 2), storage.getSpecializationRanks(playerId, "arcane"));
        }
    }

    @Test
    void rejectsMalformedQuestRewardLedgerInsteadOfIgnoringIt() throws Exception {
        UUID playerId = UUID.fromString("3c7f3c7f-7f3c-4c7f-8c7f-3c7f3c7f3c7f");
        File file = new File(tempDir.toFile(), "characters.yml");
        YamlConfiguration yaml = new YamlConfiguration();
        String profile = "profiles." + playerId;
        yaml.set("schema-version", 2);
        yaml.set(profile + ".schema-version", 1);
        yaml.set(profile + ".level", 1);
        yaml.set(profile + ".experience", 0L);
        yaml.set(profile + ".created-at", 100L);
        yaml.set(profile + ".updated-at", 100L);
        yaml.set("processed-quest-rewards." + playerId, List.of(42));
        java.nio.file.Files.writeString(file.toPath(), yaml.saveToString());

        try (AsyncStorageWriter writer = new AsyncStorageWriter(LOGGER)) {
            assertThrows(
                    IllegalStateException.class, () -> new CharacterProfileStorage(file, writer, LOGGER, () -> 200L));
        }
    }

    @Test
    void rejectsQuestRewardReceiptsWithoutACharacterProfile() throws Exception {
        UUID playerId = UUID.fromString("2b6e2b6e-6e2b-4b6e-8b6e-6e2b6e2b6e2b");
        File file = new File(tempDir.toFile(), "characters.yml");
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("schema-version", 2);
        yaml.set("processed-quest-rewards." + playerId, List.of("quest:crypt-depths:" + playerId));
        java.nio.file.Files.writeString(file.toPath(), yaml.saveToString());

        try (AsyncStorageWriter writer = new AsyncStorageWriter(LOGGER)) {
            assertThrows(
                    IllegalStateException.class, () -> new CharacterProfileStorage(file, writer, LOGGER, () -> 200L));
        }
    }
}
