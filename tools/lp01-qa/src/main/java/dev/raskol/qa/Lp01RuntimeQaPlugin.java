// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.qa;

import java.io.File;
import java.lang.reflect.Method;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Isolated end-to-end LP-01 probe. It deliberately disables only RaskolClasses,
 * changes the real LuckPerms primary class group while the listener is absent,
 * then re-enables RaskolClasses with the same player still online.
 */
public final class Lp01RuntimeQaPlugin extends JavaPlugin implements Listener {

    private static final String PASS = "[RASKOL-LP01-QA] LP01_RUNTIME_PASS";
    private static final String FAIL = "[RASKOL-LP01-QA] LP01_RUNTIME_FAIL";

    private Player player;
    private UUID playerId;
    private int phase;
    private int ticks;
    private boolean started;
    private boolean finished;

    @Override
    public void onEnable() {
        if (Bukkit.getPluginManager().getPlugin("LuckPerms") == null) {
            fail("LuckPerms is not installed");
            return;
        }
        Bukkit.getPluginManager().registerEvents(this, this);
        getLogger().info("[RASKOL-LP01-QA] Waiting for the isolated protocol client");
        Bukkit.getScheduler().runTaskTimer(this, this::tick, 20L, 20L);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        if (started || finished) {
            return;
        }
        started = true;
        player = event.getPlayer();
        playerId = player.getUniqueId();
        getLogger().info("[RASKOL-LP01-QA] START player=" + playerId);
        phase = 1;
        ticks = 0;
    }

    private void tick() {
        if (finished || !started) {
            return;
        }
        if (player == null || !player.isOnline()) {
            fail("Protocol client disconnected during the lifecycle scenario");
            return;
        }
        ticks++;
        if (ticks > 120) {
            fail("Timeout in phase " + phase);
            return;
        }
        try {
            switch (phase) {
                case 1 -> initializeWarriorBaseline();
                case 2 -> seedAndPersistResource();
                case 3 -> transitionWhilePluginDisabled();
                case 4 -> verifyMageCleanup();
                case 5 -> { /* final delayed idempotency assertion is scheduled by phase 4 */ }
                default -> fail("Unknown phase " + phase);
            }
        } catch (Exception exception) {
            fail("Phase " + phase + " threw " + exception);
        }
    }

    private void initializeWarriorBaseline() {
        if (ticks == 1) {
            runConsole("lp creategroup class_warrior");
            runConsole("lp group class_warrior setweight 15");
            runConsole("lp user " + playerId + " parent set class_warrior");
        }
        if (baselineClass() == null) {
            return;
        }
        if (!"WARRIOR".equals(baselineClass())) {
            fail("Expected initial WARRIOR baseline, got " + baselineClass());
            return;
        }
        getLogger().info("[RASKOL-LP01-QA] INITIAL_WARRIOR_BASELINE_PASS");
        phase = 2;
        ticks = 0;
    }

    private void seedAndPersistResource() throws Exception {
        if (ticks == 1) {
            Plugin raskol = requireRaskol();
            Object resources = raskol.getClass().getMethod("getResources").invoke(raskol);
            invoke(resources, "add", new Class<?>[] {UUID.class, double.class}, playerId, 37.0);
            invoke(resources, "saveAll", new Class<?>[0]);
        }
        YamlConfiguration data = loadRaskolFile("resources.yml");
        if (data.getDouble(playerId.toString(), 0.0) < 30.0) {
            return;
        }
        getLogger().info("[RASKOL-LP01-QA] RESOURCE_SEED_PERSISTED value="
                + data.getDouble(playerId.toString()));
        phase = 3;
        ticks = 0;
    }

