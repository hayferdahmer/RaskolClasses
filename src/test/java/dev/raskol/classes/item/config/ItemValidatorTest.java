// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.item.config;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class ItemValidatorTest {

    @Test
    void acceptsValidVanillaGoldenArmorMaterials() {
        assertDoesNotThrow(() -> ItemValidator.validateMaterial("GOLDEN_CHESTPLATE"));
        assertDoesNotThrow(() -> ItemValidator.validateMaterial("GOLDEN_LEGGINGS"));
        assertDoesNotThrow(() -> ItemValidator.validateMaterial("GOLDEN_BOOTS"));
    }

    @Test
    void rejectsLegacyUnknownGoldArmorAliases() {
        assertThrows(IllegalArgumentException.class, () -> ItemValidator.validateMaterial("GOLD_CHESTPLATE"));
        assertThrows(IllegalArgumentException.class, () -> ItemValidator.validateMaterial("GOLD_LEGGINGS"));
        assertThrows(IllegalArgumentException.class, () -> ItemValidator.validateMaterial("GOLD_BOOTS"));
    }

    @Test
    void allDeclaredItemMaterialsAreKnown() throws Exception {
        try (InputStream stream = getClass().getResourceAsStream("/items.yml")) {
            assertNotNull(stream, "items.yml resource must exist");
            String source = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            YamlConfiguration yaml = new YamlConfiguration();
            yaml.loadFromString(source);

            int checked = validateTemplateMaterials(yaml);
            checked += validateWeaponTypeMaterials(yaml);
            assertTrue(checked > 0, "No item material declarations were checked");
        }
    }

    private static int validateTemplateMaterials(YamlConfiguration yaml) {
        ConfigurationSection templates = yaml.getConfigurationSection("templates");
        assertNotNull(templates, "items.yml must declare templates");
        int checked = 0;
        for (String templateId : templates.getKeys(false)) {
            ConfigurationSection template = templates.getConfigurationSection(templateId);
            assertNotNull(template, "Template must be a configuration section: " + templateId);
            String material = template.getString("material");
            assertNotNull(material, "Template must declare material: " + templateId);
            ItemValidator.validateMaterial(material);
            checked++;
        }
        return checked;
    }

    private static int validateWeaponTypeMaterials(YamlConfiguration yaml) {
        ConfigurationSection weaponTypes = yaml.getConfigurationSection("settings.weapon-types");
        assertNotNull(weaponTypes, "items.yml must declare settings.weapon-types");
        int checked = 0;
        for (String weaponType : weaponTypes.getKeys(false)) {
            ConfigurationSection section = weaponTypes.getConfigurationSection(weaponType);
            assertNotNull(section, "Weapon type must be a configuration section: " + weaponType);
            var materials = section.getStringList("materials");
            assertTrue(!materials.isEmpty(), "Weapon type must declare materials: " + weaponType);
            for (String material : materials) {
                ItemValidator.validateMaterial(material);
                checked++;
            }
        }
        return checked;
    }
}
