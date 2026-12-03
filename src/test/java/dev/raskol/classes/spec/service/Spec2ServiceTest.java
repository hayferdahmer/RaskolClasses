// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.spec.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

import dev.raskol.classes.classsystem.PlayerClass;

final class Spec2ServiceTest {

    private static final Path SERVICE_SOURCE =
            Path.of("src/main/java/dev/raskol/classes/spec/service/Spec2Service.java");

    @Test
    void secondaryPurchaseRequiresTheMainUltimateButTheMainTreeRemainsAvailable() {
        assertTrue(Spec2Service.mutationAllowed(PlayerClass.MAGE, "frost", "frost", false));
        assertFalse(Spec2Service.mutationAllowed(PlayerClass.MAGE, "frost", "arcane", false));
        assertTrue(Spec2Service.mutationAllowed(PlayerClass.MAGE, "frost", "arcane", true));
        assertFalse(Spec2Service.mutationAllowed(PlayerClass.WARRIOR, "frost", "frost", true));
        assertFalse(Spec2Service.mutationAllowed(null, "frost", "frost", true));
        assertFalse(Spec2Service.mutationAllowed(PlayerClass.MAGE, null, "frost", true));
        assertFalse(Spec2Service.mutationAllowed(PlayerClass.MAGE, "frost", null, true));
    }

    @Test
    void fullResetUsesGlobalSpentPointsAndClearsOnlyAfterPayment() throws IOException {
        String source = Files.readString(SERVICE_SOURCE);
        String body = methodBody(source, "public ResetAllResult resetAllTrees(");
        int spent = body.indexOf("int spent = spentGlobal(uuid)");
        int withdraw = body.indexOf("economy.withdraw(uuid, cost)");
        int clear = body.indexOf("storage.clearRanks(uuid, trees)");

        assertTrue(spent >= 0, "full reset must count points across every class tree");
        assertTrue(withdraw > spent, "full reset must settle its existing cost before clearing ranks");
        assertTrue(clear > withdraw, "full reset must clear all trees only after successful payment");
    }

    @Test
    void purchasesAndBuildsEnforceTheUltimateGateWhileResetsRemainAvailableAcrossTrees() throws IOException {
        String source = Files.readString(SERVICE_SOURCE);

        assertGuardBeforeMutation(
                source,
                "public PurchaseResult purchase(",
                "return PurchaseResult.WRONG_SPECIALIZATION;",
                "ranks.merge(");
        assertTreeOwnershipBeforeMutation(
                source, "public ResetResult resetTree(", "return ResetResult.TREE_NOT_FOUND;", "storage.setRanks(");
        assertTreeOwnershipBeforeMutation(
                source, "public NodeResetResult resetNode(", "return NodeResetResult.TREE_NOT_FOUND;", "ranks.remove(");
        assertGuardBeforeMutation(
                source,
                "public BuildApplyOutcome applyBuild(",
                "return new BuildApplyOutcome(BuildApplyResult.WRONG_SPECIALIZATION",
                "storage.setRanks(");
    }

    private static void assertGuardBeforeMutation(String source, String signature, String rejection, String mutation) {
        String body = methodBody(source, signature);
        int guard = body.indexOf("if (!mutationAllowed(");
        int rejectionResult = body.indexOf(rejection);
        int stateMutation = body.indexOf(mutation);

        assertTrue(guard >= 0, signature + " must call mutationAllowed");
        assertTrue(rejectionResult > guard, signature + " must return WRONG_SPECIALIZATION from the guard");
        assertTrue(stateMutation > rejectionResult, signature + " must guard before storage mutation");
    }

    private static void assertTreeOwnershipBeforeMutation(
            String source, String signature, String rejection, String mutation) {
        String body = methodBody(source, signature);
        int guard = body.indexOf("if (!classTreeIds(uuid).contains(treeId))");
        int rejectionResult = body.indexOf(rejection);
        int stateMutation = body.indexOf(mutation);

        assertTrue(guard >= 0, signature + " must verify the tree belongs to the current class");
        assertTrue(rejectionResult > guard, signature + " must reject an unknown class tree");
        assertTrue(stateMutation > rejectionResult, signature + " must validate before storage mutation");
    }

    private static String methodBody(String source, String signature) {
        int signatureStart = source.indexOf(signature);
        assertTrue(signatureStart >= 0, "Missing service entry point: " + signature);
        int open = source.indexOf('{', signatureStart);
        assertTrue(open >= 0, "Missing method body: " + signature);

        int depth = 0;
        boolean lineComment = false;
        boolean blockComment = false;
        boolean string = false;
        boolean character = false;
        boolean escaped = false;
        for (int i = open; i < source.length(); i++) {
            char current = source.charAt(i);
            char next = i + 1 < source.length() ? source.charAt(i + 1) : '\0';

            if (lineComment) {
                if (current == '\n') {
                    lineComment = false;
                }
                continue;
            }
            if (blockComment) {
                if (current == '*' && next == '/') {
                    blockComment = false;
                    i++;
                }
                continue;
            }
            if (string || character) {
                if (escaped) {
                    escaped = false;
                } else if (current == '\\') {
                    escaped = true;
                } else if ((string && current == '"') || (character && current == '\'')) {
                    string = false;
                    character = false;
                }
                continue;
            }
            if (current == '/' && next == '/') {
                lineComment = true;
                i++;
                continue;
            }
            if (current == '/' && next == '*') {
                blockComment = true;
                i++;
                continue;
            }
            if (current == '"') {
                string = true;
                continue;
            }
            if (current == '\'') {
                character = true;
                continue;
            }
            if (current == '{') {
                depth++;
            } else if (current == '}') {
                depth--;
                if (depth == 0) {
                    return source.substring(open + 1, i);
                }
            }
        }
        throw new AssertionError("Unclosed method body: " + signature);
    }
}
