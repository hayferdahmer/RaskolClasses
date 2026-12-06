// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.combat.lab.runtime;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.EquipmentSlot;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import dev.raskol.classes.combat.lab.WeaponCadence;

@DisplayName("Combat Lab: Paper 26.2 cadence resolver API contract")
class PaperWeaponCadenceResolverTest {

    @Test
    @DisplayName("Paper API exposes the attribute accessors used by the runtime resolver")
    void paperApiSurfaceIsPresent() throws Exception {
        assertNotNull(MaterialApi.materialType().getMethod("getDefaultAttributeModifiers", EquipmentSlot.class));
        assertNotNull(EntityType.class.getMethod("getDefaultAttributes"));
        assertNotNull(AttributeInstance.class.getMethod("getBaseValue"));
        assertNotNull(Attribute.class.getField("ATTACK_SPEED"));
        assertNotNull(AttributeModifier.Operation.class.getField("ADD_NUMBER"));
        assertNotNull(AttributeModifier.Operation.class.getField("ADD_SCALAR"));
        assertNotNull(AttributeModifier.Operation.class.getField("MULTIPLY_SCALAR_1"));
    }

    @Test
    @DisplayName("resolver audit result distinguishes exact and mismatched reference values")
    void auditResultComparesReferenceAndPaperValues() {
        assertTrue(new PaperWeaponCadenceResolver.AuditResult("IRON_SWORD", 1.6, 1.6).matches());
        assertTrue(new PaperWeaponCadenceResolver.AuditResult("IRON_AXE", 0.9, 0.9000000953674316).matches());
        assertFalse(new PaperWeaponCadenceResolver.AuditResult("IRON_SWORD", 1.6, 1.5).matches());
        assertTrue(WeaponCadence.referenceMaterials().contains("IRON_SWORD"));
    }

    private static final class MaterialApi {
        private static Class<?> materialType() {
            return org.bukkit.Material.class;
        }
    }
}
