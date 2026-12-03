// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.qa;

import dev.raskol.classes.combat.CombatService;
import dev.raskol.classes.combat.VanillaDamageListener;
import dev.raskol.classes.effect.ActiveEffectManager;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.plugin.RegisteredListener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;

/**
 * Изолированная Paper 26.2 characterization-проверка Stage 4.
 *
 * <p>Проверяет фактический порядок listener registrations, порядок вызова
 * generic/specific handlers на одном listener instance и вложенность reflect marker.
 * Не изменяет production listeners и боевые формулы.</p>
 */
final class Stage4RuntimeCharacterization {

    private Stage4RuntimeCharacterization() {}

    static void run(JavaPlugin qaPlugin) {
        try {
            characterizeListenerOrder(qaPlugin);
            characterizeDamageCapOrder(qaPlugin);
            characterizePreappliedDamageScope(qaPlugin);
            characterizeReflectNesting(qaPlugin);
        } catch (RuntimeException exception) {
            qaPlugin.getLogger().severe(
                    "[RASKOL-COMBAT-QA] LISTENER_ORDER_FAIL: " + exception);
        }
    }

    private static void characterizeListenerOrder(JavaPlugin qaPlugin) {
        Plugin raskol = Bukkit.getPluginManager().getPlugin("RaskolClasses");
        if (raskol == null || !raskol.isEnabled()) {
            throw new IllegalStateException("RaskolClasses is not enabled");
        }

        HandlerList genericHandlers = EntityDamageEvent.getHandlerList();
        HandlerList byEntityHandlers = EntityDamageByEntityEvent.getHandlerList();
        if (genericHandlers != byEntityHandlers) {
            throw new IllegalStateException(
                    "EntityDamageByEntityEvent does not share the EntityDamageEvent handler list");
        }

        List<String> highSequence = Arrays.stream(byEntityHandlers.getRegisteredListeners())
                .filter(registered -> registered.getPlugin() == raskol)
                .filter(registered -> registered.getPriority() == EventPriority.HIGH)
                .map(RegisteredListener::getListener)
                .map(listener -> listener.getClass().getSimpleName())
                .filter(name -> name.equals("Spec2RoleListener")
                        || name.equals("PetService")
                        || name.equals("ActiveEffectManager")
                        || name.equals("PassiveListener"))
                .toList();

        List<String> expected = List.of(
                "Spec2RoleListener",
                "PetService",
                "ActiveEffectManager",
                "ActiveEffectManager",
                "PassiveListener");
        if (!highSequence.equals(expected)) {
            throw new IllegalStateException(
                    "Unexpected RaskolClasses HIGH listener order: " + highSequence);
        }

        List<String> activeEffectReflectionOrder = Arrays.stream(ActiveEffectManager.class.getDeclaredMethods())
                .filter(method -> method.isAnnotationPresent(EventHandler.class))
                .filter(method -> method.getAnnotation(EventHandler.class).priority() == EventPriority.HIGH)
                .filter(method -> method.getParameterCount() == 1)
                .filter(method -> method.getParameterTypes()[0].isAssignableFrom(EntityDamageByEntityEvent.class))
                .map(Method::getName)
                .toList();
        if (activeEffectReflectionOrder.size() != 2
                || !activeEffectReflectionOrder.contains("onIncomingLate")
                || !activeEffectReflectionOrder.contains("onOutgoingLate")) {
            throw new IllegalStateException(
                    "ActiveEffectManager HIGH generic/specific handler set changed: " + activeEffectReflectionOrder);
        }

        List<String> observedProbeOrder = runGenericSpecificProbe(qaPlugin);
        List<String> declaredProbeOrder = Arrays.stream(GenericSpecificProbe.class.getDeclaredMethods())
                .filter(method -> method.isAnnotationPresent(EventHandler.class))
                .filter(method -> method.getAnnotation(EventHandler.class).priority() == EventPriority.HIGH)
                .map(Method::getName)
                .map(name -> name.equals("onGeneric") ? "generic" : "specific")
                .toList();
        boolean probeMatchesReflectionOrder = observedProbeOrder.equals(declaredProbeOrder);

        qaPlugin.getLogger().info(
                "[RASKOL-COMBAT-QA] LISTENER_ORDER_PASS"
                        + " highSequence=" + String.join(",", highSequence)
                        + " activeEffectReflectionOrder=" + String.join(",", activeEffectReflectionOrder)
                        + " genericSpecificPaperOrder=" + String.join(",", observedProbeOrder)
                        + " genericSpecificReflectionOrder=" + String.join(",", declaredProbeOrder)
                        + " probeMatchesReflectionOrder=" + probeMatchesReflectionOrder);
    }

