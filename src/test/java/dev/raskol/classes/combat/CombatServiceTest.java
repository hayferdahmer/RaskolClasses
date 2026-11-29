// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.combat;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

import org.bukkit.entity.Entity;
import org.junit.jupiter.api.Test;

final class CombatServiceTest {

    @Test
    void preAppliedScopeGuardIsFalseWithoutAnEventOrActiveScope() throws Exception {
        assertFalse(CombatService.isOutgoingDamagePreapplied(null));

        Method scopeFactory = CombatService.class.getDeclaredMethod(
                "beginOutgoingDamagePreapplication", Entity.class, Entity.class);
        assertTrue(Modifier.isPrivate(scopeFactory.getModifiers()));
        assertTrue(AutoCloseable.class.isAssignableFrom(scopeFactory.getReturnType()));
    }
}
