// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.classsystem;

/** Pure decision policy for comparing a persisted class baseline with LuckPerms. */
public final class ClassTransitionPolicy {

    public enum Decision {
        SKIP,
        INITIALIZE,
        UNCHANGED,
        CLEANUP
    }

    private ClassTransitionPolicy() {}

    public static Decision decide(
            boolean baselineAvailable,
            PlayerClass previous,
            ClassGroupResolver.Resolution current) {
        if (!baselineAvailable || current == null || !current.authoritative()) {
            return Decision.SKIP;
        }
        if (previous == null) {
            return current.playerClass() == null ? Decision.UNCHANGED : Decision.INITIALIZE;
        }
        return previous == current.playerClass() ? Decision.UNCHANGED : Decision.CLEANUP;
    }
}
