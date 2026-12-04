// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.config;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class DamageIndicatorConfigTest {

    @Test
    void packagedConfigContainsEnabledIndicatorsAndBoundedRuntimeDefaults() {
        try (InputStream stream = getClass().getClassLoader().getResourceAsStream("config.yml")) {
            assertNotNull(stream, "тест должен читать настоящий src/main/resources/config.yml");
            YamlConfiguration config =
                    YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8));

            assertAll(
                    () -> assertTrue(config.getBoolean("damage-indicators.enabled")),
                    () -> assertEquals(24, config.getInt("damage-indicators.duration-ticks")),
                    () -> assertEquals(1.8, config.getDouble("damage-indicators.height-offset"), 1.0e-9),
                    () -> assertEquals(256, config.getInt("damage-indicators.max-active-displays")),
                    () -> assertEquals(6, config.getInt("damage-indicators.max-per-target")),
                    () -> assertTrue(
                            config.getInt("damage-indicators.duration-ticks") >= 5
                                    && config.getInt("damage-indicators.duration-ticks") <= 60,
                            "duration-ticks должен находиться в диапазоне clamp 5..60"),
                    () -> assertTrue(
                            config.getDouble("damage-indicators.height-offset") >= 0.8
                                    && config.getDouble("damage-indicators.height-offset") <= 3.5,
                            "height-offset должен находиться в диапазоне clamp 0.8..3.5"),
                    () -> assertTrue(
                            config.getInt("damage-indicators.max-active-displays") >= 16
                                    && config.getInt("damage-indicators.max-active-displays") <= 1024,
                            "max-active-displays должен находиться в диапазоне clamp 16..1024"),
                    () -> assertTrue(
                            config.getInt("damage-indicators.max-per-target") >= 1
                                    && config.getInt("damage-indicators.max-per-target") <= 16,
                            "max-per-target должен находиться в диапазоне clamp 1..16"));
        } catch (java.io.IOException exception) {
            throw new AssertionError("не удалось прочитать упакованный config.yml", exception);
        }
    }
}