    private void transitionWhilePluginDisabled() {
        Plugin raskol = requireRaskol();
        if (ticks == 1) {
            Bukkit.getPluginManager().disablePlugin(raskol);
            if (raskol.isEnabled()) {
                fail("RaskolClasses remained enabled after disablePlugin");
                return;
            }
            if (!"WARRIOR".equals(baselineClass())) {
                fail("Durable baseline changed during plugin disable");
                return;
            }
            runConsole("lp creategroup class_mage");
            runConsole("lp group class_mage setweight 20");
            runConsole("lp user " + playerId + " parent set class_mage");
            getLogger().info("[RASKOL-LP01-QA] PLUGIN_DISABLED_CLASS_CHANGED_TO_MAGE");
            return;
        }
        if (ticks < 4) {
            return;
        }
        if (raskol.isEnabled()) {
            fail("RaskolClasses unexpectedly re-enabled before the QA step");
            return;
        }
        if (!"WARRIOR".equals(baselineClass())) {
            fail("Baseline advanced while RaskolClasses was disabled");
            return;
        }
        Bukkit.getPluginManager().enablePlugin(raskol);
        if (!raskol.isEnabled()) {
            fail("RaskolClasses failed to re-enable");
            return;
        }
        getLogger().info("[RASKOL-LP01-QA] PLUGIN_REENABLED_WITH_PERSISTED_WARRIOR_BASELINE");
        phase = 4;
        ticks = 0;
    }

    private void verifyMageCleanup() {
        String current = baselineClass();
        YamlConfiguration resources = loadRaskolFile("resources.yml");
        boolean pendingReset = resources.getBoolean("pending-resets." + playerId, false);
        boolean oldResourcePresent = resources.contains(playerId.toString());
        if (!"MAGE".equals(current) || !pendingReset || oldResourcePresent) {
            return;
        }
        getLogger().info("[RASKOL-LP01-QA] WARRIOR_TO_MAGE_CLEANUP_PASS"
                + " baseline=" + current
                + " pendingReset=" + pendingReset
                + " oldResourcePresent=" + oldResourcePresent);
        runConsole("lp user " + playerId + " permission set raskol.qa.noop true");
        Bukkit.getScheduler().runTaskLater(this, () -> {
            String repeatedBaseline = baselineClass();
            YamlConfiguration repeatedResources = loadRaskolFile("resources.yml");
            if (!"MAGE".equals(repeatedBaseline)
                    || !repeatedResources.getBoolean("pending-resets." + playerId, false)
                    || repeatedResources.contains(playerId.toString())) {
                fail("Repeated same-class LuckPerms event was not idempotent");
                return;
            }
            finished = true;
            getLogger().info(PASS + " player=" + playerId
                    + " restartBoundary=plugin-disable-enable"
                    + " baseline=WARRIOR->MAGE"
                    + " resourceReset=true"
                    + " repeatedEvent=idempotent");
            player.kickPlayer("LP-01 isolated runtime QA complete");
        }, 40L);
        phase = 5;
    }

    private Plugin requireRaskol() {
        Plugin plugin = Bukkit.getPluginManager().getPlugin("RaskolClasses");
        if (plugin == null) {
            throw new IllegalStateException("RaskolClasses plugin is unavailable");
        }
        return plugin;
    }

    private String baselineClass() {
        YamlConfiguration baseline = loadRaskolFile("class-baselines.yml");
        return baseline.getString("players." + playerId);
    }

    private YamlConfiguration loadRaskolFile(String name) {
        Plugin raskol = requireRaskol();
        File file = new File(raskol.getDataFolder(), name);
        return YamlConfiguration.loadConfiguration(file);
    }

    private void runConsole(String command) {
        if (!Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command)) {
            throw new IllegalStateException("Console command was not dispatched: " + command);
        }
    }

    private static Object invoke(Object target, String method, Class<?>[] parameterTypes, Object... args)
            throws Exception {
        Method reflected = target.getClass().getMethod(method, parameterTypes);
        return reflected.invoke(target, args);
    }

    private void fail(String reason) {
        if (finished) {
            return;
        }
        finished = true;
        getLogger().severe(FAIL + ": " + reason);
        if (player != null && player.isOnline()) {
            player.kickPlayer("LP-01 isolated runtime QA failed");
        }
    }
}
