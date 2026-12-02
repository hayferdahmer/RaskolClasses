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
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.bukkit.Material;
import org.junit.jupiter.api.Test;

class ItemValidatorTest {

    @Test
    void acceptsValidVanillaGoldenChestplateMaterial() {
        assertDoesNotThrow(() -> ItemValidator.validateMaterial("GOLDEN_CHESTPLATE"));
    }

    @Test
    void rejectsLegacyUnknownGoldChestplateAlias() {
        assertThrows(IllegalArgumentException.class, () -> ItemValidator.validateMaterial("GOLD_CHESTPLATE"));
    }

    @Test
    void allDeclaredItemMaterialsResolveInBukkitCatalog() throws IOException {
        try (InputStream stream = getClass().getResourceAsStream("/items.yml")) {
            assertNotNull(stream);
            String yaml = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            Matcher matcher =
                    Pattern.compile("(?m)^\\s*material:\\s*([A-Z0-9_]+)\\s*$").matcher(yaml);
            // Registry-backed Material.isItem() is verified by the real Paper Watchtower runtime.
            int checked = 0;
            while (matcher.find()) {
                Material material = Material.matchMaterial(matcher.group(1));
                assertNotNull(material, "Unknown material: " + matcher.group(1));
                checked++;
            }
            assertTrue(checked > 0, "No material declarations were checked");
        }
    }
}
