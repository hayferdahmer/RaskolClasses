// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.spec.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import dev.raskol.classes.classsystem.PlayerClass;
import dev.raskol.classes.spec.model.Spec2Node;
import dev.raskol.classes.spec.model.Spec2Tree;

final class Spec2ServiceTest {

    @Test
    void secondaryPurchaseRemainsBlockedUntilTheMainUltimateIsFullyPurchased() {
        Spec2Tree mainTree = new Spec2Tree(
                "fire",
                List.of(new Spec2Node(
                        "inferno", "fire", 6, 1, 2, Map.of(), "ultimate", "Inferno", "", null)));

        assertFalse(mainTree.hasPurchasedUltimate(Map.of()));
        assertFalse(mainTree.hasPurchasedUltimate(Map.of("inferno", 1)));
        assertFalse(mainTree.hasPurchasedUltimate(Map.of("inferno", 2), Set.of("inferno")));
        assertTrue(mainTree.hasPurchasedUltimate(Map.of("inferno", 2)));

        assertTrue(Spec2Service.mutationAllowed(PlayerClass.MAGE, "fire", "fire", false));
        assertFalse(Spec2Service.mutationAllowed(
                PlayerClass.MAGE, "fire", "arcane", mainTree.hasPurchasedUltimate(Map.of("inferno", 1))));
        assertFalse(Spec2Service.mutationAllowed(
                PlayerClass.MAGE, "fire", "frost", mainTree.hasPurchasedUltimate(Map.of("inferno", 1))));
        assertTrue(Spec2Service.mutationAllowed(
                PlayerClass.MAGE, "fire", "arcane", mainTree.hasPurchasedUltimate(Map.of("inferno", 2))));
        assertTrue(Spec2Service.mutationAllowed(
                PlayerClass.MAGE, "fire", "frost", mainTree.hasPurchasedUltimate(Map.of("inferno", 2))));
    }

    @Test
    void purchasePolicyRejectsUnknownTreesAndMainSpecsFromAnotherClass() {
        assertFalse(Spec2Service.mutationAllowed(PlayerClass.MAGE, "fire", "unknown", true));
        assertFalse(Spec2Service.mutationAllowed(PlayerClass.WARRIOR, "fire", "fire", true));
        assertFalse(Spec2Service.mutationAllowed(null, "fire", "fire", true));
        assertFalse(Spec2Service.mutationAllowed(PlayerClass.MAGE, null, "fire", true));
        assertFalse(Spec2Service.mutationAllowed(PlayerClass.MAGE, "fire", null, true));
    }
}
