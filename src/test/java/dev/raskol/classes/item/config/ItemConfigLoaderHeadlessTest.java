// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.item.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import dev.raskol.classes.classsystem.PlayerClass;
import dev.raskol.classes.item.model.ItemRarity;
import dev.raskol.classes.item.service.ItemRegistry;
import dev.raskol.classes.spec.Spec;

@DisplayName("ItemConfigLoader: headless production loading")
class ItemConfigLoaderHeadlessTest {

    @Test
    @DisplayName("production items.yml загружается без Bukkit Registry и сохраняет предметы всех классов")
    void loadsProductionRegistryWithoutPaperRegistry() throws Exception {
        List<String> warnings = new ArrayList<>();
        ItemRegistry registry = ItemConfigLoader.loadHeadless(new File("src/main/resources/items.yml"), warnings::add);

        assertTrue(registry.size() > 0);
        assertTrue(registry.all().stream().anyMatch(item -> item.rarity() == ItemRarity.EPIC));
        for (PlayerClass playerClass : PlayerClass.values()) {
            assertFalse(
                    registry.all().stream()
                            .filter(item -> item.playerClass() == playerClass)
                            .toList()
                            .isEmpty(),
                    "В реестре должны быть предметы класса " + playerClass);
        }
    }

    @Test
    @DisplayName("18 специализаций используют реальные классовые шаблоны без выдуманной spec-экипировки")
    void loadsClassScopedTemplatesForAllSpecializations() throws Exception {
        ItemRegistry registry = ItemConfigLoader.loadHeadless(new File("src/main/resources/items.yml"));
        for (Spec spec : Spec.values()) {
            String classId = spec.playerClass().name().toLowerCase(java.util.Locale.ROOT);
            List<dev.raskol.classes.item.model.ItemDefinition> items = registry.all().stream()
                    .filter(item -> item.playerClass() == spec.playerClass())
                    .toList();
            assertTrue(items.size() >= 45, spec.id());
            assertTrue(items.stream().allMatch(item -> item.spec() == null), spec.id());
            assertTrue(items.stream().allMatch(item -> (classId + "_regalia").equals(item.setId())), spec.id());
        }
    }

    @Test
    @DisplayName("headless material validator отклоняет некорректный идентификатор")
    void rejectsInvalidMaterialIdentifier() {
        org.junit.jupiter.api.Assertions.assertThrows(
                IllegalArgumentException.class, () -> ItemValidator.validateMaterialSyntax("minecraft:stone;rm -rf"));
    }
}
