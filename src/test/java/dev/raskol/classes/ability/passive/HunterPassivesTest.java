// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.ability.passive;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.lang.reflect.Method;

import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import dev.raskol.classes.classsystem.PlayerClass;

final class HunterPassivesTest {

    @Test
    void predatorUsesDedicatedPreCapModifierContract() throws Exception {
        Method method = HunterPassives.class.getDeclaredMethod(
                "modifyOutgoingDamageBeforeCaps", Player.class, LivingEntity.class, double.class);

        assertEquals(double.class, method.getReturnType());
        assertEquals(PlayerClass.HUNTER, new HunterPassives(null).playerClass());
        assertNotNull(method);
    }
}
