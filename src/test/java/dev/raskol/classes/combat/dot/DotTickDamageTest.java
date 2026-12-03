// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.combat.dot;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Proxy;
import java.util.concurrent.atomic.AtomicInteger;

import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import dev.raskol.classes.combat.school.School;

class DotTickDamageTest {

    @Test
    void overflowedCarrierDamageFailsClosedWithoutCallingAttributedDamage() {
        LivingEntity target = proxy(LivingEntity.class);
        Player owner = proxy(Player.class);
        AtomicInteger calls = new AtomicInteger();

        boolean dispatched = DotTickDamage.dispatch(
                target,
                owner,
                Double.MAX_VALUE,
                2.0,
                1.0,
                1.0,
                School.TRUE,
                (ignoredTarget, ignoredOwner, ignoredDamage, ignoredSchool) -> {
                    calls.incrementAndGet();
                    return 0.0;
                });

        assertFalse(dispatched);
        assertEquals(0, calls.get(), "переполнение carrier damage не должно попадать в CombatService");
    }

    private static <T> T proxy(Class<T> type) {
        return type.cast(Proxy.newProxyInstance(
                type.getClassLoader(),
                new Class<?>[] {type},
                (instance, method, args) -> {
                    Class<?> resultType = method.getReturnType();
                    if (resultType == boolean.class) return false;
                    if (resultType == int.class) return 0;
                    if (resultType == long.class) return 0L;
                    if (resultType == double.class) return 0.0d;
                    return null;
                }));
    }
}
