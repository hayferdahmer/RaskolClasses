// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.combat.lab;

import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.File;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Combat Lab: probe runner input contract")
class CombatLabRunnerTest {

    private static final YamlConfiguration CONFIG =
            YamlConfiguration.loadConfiguration(new File("src/main/resources/config.yml"));

    @Test
    @DisplayName("runner rejects a sample size below the statistical minimum")
    void rejectsInsufficientIterations() {
        assertThrows(IllegalArgumentException.class,
                () -> CombatLabRunner.run(CONFIG, 1L, 1199, "a".repeat(40)));
    }

    @Test
    @DisplayName("runner requires a full lowercase source commit SHA")
    void rejectsInvalidSourceCommit() {
        assertThrows(IllegalArgumentException.class,
                () -> CombatLabRunner.run(CONFIG, 1L, 1200, "short"));
    }
}
