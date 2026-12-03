// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.combat.dot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import org.bukkit.Material;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import dev.raskol.classes.combat.school.School;

class DotServiceTest {

    @Test
    void tickDispatchPreservesTargetOwnerScaledDamageAndOriginalSchool() {
        LivingEntity target = proxy(LivingEntity.class);
        Player owner = proxy(Player.class);
        AtomicInteger calls = new AtomicInteger();
        AtomicReference<LivingEntity> actualTarget = new AtomicReference<>();
        AtomicReference<Player> actualOwner = new AtomicReference<>();
        AtomicReference<Double> actualDamage = new AtomicReference<>();
        AtomicReference<School> actualSchool = new AtomicReference<>();

        boolean dispatched = DotTickDamage.dispatch(
                target,
                owner,
                5.0,
                0.4,
                1.0,
                2.0,
                School.FIRE,
                (receivedTarget, receivedOwner, carrierDamage, school) -> {
                    calls.incrementAndGet();
                    actualTarget.set(receivedTarget);
                    actualOwner.set(receivedOwner);
                    actualDamage.set(carrierDamage);
                    actualSchool.set(school);
                    return 1.75;
                });

        assertTrue(dispatched);
        assertEquals(1, calls.get(), "один рассчитанный тик должен передаваться ровно один раз");
        assertSame(target, actualTarget.get());
        assertSame(owner, actualOwner.get());
        assertEquals(4.0, actualDamage.get(), 1.0e-12,
                "carrier damage = formula damage × cap factor × tick seconds × entity scale");
        assertEquals(School.FIRE, actualSchool.get(),
                "школа исходного DoT должна дойти до CombatService без подмены");
    }

    @Test
    void invalidOrZeroTickNeverEntersAttributedDamagePath() {
        LivingEntity target = proxy(LivingEntity.class);
        Player owner = proxy(Player.class);
        AtomicInteger calls = new AtomicInteger();
        DotTickDamage.AttributedDamage applier =
                (ignoredTarget, ignoredOwner, ignoredDamage, ignoredSchool) -> {
                    calls.incrementAndGet();
                    return 1.0;
                };

        assertFalse(DotTickDamage.dispatch(target, owner, 0.0, 1.0, 1.0, 1.0, School.FIRE, applier));
        assertFalse(DotTickDamage.dispatch(target, owner, Double.NaN, 1.0, 1.0, 1.0, School.FIRE, applier));
        assertFalse(DotTickDamage.dispatch(target, owner, 5.0, 1.0, 1.0, 0.0, School.FIRE, applier));
        assertFalse(DotTickDamage.dispatch(target, owner, 5.0, 1.0, 1.0, Double.POSITIVE_INFINITY, School.FIRE, applier));
        assertFalse(DotTickDamage.dispatch(target, owner, 5.0, 1.0, 1.0, 1.0, null, applier));
        assertEquals(0, calls.get(), "невалидный тик не должен вызывать CombatService");
    }

    @Test
    void dotInstanceRefreshAddsStacksOnlyToConfiguredCapAndRefreshesExpiry() {
        DotDef def = DotDef.of("burning", School.FIRE, 4.0, 5_000L, 2, "burning");
        DotInstance instance = new DotInstance(def, UUID.randomUUID(), 1_000L);

        assertEquals(1, instance.stacks());
        assertEquals(6_000L, instance.expiresAt());
        assertFalse(instance.expired(5_999L));

        instance.refresh(2_000L);
        assertEquals(2, instance.stacks());
        assertEquals(7_000L, instance.expiresAt());

        instance.refresh(3_000L);
        assertEquals(2, instance.stacks(), "повторное наложение не превышает maxStacks");
        assertEquals(8_000L, instance.expiresAt(), "даже при cap стеков срок обновляется");
        assertTrue(instance.expired(8_000L));
        assertEquals(0L, DotService.remainingSeconds(instance, 8_000L));
    }

    @Test
    void environmentalTickRulesExtinguishOnlyMatchingSchools() {
        assertTrue(DotService.shouldExtinguish(School.FIRE, Material.WATER));
        assertTrue(DotService.shouldExtinguish(School.FIRE, Material.POWDER_SNOW));
        assertTrue(DotService.shouldExtinguish(School.FROST, Material.LAVA));
        assertFalse(DotService.shouldExtinguish(School.NATURE, Material.WATER));
        assertFalse(DotService.shouldExtinguish(School.FIRE, Material.STONE));
        assertFalse(DotService.shouldExtinguish(null, Material.WATER));
    }

    private static <T> T proxy(Class<T> type) {
        return type.cast(Proxy.newProxyInstance(
                type.getClassLoader(),
                new Class<?>[] {type},
                (instance, method, args) -> {
                    if (method.getName().equals("toString")) {
                        return type.getSimpleName() + " test proxy";
                    }
                    Class<?> resultType = method.getReturnType();
                    if (resultType == boolean.class) return false;
                    if (resultType == byte.class) return (byte) 0;
                    if (resultType == short.class) return (short) 0;
                    if (resultType == int.class) return 0;
                    if (resultType == long.class) return 0L;
                    if (resultType == float.class) return 0.0f;
                    if (resultType == double.class) return 0.0d;
                    if (resultType == char.class) return '\0';
                    return null;
                }));
    }
}
