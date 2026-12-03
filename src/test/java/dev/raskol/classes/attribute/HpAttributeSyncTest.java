// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.attribute;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;

import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

class HpAttributeSyncTest {

    @Test
    void delegatesOnlyWhenPlayerAndCanonicalOwnerAreReady() {
        Player onlinePlayer = (Player) Proxy.newProxyInstance(
                Player.class.getClassLoader(),
                new Class<?>[] {Player.class},
                (proxy, method, args) -> method.getName().equals("isOnline"));

        assertTrue(HpAttributeSync.shouldDelegate(onlinePlayer, true));
        assertFalse(HpAttributeSync.shouldDelegate(onlinePlayer, false));
        assertFalse(HpAttributeSync.shouldDelegate(null, true));
    }
}
