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
    void allMutationEntryPointsShareCurrentClassAndMainSpecPolicy() {
        assertTrue(Spec2Service.mutationAllowed(PlayerClass.MAGE, "frost", "frost"));
        assertFalse(Spec2Service.mutationAllowed(PlayerClass.MAGE, "frost", "arcane"));
        assertFalse(Spec2Service.mutationAllowed(PlayerClass.WARRIOR, "frost", "frost"));
        assertFalse(Spec2Service.mutationAllowed(null, "frost", "frost"));
        assertFalse(Spec2Service.mutationAllowed(PlayerClass.MAGE, null, "frost"));
        assertFalse(Spec2Service.mutationAllowed(PlayerClass.MAGE, "frost", null));
    }

    @Test
    void everyMutationEntryPointRejectsWrongSpecializationBeforeSideEffects() throws IOException {
        String source = Files.readString(SERVICE_SOURCE);

        assertGuardBeforeMutation(
                source,
                "public PurchaseResult purchase(",
                "return PurchaseResult.WRONG_SPECIALIZATION;",
                "ranks.merge(");
        assertGuardBeforeMutation(
                source,
                "public ResetResult resetTree(",
                "return ResetResult.WRONG_SPECIALIZATION;",
                "storage.setRanks(");
        assertGuardBeforeMutation(
                source,
                "public NodeResetResult resetNode(",
                "return NodeResetResult.WRONG_SPECIALIZATION;",
                "ranks.remove(");
        assertGuardBeforeMutation(
                source,
                "public BuildApplyOutcome applyBuild(",
                "return new BuildApplyOutcome(BuildApplyResult.WRONG_SPECIALIZATION",
                "storage.setRanks(");
    }

    private static void assertGuardBeforeMutation(
            String source, String signature, String rejection, String mutation) {
        String body = methodBody(source, signature);
        int guard = body.indexOf("if (!mutationAllowed(");
        int rejectionResult = body.indexOf(rejection);
        int stateMutation = body.indexOf(mutation);

        assertTrue(guard >= 0, signature + " must call mutationAllowed");
        assertTrue(rejectionResult > guard, signature + " must return WRONG_SPECIALIZATION from the guard");
        assertTrue(stateMutation > rejectionResult, signature + " must guard before storage mutation");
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
