// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.classsystem;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import dev.raskol.classes.storage.AsyncStorageWriter;
import dev.raskol.classes.storage.SafeStorage;

/**
 * Durable baseline of the last class successfully reconciled against LuckPerms.
 *
 * <p>This file is deliberately separate from characters.yml: LuckPerms remains
 * the sole class authority, while this store only remembers the last safe
 * observation needed to detect class changes across plugin/server downtime.</p>
 */
public final class ClassBaselineStorage {

    public static final String FILE_NAME = "class-baselines.yml";
    private static final int SCHEMA_VERSION = 1;
    private static final String PLAYERS_PATH = "players";

    private final File file;
    private final AsyncStorageWriter writer;
    private final Logger logger;
    private final Map<UUID, PlayerClass> baselines = new LinkedHashMap<>();

    private volatile boolean available = true;
    private boolean dirty;
    private long generation;

    public ClassBaselineStorage(File file, AsyncStorageWriter writer, Logger logger) {
        this.file = Objects.requireNonNull(file, "file");
        this.writer = Objects.requireNonNull(writer, "writer");
        this.logger = Objects.requireNonNull(logger, "logger");
        load();
    }

    private void load() {
        final SafeStorage.LoadResult loaded;
        try {
            loaded = SafeStorage.load(file, logger);
        } catch (SafeStorage.StorageLoadException exception) {
            available = false;
            logger.log(
                    Level.SEVERE,
                    "ClassBaselineStorage: baseline отключён; повреждённые или недоступные данные не будут перезаписаны",
                    exception);
            return;
        }

        if (loaded.status() == SafeStorage.LoadStatus.NEW) {
            return;
        }

        try {
            YamlConfiguration yaml = loaded.configuration();
            rejectUnknownKeys(yaml, java.util.Set.of("schema-version", PLAYERS_PATH), "root");
            Object rawVersion = yaml.get("schema-version");
            if (!(rawVersion instanceof Number number) || number.doubleValue() != SCHEMA_VERSION) {
                throw new IllegalStateException("Неподдерживаемая schema-version в " + FILE_NAME);
            }

            ConfigurationSection players = yaml.getConfigurationSection(PLAYERS_PATH);
            if (yaml.contains(PLAYERS_PATH) && players == null) {
                throw new IllegalStateException(
                        "Раздел players в " + FILE_NAME + " должен быть YAML-разделом");
            }
            if (players == null) {
                return;
            }

            for (String rawUuid : players.getKeys(false)) {
                UUID uuid;
                try {
                    uuid = UUID.fromString(rawUuid);
                } catch (IllegalArgumentException exception) {
                    throw new IllegalStateException(
                            "Некорректный UUID в " + FILE_NAME + ": " + rawUuid, exception);
                }

                Object rawClass = players.get(rawUuid);
                if (!(rawClass instanceof String className)) {
                    throw new IllegalStateException(
                            "Baseline класса игрока " + rawUuid + " должен быть строкой");
                }

                PlayerClass playerClass;
                try {
                    playerClass = PlayerClass.valueOf(className.toUpperCase(java.util.Locale.ROOT));
                } catch (IllegalArgumentException exception) {
                    throw new IllegalStateException(
                            "Неизвестный класс в baseline для " + rawUuid + ": " + className, exception);
                }
                baselines.put(uuid, playerClass);
            }
        } catch (RuntimeException exception) {
            available = false;
            baselines.clear();
            logger.log(
                    Level.SEVERE,
                    "ClassBaselineStorage: baseline отключён из-за неизвестной схемы/значений; исходный файл сохранён",
                    exception);
        }
    }

    private static void rejectUnknownKeys(
            ConfigurationSection section, java.util.Set<String> allowed, String context) {
        for (String key : section.getKeys(false)) {
            if (!allowed.contains(key)) {
                throw new IllegalStateException(
                        "Неизвестное поле " + key + " в " + FILE_NAME + " (" + context + "); запись запрещена");
            }
        }
    }

    public synchronized boolean isAvailable() {
        return available;
    }

    public synchronized PlayerClass get(UUID uuid) {
        return uuid == null || !available ? null : baselines.get(uuid);
    }

    public synchronized CompletableFuture<Boolean> record(UUID uuid, PlayerClass playerClass) {
        if (uuid == null || playerClass == null || !available) {
            return CompletableFuture.completedFuture(false);
        }
        if (baselines.get(uuid) == playerClass) {
            return dirty ? saveSnapshot() : CompletableFuture.completedFuture(true);
        }
        baselines.put(uuid, playerClass);
        markDirty();
        return saveSnapshot();
    }

    public synchronized CompletableFuture<Boolean> remove(UUID uuid) {
        if (uuid == null || !available) {
            return CompletableFuture.completedFuture(false);
        }
        if (baselines.remove(uuid) == null) {
            return dirty ? saveSnapshot() : CompletableFuture.completedFuture(true);
        }
        markDirty();
        return saveSnapshot();
    }

    /** Повторяет запись последнего снимка, если предыдущая постановка в очередь не удалась. */
    public synchronized CompletableFuture<Boolean> saveIfDirty() {
        return !available || !dirty ? CompletableFuture.completedFuture(!dirty) : saveSnapshot();
    }

    private void markDirty() {
        dirty = true;
        generation++;
    }

    private CompletableFuture<Boolean> saveSnapshot() {
        long expectedGeneration = generation;
        String snapshot = serialize();
        return writer.submit(file, snapshot).thenApply(successful -> {
            synchronized (ClassBaselineStorage.this) {
                if (Boolean.TRUE.equals(successful) && generation == expectedGeneration) {
                    dirty = false;
                }
            }
            if (!Boolean.TRUE.equals(successful)) {
                logger.severe(
                        "ClassBaselineStorage: не удалось сохранить class-baselines.yml; baseline останется dirty");
            }
            return Boolean.TRUE.equals(successful);
        });
    }

    private synchronized String serialize() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("schema-version", SCHEMA_VERSION);
        for (Map.Entry<UUID, PlayerClass> entry : baselines.entrySet()) {
            yaml.set(PLAYERS_PATH + "." + entry.getKey(), entry.getValue().name());
        }
        return yaml.saveToString();
    }
}
