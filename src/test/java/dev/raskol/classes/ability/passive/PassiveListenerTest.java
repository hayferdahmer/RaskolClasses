// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.ability.passive;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;

import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

class PassiveListenerTest {

    @Test
    void appliedDamageDispatchRequiresPlayerAndPositiveFiniteFormulaDamage() {
        Player player = (Player) Proxy.newProxyInstance(
                Player.class.getClassLoader(),
                new Class<?>[] {Player.class},
                (proxy, method, args) -> null);

        assertTrue(PassiveListener.isValidAppliedDamage(player, 1.0));
        assertFalse(PassiveListener.isValidAppliedDamage(null, 1.0));
        assertFalse(PassiveListener.isValidAppliedDamage(player, 0.0));
        assertFalse(PassiveListener.isValidAppliedDamage(player, Double.NaN));
        assertFalse(PassiveListener.isValidAppliedDamage(player, Double.POSITIVE_INFINITY));
    }
}
