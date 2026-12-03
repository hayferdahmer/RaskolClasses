// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.ability.passive;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.util.Vector;

import dev.raskol.classes.RaskolClasses;
import dev.raskol.classes.attribute.AttributeMath;
import dev.raskol.classes.combat.CombatService;

/** 1.11.4 (P1): общая база пассивок: конфиг-хелперы, proc-КД, утилиты. */
public abstract class BaseClassPassive implements ClassPassive {

    protected final RaskolClasses plugin;
    private final Map<UUID, Map<String, Long>> lastProc = new ConcurrentHashMap<>();
    private final Set<ProcKey> pendingProc = ConcurrentHashMap.newKeySet();

    protected BaseClassPassive(RaskolClasses plugin) {
        this.plugin = plugin;
    }

    protected double cfgD(String id, String key, double def) {
        return plugin.getRaskolConfig().passiveDouble(playerClass(), id, key, def);
    }

    protected int cfgI(String id, String key, int def) {
        return plugin.getRaskolConfig().passiveInt(playerClass(), id, key, def);
    }

    protected boolean enabled(String id) {
        return plugin.getRaskolConfig().passiveEnabled(playerClass(), id);
    }

    protected boolean procCdOk(UUID uuid, String id, int cdSeconds) {
        if (!procCdAvailable(uuid, id, cdSeconds)) {
            return false;
        }
        long now = System.currentTimeMillis();
        lastProc.computeIfAbsent(uuid, k -> new ConcurrentHashMap<>()).put(id, now);
        return true;
    }

    /**
     * Резервирует proc cooldown для Path B, но фиксирует его только после того,
     * как carrier event прошёл HIGH listener. При отмене до HIGH reservation откатывается.
     */
    protected boolean procCdOkAfterApplied(UUID uuid, String id, int cdSeconds, Runnable onProc) {
        if (onProc == null || !procCdAvailable(uuid, id, cdSeconds)) {
            return false;
        }
        ProcKey key = new ProcKey(uuid, id);
        if (!pendingProc.add(key)) {
            return false;
        }
        boolean deferred = CombatService.deferOutgoingProcEffect(
                () -> {
                    pendingProc.remove(key);
                    lastProc.computeIfAbsent(uuid, k -> new ConcurrentHashMap<>())
                            .put(id, System.currentTimeMillis());
                    runProcEffect(onProc);
                },
                () -> pendingProc.remove(key));
        if (!deferred) {
            pendingProc.remove(key);
            if (!procCdOk(uuid, id, cdSeconds)) {
                return false;
            }
            runProcEffect(onProc);
        }
        return true;
    }

    private void runProcEffect(Runnable onProc) {
        try {
            onProc.run();
        } catch (RuntimeException exception) {
            plugin.getLogger()
                    .warning("Не удалось выполнить эффект пассивки: " + exception.getMessage());
        }
    }

    private boolean procCdAvailable(UUID uuid, String id, int cdSeconds) {
        if (pendingProc.contains(new ProcKey(uuid, id))) {
            return false;
        }
        Map<String, Long> map = lastProc.get(uuid);
        Long previous = map == null ? null : map.get(id);
        return previous == null || System.currentTimeMillis() - previous >= cdSeconds * 1000L;
    }

    @Override
    public void clear(UUID uuid) {
        lastProc.remove(uuid);
        pendingProc.removeIf(key -> key.playerId().equals(uuid));
    }

    private record ProcKey(UUID playerId, String procId) {}

    protected boolean roll(double chance) {
        return Math.random() < chance;
    }

    protected double hpFraction(LivingEntity e) {
        AttributeInstance attr = e.getAttribute(Attribute.MAX_HEALTH);
        double max = attr != null ? attr.getValue() : 20.0;
        return max > 0 ? e.getHealth() / max : 1.0;
    }

    protected boolean isBehind(LivingEntity target, Player attacker) {
        Vector facing = target.getLocation().getDirection();
        Vector toAtt =
                attacker.getLocation().toVector().subtract(target.getLocation().toVector());
        double angle = AttributeMath.angleToAttacker(facing.getX(), facing.getZ(), toAtt.getX(), toAtt.getZ());
        return AttributeMath.isBack(angle, plugin.getConfig().getDouble("avoidance.back-angle", 135.0));
    }

    public static Player resolvePlayer(Entity damager) {
        if (damager instanceof Player p) {
            return p;
        }
        if (damager instanceof Projectile proj && proj.getShooter() instanceof Player p) {
            return p;
        }
        return null;
    }
}
