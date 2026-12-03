// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityDamageEvent;
import org.junit.jupiter.api.Test;

import dev.raskol.classes.combat.school.School;

final class VanillaDamageListenerTest {

    @Test
    void damageIndicatorSchoolUsesCastSchoolThenCauseMapping() {
        assertEquals(
                School.FROST, VanillaDamageListener.indicatorSchool(DamageType.MAGIC, School.FROST, School.ARCANE));
        assertEquals(School.PHYSICAL, VanillaDamageListener.indicatorSchool(DamageType.PHYSICAL, null, School.FIRE));
        assertEquals(School.TRUE, VanillaDamageListener.indicatorSchool(DamageType.TRUE, null, School.FIRE));
        assertEquals(School.FIRE, VanillaDamageListener.indicatorSchool(DamageType.MAGIC, null, School.FIRE));
        assertEquals(School.ARCANE, VanillaDamageListener.indicatorSchool(DamageType.MAGIC, null, null));
    }

    @Test
    void playerCapsRunAtHighestAfterHighModifiers() throws Exception {
        Method method =
                VanillaDamageListener.class.getDeclaredMethod("onDamageAfterModifiers", EntityDamageEvent.class);
        EventHandler handler = method.getAnnotation(EventHandler.class);

        assertNotNull(handler);
        assertEquals(EventPriority.HIGHEST, handler.priority());
        assertTrue(handler.ignoreCancelled());
    }
}