    private static void characterizeDamageCapOrder(JavaPlugin qaPlugin) {
        try {
            Method method = VanillaDamageListener.class.getDeclaredMethod(
                    "onDamageAfterModifiers", EntityDamageEvent.class);
            EventHandler handler = method.getAnnotation(EventHandler.class);
            if (handler == null || handler.priority() != EventPriority.HIGHEST) {
                throw new IllegalStateException("Path A damage caps must run at HIGHEST after HIGH modifiers");
            }

            Plugin raskol = Bukkit.getPluginManager().getPlugin("RaskolClasses");
            boolean registered = Arrays.stream(EntityDamageEvent.getHandlerList().getRegisteredListeners())
                    .anyMatch(listener -> listener.getPlugin() == raskol
                            && listener.getPriority() == EventPriority.HIGHEST
                            && listener.getListener() instanceof VanillaDamageListener);
            if (!registered) {
                throw new IllegalStateException("VanillaDamageListener HIGHEST cap handler is not registered");
            }
            qaPlugin.getLogger().info("[RASKOL-COMBAT-QA] DAMAGE_CAP_ORDER_PASS pathA=HIGHEST_AFTER_HIGH");
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Unable to inspect Path A cap handler", exception);
        }
    }

    private static void characterizePreappliedDamageScope(JavaPlugin qaPlugin) {
        World world = Bukkit.getWorlds().stream().findFirst()
                .orElseThrow(() -> new IllegalStateException("No loaded world for pre-applied scope probe"));
        Location origin = world.getSpawnLocation().clone().add(0.0, 2.0, 0.0);
        Entity source = null;
        Entity victim = null;
        PreappliedDamageScopeProbe probe = null;
        try {
            source = spawnPassiveMob(world, origin);
            victim = spawnPassiveMob(world, origin.clone().add(2.0, 0.0, 0.0));
            if (!(victim instanceof LivingEntity livingVictim)) {
                throw new IllegalStateException("Pre-applied scope victim is not living");
            }

            probe = new PreappliedDamageScopeProbe(livingVictim.getUniqueId());
            Bukkit.getPluginManager().registerEvents(probe, qaPlugin);

            Method begin = CombatService.class.getDeclaredMethod(
                    "beginOutgoingDamagePreapplication", Entity.class, Entity.class);
            begin.setAccessible(true);
            Method reset = CombatService.class.getDeclaredMethod(
                    "resetOutgoingDamageEventClaim", Entity.class, Entity.class);
            reset.setAccessible(true);
            Object scope = begin.invoke(null, livingVictim, source);
            try {
                livingVictim.setNoDamageTicks(0);
                livingVictim.damage(0.5, source);

                org.bukkit.damage.DamageType magic = RegistryAccess.registryAccess()
                        .getRegistry(RegistryKey.DAMAGE_TYPE)
                        .get(NamespacedKey.minecraft("magic"));
                if (magic == null) {
                    throw new IllegalStateException("Paper magic damage type is unavailable");
                }
                reset.invoke(null, livingVictim, source);
                livingVictim.setNoDamageTicks(0);
                org.bukkit.damage.DamageSource.Builder builder = org.bukkit.damage.DamageSource.builder(magic)
                        .withDirectEntity(source)
                        .withCausingEntity(source);
                livingVictim.damage(0.5, builder.build());
            } finally {
                ((AutoCloseable) scope).close();
            }

            livingVictim.setNoDamageTicks(0);
            livingVictim.damage(0.5, source);
            if (!probe.preapplied.equals(List.of(true, false, true, false))) {
                throw new IllegalStateException(
                        "Expected physical/nested/magic/out-of-scope states [true, false, true, false], got " + probe.preapplied);
            }
            if (!probe.procClaims.equals(List.of(true, true, false, true))) {
                throw new IllegalStateException(
                        "Expected one outgoing proc claim per logical hit [true, true, false, true], got "
                                + probe.procClaims);
            }
            qaPlugin.getLogger().info(
                    "[RASKOL-COMBAT-QA] PREAPPLIED_DAMAGE_SCOPE_PASS states=" + probe.preapplied
                            + " procClaims=" + probe.procClaims);
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to characterize Path B pre-applied damage scope", exception);
        } finally {
            if (probe != null) {
                HandlerList.unregisterAll(probe);
            }
            remove(source);
            remove(victim);
        }
    }

