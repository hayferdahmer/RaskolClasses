// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.ability.passive;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.lang.reflect.Method;

import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.junit.jupiter.api.Test;

import dev.raskol.classes.classsystem.PlayerClass;

final class RoguePassivesTest {

    @Test
    void sadismUsesPreCapContractAndPoisonDispatchRemainsAvailable() throws Exception {
        Method modifier = RoguePassives.class.getDeclaredMethod(
                "modifyOutgoingDamageBeforeCaps", Player.class, LivingEntity.class, double.class);
        Method sideEffects = RoguePassives.class.getDeclaredMethod(
                "onDamageOut", EntityDamageByEntityEvent.class, Player.class, LivingEntity.class, double.class);

        assertEquals(double.class, modifier.getReturnType());
        assertNotNull(sideEffects);
        assertEquals(PlayerClass.ROGUE, new RoguePassives(null).playerClass());
    }
}
