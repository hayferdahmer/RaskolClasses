// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.item.config;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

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
}