    private static List<String> runGenericSpecificProbe(JavaPlugin qaPlugin) {
        World world = Bukkit.getWorlds().stream().findFirst()
                .orElseThrow(() -> new IllegalStateException("No loaded world for listener-order probe"));
        Location origin = world.getSpawnLocation().clone().add(0.0, 2.0, 0.0);
        Entity source = null;
        Entity victim = null;
        GenericSpecificProbe probe = null;
        try {
            source = spawnPassiveMob(world, origin);
            victim = spawnPassiveMob(world, origin.clone().add(2.0, 0.0, 0.0));
            if (!(victim instanceof LivingEntity livingVictim)) {
                throw new IllegalStateException("Listener-order victim is not living");
            }

            probe = new GenericSpecificProbe(livingVictim.getUniqueId());
            Bukkit.getPluginManager().registerEvents(probe, qaPlugin);
            livingVictim.setNoDamageTicks(0);
            livingVictim.damage(0.5, source);

            List<String> observed = List.copyOf(probe.calls);
            if (observed.size() != 2
                    || !observed.contains("generic")
                    || !observed.contains("specific")) {
                throw new IllegalStateException(
                        "Expected one generic and one specific handler call, got " + observed);
            }
            return observed;
        } finally {
            if (probe != null) {
                HandlerList.unregisterAll(probe);
            }
            remove(source);
            remove(victim);
        }
    }

    private static Entity spawnPassiveMob(World world, Location location) {
        Entity entity = world.spawnEntity(location, EntityType.ZOMBIE);
        if (entity instanceof Mob mob) {
            mob.setAI(false);
            mob.setAware(false);
        }
        if (entity instanceof LivingEntity living) {
            living.setRemoveWhenFarAway(false);
            living.setNoDamageTicks(0);
        }
        return entity;
    }

    private static void remove(Entity entity) {
        if (entity != null && entity.isValid()) {
            entity.remove();
        }
    }

    private static void characterizeReflectNesting(JavaPlugin qaPlugin) {
        boolean outerVisible;
        boolean visibleAfterInnerEnd;
        boolean clearedAfterOuterEnd;
        CombatService.beginReflect();
        try {
            outerVisible = CombatService.reflectSuppressed();
            CombatService.beginReflect();
            CombatService.endReflect();
            visibleAfterInnerEnd = CombatService.reflectSuppressed();
        } finally {
            if (CombatService.reflectSuppressed()) {
                CombatService.endReflect();
            }
        }
        clearedAfterOuterEnd = !CombatService.reflectSuppressed();

        if (!outerVisible || !clearedAfterOuterEnd) {
            qaPlugin.getLogger().severe(
                    "[RASKOL-COMBAT-QA] REFLECT_NESTING_FAIL"
                            + " outerVisible=" + outerVisible
                            + " clearedAfterOuterEnd=" + clearedAfterOuterEnd);
            return;
        }

        String state = visibleAfterInnerEnd ? "DEPTH_SAFE" : "NESTED_CLEAR_BUG";
        qaPlugin.getLogger().warning(
                "[RASKOL-COMBAT-QA] REFLECT_NESTING_CHARACTERIZED state=" + state);
    }

    private static final class PreappliedDamageScopeProbe implements Listener {
        private final UUID targetId;
        private final List<Boolean> preapplied = new ArrayList<>();
        private final List<Boolean> procClaims = new ArrayList<>();
        private boolean nestedTriggered;

        private PreappliedDamageScopeProbe(UUID targetId) {
            this.targetId = targetId;
        }

        @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = false)
        public void onDamage(EntityDamageByEntityEvent event) {
            if (!event.getEntity().getUniqueId().equals(targetId)) {
                return;
            }
            boolean alreadyApplied = CombatService.isOutgoingDamagePreapplied(event);
            preapplied.add(alreadyApplied);
            procClaims.add(CombatService.claimOutgoingDamageProc(event));
            if (alreadyApplied && !nestedTriggered && event.getEntity() instanceof LivingEntity victim) {
                nestedTriggered = true;
                victim.setNoDamageTicks(0);
                victim.damage(0.25, event.getDamager());
            }
        }
    }

    private static final class GenericSpecificProbe implements Listener {
        private final UUID targetId;
        private final List<String> calls = new ArrayList<>();

        private GenericSpecificProbe(UUID targetId) {
            this.targetId = targetId;
        }

        @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = false)
        public void onGeneric(EntityDamageEvent event) {
            if (event.getEntity().getUniqueId().equals(targetId)) {
                calls.add("generic");
            }
        }

        @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = false)
        public void onSpecific(EntityDamageByEntityEvent event) {
            if (event.getEntity().getUniqueId().equals(targetId)) {
                calls.add("specific");
            }
        }
    }
}
