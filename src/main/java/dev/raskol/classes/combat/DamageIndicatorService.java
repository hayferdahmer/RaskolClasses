// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.combat;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Set;

import org.bukkit.Bukkit;
import org.bukkit.Display;
import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.TextDisplay;

import dev.raskol.classes.RaskolClasses;
import dev.raskol.classes.combat.school.School;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;

/**
 * Отображает подтверждённый итоговый урон над целью.
 *
 * <p>Path B вызывает сервис после измерения фактически применённого урона;
 * Path A — из MONITOR после завершения обработки Paper damage event.
 * Синтетические carrier events Path B отсекаются до вызова сервиса.
 */
public final class DamageIndicatorService {
    private static final int DEFAULT_DURATION_TICKS = 24;
    private static final double DEFAULT_HEIGHT = 1.8;

    private final RaskolClasses plugin;
    private final Set<TextDisplay> activeDisplays = Collections.newSetFromMap(new IdentityHashMap<>());
    private int nextHeightSlot;

    public DamageIndicatorService(RaskolClasses plugin) {
        this.plugin = plugin;
    }

    public void show(LivingEntity target, double damage, School school, boolean critical) {
        show(target, null, damage, school, critical);
    }

    public void show(LivingEntity target, org.bukkit.entity.Entity source, double damage, School school, boolean critical) {
        if (target == null || !Double.isFinite(damage) || damage <= 0.0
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
        double configuredHeight = plugin.getConfig().getDouble("damage-indicators.height-offset", DEFAULT_HEIGHT);
        double height = Double.isFinite(configuredHeight) ? Math.max(0.8, Math.min(3.5, configuredHeight)) : DEFAULT_HEIGHT;
        double slotOffset = (nextHeightSlot++ % 4) * 0.22;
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
            target.addPassenger(display);
            TextDisplay tracked = display;
            activeDisplays.add(tracked);
            Bukkit.getScheduler().runTaskLater(plugin, () -> remove(tracked), duration);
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
        for (TextDisplay display : Set.copyOf(activeDisplays)) {
            remove(display);
        }
        activeDisplays.clear();
    }

    private void remove(TextDisplay display) {
        activeDisplays.remove(display);
        if (display != null && display.isValid()) {
            display.remove();
        }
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
}
