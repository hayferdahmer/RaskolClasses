// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.combat;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.Display;
import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.TextDisplay;
import org.bukkit.scheduler.BukkitTask;

import dev.raskol.classes.RaskolClasses;
import dev.raskol.classes.combat.school.School;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;

/**
 * Отображает подтверждённый итоговый урон над целью.
 *
 * <p>Path B публикует результат после измерения фактически применённого урона;
 * Path A — из MONITOR после завершения обработки Paper damage event.
 * Подавленные carrier events не публикуются повторно. DoT использует отдельный
 * атрибутированный путь CombatService.applyDotDamage.</p>
 *
 * <p>Жизненный цикл ограничен общим и per-target лимитами. Очистка выполняется
 * одной общей периодической задачей, а не отдельной scheduler-задачей на каждый hit.</p>
 */
public final class DamageIndicatorService {
    private static final int DEFAULT_DURATION_TICKS = 24;
    private static final double DEFAULT_HEIGHT = 1.8;
    private static final int DEFAULT_MAX_ACTIVE = 256;
    private static final int DEFAULT_MAX_PER_TARGET = 6;
    private static final long CLEANUP_PERIOD_TICKS = 5L;

    private final RaskolClasses plugin;
    private final Map<TextDisplay, ActiveDisplay> activeDisplays = new LinkedHashMap<>();
    private final DamageIndicatorBudget budget = new DamageIndicatorBudget();
    private long nextDisplayId;
    private BukkitTask cleanupTask;

    public DamageIndicatorService(RaskolClasses plugin) {
        this.plugin = plugin;
    }

    public void show(LivingEntity target, double damage, School school, boolean critical) {
        show(target, null, damage, school, critical);
    }

    public void show(
            LivingEntity target, org.bukkit.entity.Entity source, double damage, School school, boolean critical) {
        if (target == null
                || !isEligible(damage, false, false)
                || !plugin.getConfig().getBoolean("damage-indicators.enabled", true)) {
            return;
        }
        if (!Bukkit.isPrimaryThread()) {
            Bukkit.getScheduler().runTask(plugin, () -> show(target, source, damage, school, critical));
            return;
        }
        if (!target.isValid()) {
            return;
        }

        int duration = Math.max(5, Math.min(60,
                plugin.getConfig().getInt("damage-indicators.duration-ticks", DEFAULT_DURATION_TICKS)));
        int maxActive = Math.max(16, Math.min(1024,
                plugin.getConfig().getInt("damage-indicators.max-active-displays", DEFAULT_MAX_ACTIVE)));
        int maxPerTarget = Math.max(1, Math.min(16,
                plugin.getConfig().getInt("damage-indicators.max-per-target", DEFAULT_MAX_PER_TARGET)));
        UUID targetId = target.getUniqueId();
        expireDisplays();
        int targetCount = budget.countFor(targetId);
        ensureCleanupTask();

        double configuredHeight = plugin.getConfig().getDouble("damage-indicators.height-offset", DEFAULT_HEIGHT);
        double height = Double.isFinite(configuredHeight)
                ? Math.max(0.8, Math.min(3.5, configuredHeight))
                : DEFAULT_HEIGHT;
        double slotOffset = Math.min(targetCount, maxPerTarget - 1) * 0.18;
        Location location = target.getLocation().clone().add(0.0, height + slotOffset, 0.0);
        NamedTextColor color = colorFor(school);
        String amount = formatDamage(damage);
        String label = critical ? "✦ " + amount + "!" : amount;
        Component text = Component.text(label, color).decorate(TextDecoration.BOLD);

        TextDisplay display = null;
        try {
            display = target.getWorld().spawn(location, TextDisplay.class, hologram -> {
                hologram.text(text);
                hologram.setBillboard(Display.Billboard.CENTER);
                hologram.setSeeThrough(true);
                hologram.setShadowed(true);
                hologram.setPersistent(false);
                hologram.setInvulnerable(true);
                hologram.setSilent(true);
            });
            // Если конкретная сущность не допускает пассажира, display остаётся
            // в точке удара и всё равно удаляется общим lifecycle owner.
            target.addPassenger(display);
            long displayId = nextDisplayId++;
            for (long evictedId : budget.register(displayId, targetId, maxActive, maxPerTarget)) {
                removeById(evictedId);
            }
            activeDisplays.put(display,
                    new ActiveDisplay(displayId, targetId, System.currentTimeMillis() + duration * 50L));
        } catch (RuntimeException failure) {
            if (display != null && display.isValid()) {
                display.remove();
            }
            plugin.getLogger().fine("[DamageIndicators] Не удалось показать число урона: " + failure.getMessage());
        }
    }

