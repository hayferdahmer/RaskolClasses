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

final class WarriorPassivesTest {

    @Test
    void executeUsesDedicatedPreCapModifierContract() throws Exception {
        Method method = WarriorPassives.class.getDeclaredMethod(
                "modifyOutgoingDamageBeforeCaps", Player.class, LivingEntity.class, double.class);

        assertEquals(double.class, method.getReturnType());
        assertEquals(PlayerClass.WARRIOR, new WarriorPassives(null).playerClass());
        assertNotNull(method);
    }
}
