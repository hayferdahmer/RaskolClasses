// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.combat.lab;

import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.Map;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import dev.raskol.classes.item.service.ItemRegistry;

@DisplayName("Combat Lab: equipment runner input contract")
class CombatLabEquipmentRunnerTest {

    private static final YamlConfiguration CONFIG = new YamlConfiguration();
    private static final ItemRegistry EMPTY_REGISTRY = new ItemRegistry(List.of(), Map.of());

    @Test
    @DisplayName("runner rejects a sample size below the statistical minimum before simulation")
    void rejectsInsufficientIterations() {
        assertThrows(
                IllegalArgumentException.class,
                () -> CombatLabEquipmentRunner.run(CONFIG, EMPTY_REGISTRY, 1L, 1199, "a".repeat(40)));
    }

    @Test
    @DisplayName("runner requires a full lowercase source commit SHA")
    void rejectsInvalidSourceCommit() {
        assertThrows(
                IllegalArgumentException.class,
                () -> CombatLabEquipmentRunner.run(CONFIG, EMPTY_REGISTRY, 1L, 1200, "short"));
    }
}