    public void clear() {
        if (!Bukkit.isPrimaryThread()) {
            Bukkit.getScheduler().runTask(plugin, this::clear);
            return;
        }
        for (TextDisplay display : activeDisplays.keySet().toArray(TextDisplay[]::new)) {
            remove(display);
        }
        activeDisplays.clear();
        if (cleanupTask != null) {
            cleanupTask.cancel();
            cleanupTask = null;
        }
    }

    int activeDisplayCount() {
        return activeDisplays.size();
    }

    private void ensureCleanupTask() {
        if (cleanupTask == null || cleanupTask.isCancelled()) {
            cleanupTask = Bukkit.getScheduler().runTaskTimer(plugin, this::expireDisplays,
                    CLEANUP_PERIOD_TICKS, CLEANUP_PERIOD_TICKS);
        }
    }

    private void expireDisplays() {
        long now = System.currentTimeMillis();
        Iterator<Map.Entry<TextDisplay, ActiveDisplay>> iterator = activeDisplays.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<TextDisplay, ActiveDisplay> entry = iterator.next();
            TextDisplay display = entry.getKey();
            if (entry.getValue().expiresAtMillis() <= now || !display.isValid()) {
                iterator.remove();
                budget.remove(entry.getValue().id());
                if (display.isValid()) {
                    display.remove();
                }
            }
        }
        if (activeDisplays.isEmpty() && cleanupTask != null) {
            cleanupTask.cancel();
            cleanupTask = null;
        }
    }

    private int evictExpiredAndCountTarget(UUID targetId) {
        expireDisplays();
        int count = 0;
        for (ActiveDisplay active : activeDisplays.values()) {
            if (active.targetId().equals(targetId)) {
                count++;
            }
        }
        return count;
    }

    private boolean evictOldestForTarget(UUID targetId) {
        for (Map.Entry<TextDisplay, ActiveDisplay> entry : activeDisplays.entrySet()) {
            if (entry.getValue().targetId().equals(targetId)) {
                remove(entry.getKey());
                return true;
            }
        }
        return false;
    }

    private boolean evictOldest() {
        if (activeDisplays.isEmpty()) {
            return false;
        }
        remove(activeDisplays.keySet().iterator().next());
        return true;
    }

    private void remove(TextDisplay display) {
        ActiveDisplay active = activeDisplays.remove(display);
        if (active != null) {
            budget.remove(active.id());
        }
        if (display != null && display.isValid()) {
            display.remove();
        }
    }

    private void removeById(long id) {
        for (Map.Entry<TextDisplay, ActiveDisplay> entry : activeDisplays.entrySet()) {
            if (entry.getValue().id() == id) {
                remove(entry.getKey());
                return;
            }
        }
    }

    static boolean isEligible(double damage, boolean cancelled, boolean suppressed) {
        return !cancelled && !suppressed && Double.isFinite(damage) && damage > 0.0;
    }

    static NamedTextColor colorFor(School school) {
        if (school == null) {
            return NamedTextColor.WHITE;
        }
        return switch (school) {
            case PHYSICAL -> NamedTextColor.WHITE;
            case FIRE -> NamedTextColor.RED;
            case FROST -> NamedTextColor.AQUA;
            case NATURE -> NamedTextColor.GREEN;
            case SHADOW -> NamedTextColor.DARK_PURPLE;
            case HOLY -> NamedTextColor.YELLOW;
            case ARCANE -> NamedTextColor.LIGHT_PURPLE;
            case TRUE -> NamedTextColor.GOLD;
        };
    }

    static String formatDamage(double damage) {
        return String.format(Locale.ROOT, "%.1f", damage);
    }

    private record ActiveDisplay(long id, UUID targetId, long expiresAtMillis) {}
}
