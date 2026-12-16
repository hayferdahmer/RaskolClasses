// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.qa;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

import dev.raskol.classes.RaskolClasses;
import dev.raskol.classes.bootstrap.SessionListener;

/**
 * Three-process LP-01 integration probe:
 * 1) persist WARRIOR baseline and a non-zero resource;
 * 2) change LuckPerms to MAGE while RaskolClasses is absent;
 * 3) start a fresh Paper process and verify transition cleanup on player join.
 *
 * Paper closes a plugin classloader on disable, so this intentionally uses real
 * server process restarts rather than PluginManager.disablePlugin/enablePlugin.
 */
public final class Lp01RuntimeQaPlugin extends JavaPlugin implements Listener {

    private static final String PREFIX = "[RASKOL-LP01-QA]";
    private static final String FAIL = PREFIX + " LP01_RUNTIME_FAIL";

    private String mode;
    private Player player;
    private UUID playerId;
    private int phase;
    private int ticks;
    private boolean started;
    private boolean finished;
    private boolean pendingResetObserved;

    @Override
    public void onEnable() {
        mode = System.getProperty("raskol.lp01.mode", "verify").toLowerCase(Locale.ROOT);
        boolean raskolPresent = Bukkit.getPluginManager().getPlugin("RaskolClasses") != null;
        if ("transition".equals(mode) == raskolPresent) {
            fail("Unexpected RaskolClasses presence for mode " + mode);
            return;
        }
        if (!"seed".equals(mode) && !"transition".equals(mode) && !"verify".equals(mode) && !"life01".equals(mode) && !"verify-corrupt".equals(mode)
                && !"verify-spec2-failure".equals(mode) && !"verify-missing-baseline".equals(mode)) {
            fail("Unknown mode " + mode);
            return;
        }
        if (Bukkit.getPluginManager().getPlugin("LuckPerms") == null) {
            fail("LuckPerms is not installed");
            return;
        }
        if ("verify-spec2-failure".equals(mode)) {
            try {
                disableSpec2ServiceForFailureProbe();
            } catch (ReflectiveOperationException exception) {
                fail("Could not inject isolated Spec2 reconciliation failure: " + exception);
                return;
            }
        }
        Bukkit.getPluginManager().registerEvents(this, this);
        getLogger().info(PREFIX + " Waiting for protocol client; mode=" + mode);
        Bukkit.getScheduler().runTaskTimer(this, this::tick, 1L, 1L);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        if (started || finished) {
            return;
        }
        started = true;
        player = event.getPlayer();
        playerId = player.getUniqueId();
        getLogger().info(PREFIX + " START mode=" + mode + " player=" + playerId);
        phase = 1;
        ticks = 0;
    }

    private void tick() {
        if (finished || !started) {
            return;
        }
        if (player == null || !player.isOnline()) {
            fail("Protocol client disconnected during mode " + mode);
            return;
        }
        ticks++;
        if (ticks > 2400) {
            fail("Timeout in mode " + mode + " phase " + phase);
            return;
        }
        try {
            switch (mode) {
                case "seed" -> tickSeed();
                case "transition" -> tickTransition();
                case "verify" -> tickVerify();
                case "verify-corrupt" -> tickVerifyCorrupt();
                case "verify-spec2-failure" -> tickVerifySpec2Failure();
                case "verify-missing-baseline" -> tickVerifyMissingBaseline();
                case "life01" -> tickLife01();
                default -> fail("Unsupported mode " + mode);
            }
        } catch (Exception exception) {
            fail("Mode " + mode + " phase " + phase + " threw " + exception);
        }
    }

    private void tickSeed() throws Exception {
        if (phase == 1) {
            initializeWarriorBaseline();
            return;
        }
        if (phase == 2) {
            if (ticks == 1) {
                Object resources = requireRaskol().getClass().getMethod("getResources").invoke(requireRaskol());
                invoke(resources, "add", new Class<?>[] {UUID.class, double.class}, playerId, 37.0);
                invoke(resources, "saveAll", new Class<?>[0]);
            }
            YamlConfiguration data = loadRaskolFile("resources.yml");
            if (data.getDouble(playerId.toString(), 0.0) < 30.0) {
                return;
            }
            getLogger().info(PREFIX + " LP01_SEED_PASS baseline=WARRIOR resource=37.0 player=" + playerId);
            finishAndShutdown();
        }
    }

    private void initializeWarriorBaseline() {
        if (ticks == 1) {
            runConsole("lp creategroup class_warrior");
            runConsole("lp group class_warrior setweight 15");
            runConsole("lp user " + playerId + " parent set class_warrior");
        }
        String baseline = baselineClass();
        if (baseline == null) {
            return;
        }
        if (!"WARRIOR".equals(baseline)) {
            fail("Expected initial WARRIOR baseline, got " + baseline);
            return;
        }
        getLogger().info(PREFIX + " INITIAL_WARRIOR_BASELINE_PASS");
        phase = 2;
        ticks = 0;
    }

    private void tickTransition() throws Exception {
        if (phase == 1) {
            if (ticks == 1) {
                if (requireRaskolAbsent()) {
                    runConsole("lp creategroup class_mage");
                    runConsole("lp group class_mage setweight 20");
                    String target = System.getProperty("raskol.lp01.target", "class_mage");
                    runConsole("lp user " + playerId + " parent set " + target);
                }
            }
            if (ticks < 60) {
                return;
            }
            String targetGroup = System.getProperty("raskol.lp01.target", "class_mage");
            String actualPrimaryGroup = luckPermsPrimaryGroup();
            if (!targetGroup.equalsIgnoreCase(actualPrimaryGroup)) {
                fail("LuckPerms primary group did not change as requested: expected="
                        + targetGroup + " actual=" + actualPrimaryGroup);
                return;
            }
            String baseline = baselineClass();
            String expectedBaseline = System.getProperty("raskol.lp01.expected-baseline", "WARRIOR");
            if (!expectedBaseline.equals(baseline)) {
                fail("Baseline changed while RaskolClasses was absent: " + baseline
                        + " expected=" + expectedBaseline);
                return;
            }
            getLogger().info(PREFIX + " LP01_OFFLINE_TRANSITION_PASS"
                    + " primaryGroupChange=" + System.getProperty("raskol.lp01.target", "class_mage")
                    + " durableBaselineStill=" + System.getProperty("raskol.lp01.expected-baseline", "WARRIOR")
                    + " player=" + playerId);
            finishAndShutdown();
        }
    }


    private String luckPermsPrimaryGroup() throws Exception {
        Class<?> providerType = Class.forName("net.luckperms.api.LuckPermsProvider");
        Object luckPerms = providerType.getMethod("get").invoke(null);
        Object userManager = luckPerms.getClass().getMethod("getUserManager").invoke(luckPerms);
        Object user = userManager.getClass().getMethod("getUser", UUID.class).invoke(userManager, playerId);
        if (user == null) {
            throw new IllegalStateException("LuckPerms user is not loaded for " + playerId);
        }
        return (String) user.getClass().getMethod("getPrimaryGroup").invoke(user);
    }

    private void tickVerify() throws Exception {
        YamlConfiguration resources = loadRaskolFile("resources.yml");
        if (resources.getBoolean("pending-resets." + playerId, false)) {
            pendingResetObserved = true;
        }

        if (phase == 1) {
            String baseline = baselineClass();
            boolean pendingReset = resources.getBoolean("pending-resets." + playerId, false);
            double storedResource = resources.getDouble(playerId.toString(), 0.0);
            if (!"MAGE".equals(baseline) || pendingReset || storedResource >= 1.0) {
                return;
            }
            getLogger().info(PREFIX + " WARRIOR_TO_MAGE_CLEANUP_PASS"
                    + " baseline=" + baseline
                    + " oldResource=" + storedResource
                    + " pendingResetObserved=" + pendingResetObserved);
            Object resourceService = requireRaskol().getClass().getMethod("getResources").invoke(requireRaskol());
            invoke(resourceService, "add", new Class<?>[] {UUID.class, double.class}, playerId, 11.0);
            invoke(resourceService, "saveAll", new Class<?>[0]);
            phase = 2;
            ticks = 0;
            return;
        }

        if (phase == 2) {
            double storedResource = resources.getDouble(playerId.toString(), 0.0);
            if (storedResource < 10.0) {
                return;
            }
            runConsole("lp user " + playerId + " permission set raskol.qa.noop true");
            phase = 3;
            ticks = 0;
            return;
        }

        if (phase == 3 && ticks >= 40) {
            String baseline = baselineClass();
            YamlConfiguration latest = loadRaskolFile("resources.yml");
            double resourceValue = latest.getDouble(playerId.toString(), 0.0);
            boolean pendingReset = latest.getBoolean("pending-resets." + playerId, false);
            if (!"MAGE".equals(baseline) || pendingReset || resourceValue < 10.0) {
                fail("Same-class LuckPerms recalculation was not idempotent"
                        + " baseline=" + baseline
                        + " resource=" + resourceValue
                        + " pendingReset=" + pendingReset);
                return;
            }
            getLogger().info(PREFIX + " LP01_RUNTIME_PASS"
                    + " serverRestarts=2"
                    + " baseline=WARRIOR->MAGE"
                    + " resourceReset=true"
                    + " sameClassRecalculation=idempotent"
                    + " resourceAfterNoop=" + resourceValue
                    + " player=" + playerId);
            finishAndShutdown();
        }
    }

    /**
     * LIFE-01: an already-online player is reconciled during plugin startup,
     * then the durable resource value is restored exactly once. A pending reset
     * must take precedence over the stored value.
     */
    private void tickLife01() throws Exception {
        Object raskol = requireRaskol();
        Object resources = raskol.getClass().getMethod("getResources").invoke(raskol);

        if (phase == 1) {
            if (ticks == 1) {
                runConsole("lp creategroup class_warrior");
                runConsole("lp group class_warrior setweight 15");
                runConsole("lp user " + playerId + " parent set class_warrior");
            }
            if (!"WARRIOR".equals(baselineClass())) {
                return;
            }
            phase = 2;
            ticks = 0;
            return;
        }

        if (phase == 2) {
            if (ticks == 1) {
                invoke(resources, "add", new Class<?>[] {UUID.class, double.class}, playerId, 47.0);
                invoke(resources, "saveAll", new Class<?>[0]);
            }
            if (loadRaskolFile("resources.yml").getDouble(playerId.toString(), 0.0) < 46.0) {
                return;
            }

            removeRuntimeResourceState(resources);
            SessionListener sessions = new SessionListener((RaskolClasses) raskol);
            sessions.resyncOnline();
            sessions.resyncOnline();
            phase = 3;
            ticks = 0;
            return;
        }

        if (phase == 3) {
            double restored = runtimeResourceValue(resources);
            if (restored < 46.0) {
                return;
            }
            if (Math.abs(restored - 47.0) > 0.0001) {
                fail("Repeated resyncOnline changed restored resource: " + restored);
                return;
            }
            getLogger().info("[RASKOL-LIFE01-QA] LIFE01_ONLINE_RESTORE_PASS"
                    + " value=" + restored
                    + " repeatedResync=idempotent"
                    + " player=" + playerId);
            Object result = invoke(
                    resources, "markResetOnJoinAndPersist", new Class<?>[] {UUID.class}, playerId);
            ((CompletableFuture<?>) result).get(5, TimeUnit.SECONDS);
            phase = 4;
            ticks = 0;
            return;
        }

        if (phase == 4) {
            new SessionListener((RaskolClasses) raskol).resyncOnline();
            phase = 5;
            ticks = 0;
            return;
        }

        if (phase == 5) {
            double restored = runtimeResourceValue(resources);
            boolean pending = loadRaskolFile("resources.yml")
                    .getBoolean("pending-resets." + playerId, false);
            if (restored > 0.0001 || pending) {
                return;
            }
            getLogger().info("[RASKOL-LIFE01-QA] LIFE01_PENDING_RESET_PASS"
                    + " value=" + restored
                    + " pendingMarker=" + pending
                    + " player=" + playerId);
            getLogger().info("[RASKOL-LIFE01-QA] LIFE01_RUNTIME_PASS"
                    + " onlineRestore=true"
                    + " repeatedRestore=idempotent"
                    + " pendingResetWins=true");
            finishAndShutdown();
        }
    }

    private void removeRuntimeResourceState(Object resources) throws Exception {
        Field statesField = resources.getClass().getDeclaredField("states");
        statesField.setAccessible(true);
        ((Map<?, ?>) statesField.get(resources)).remove(playerId);

        Field restoredField = resources.getClass().getDeclaredField("restoredPlayers");
        restoredField.setAccessible(true);
        ((Set<?>) restoredField.get(resources)).remove(playerId);
    }

    private double runtimeResourceValue(Object resources) throws Exception {
        Field statesField = resources.getClass().getDeclaredField("states");
        statesField.setAccessible(true);
        Object state = ((Map<?, ?>) statesField.get(resources)).get(playerId);
        if (state == null) {
            return -1.0;
        }
        return ((Number) state.getClass().getMethod("getValue").invoke(state)).doubleValue();
    }


    private void tickVerifyCorrupt() throws Exception {
        if (ticks < 80) {
            return;
        }
        File baselineFile = new File(
                new File(getDataFolder().getParentFile(), "RaskolClasses"),
                "class-baselines.yml");
        String baselineContents = Files.readString(baselineFile.toPath());
        YamlConfiguration resources = loadRaskolFile("resources.yml");
        double storedResource = resources.getDouble(playerId.toString(), 0.0);
        boolean pendingReset = resources.getBoolean("pending-resets." + playerId, false);
        if (!baselineContents.contains("class_future")) {
            fail("Corrupt/unknown baseline was overwritten during authoritative LuckPerms transition");
            return;
        }
        if (storedResource < 10.0 || pendingReset) {
            fail("Corrupt baseline triggered destructive resource cleanup"
                    + " resource=" + storedResource + " pendingReset=" + pendingReset);
            return;
        }
        getLogger().info(PREFIX + " LP01_CORRUPT_BASELINE_FAIL_CLOSED_PASS"
                + " unknownBaselinePreserved=true"
                + " resourcePreserved=" + storedResource
                + " pendingReset=" + pendingReset
                + " player=" + playerId);
        finishAndShutdown();
    }


    private void tickVerifyMissingBaseline() throws Exception {
        if (ticks < 80) {
            return;
        }
        String baseline = baselineClass();
        YamlConfiguration resources = loadRaskolFile("resources.yml");
        double storedResource = resources.getDouble(playerId.toString(), 0.0);
        boolean pendingReset = resources.getBoolean("pending-resets." + playerId, false);
        if (!"MAGE".equals(baseline)) {
            fail("Missing baseline was not safely seeded from authoritative LuckPerms: " + baseline);
            return;
        }
        if (storedResource < 10.0 || pendingReset) {
            fail("Missing baseline triggered destructive cleanup"
                    + " resource=" + storedResource + " pendingReset=" + pendingReset);
            return;
        }
        getLogger().info(PREFIX + " LP01_MISSING_BASELINE_FIRST_OBSERVATION_PASS"
                + " seededFromLuckPerms=" + baseline
                + " resourcePreserved=" + storedResource
                + " pendingReset=" + pendingReset
                + " player=" + playerId);
        finishAndShutdown();
    }

    private void disableSpec2ServiceForFailureProbe() throws ReflectiveOperationException {
        Plugin raskol = Bukkit.getPluginManager().getPlugin("RaskolClasses");
        if (raskol == null || !raskol.isEnabled()) {
            throw new IllegalStateException("RaskolClasses must be enabled for the Spec2 failure probe");
        }
        Field serviceField = raskol.getClass().getDeclaredField("spec2Service");
        serviceField.setAccessible(true);
        if (serviceField.get(raskol) == null) {
            throw new IllegalStateException("Spec2 service was already unavailable");
        }
        serviceField.set(raskol, null);
    }

    private void tickVerifySpec2Failure() throws Exception {
        if (ticks < 100) {
            return;
        }
        String baseline = baselineClass();
        YamlConfiguration resources = loadRaskolFile("resources.yml");
        boolean pendingReset = resources.getBoolean("pending-resets." + playerId, false);
        if (!"MAGE".equals(baseline)) {
            fail("Baseline advanced despite injected Spec2 reconciliation failure: " + baseline);
            return;
        }
        double storedResource = resources.getDouble(playerId.toString(), 0.0);
        if (storedResource > 0.0001 && !pendingReset) {
            fail("Resource was not reset after failed Spec2 reconciliation"
                    + " resource=" + storedResource + " pendingReset=" + pendingReset);
            return;
        }
        getLogger().info(PREFIX + " LP01_SPEC2_RECONCILIATION_FAILURE_NO_COMMIT_PASS"
                + " baselineStill=" + baseline
                + " resource=" + storedResource
                + " pendingReset=" + pendingReset
                + " player=" + playerId);
        finishAndShutdown();
    }

    private boolean requireRaskolAbsent() {
        if (Bukkit.getPluginManager().getPlugin("RaskolClasses") != null) {
            fail("RaskolClasses must be absent during the LuckPerms transition phase");
            return false;
        }
        return true;
    }

    private Plugin requireRaskol() {
        Plugin plugin = Bukkit.getPluginManager().getPlugin("RaskolClasses");
        if (plugin == null || !plugin.isEnabled()) {
            throw new IllegalStateException("RaskolClasses is not enabled in mode " + mode);
        }
        return plugin;
    }

    private String baselineClass() {
        YamlConfiguration baseline = loadRaskolFile("class-baselines.yml");
        return baseline.getString("players." + playerId);
    }

    private YamlConfiguration loadRaskolFile(String name) {
        File pluginsFolder = getDataFolder().getParentFile();
        File raskolFolder = new File(pluginsFolder, "RaskolClasses");
        return YamlConfiguration.loadConfiguration(new File(raskolFolder, name));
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

    private void finishAndShutdown() {
        finished = true;
        Bukkit.getScheduler().runTaskLater(this, Bukkit::shutdown, 20L);
    }

    private void fail(String reason) {
        if (finished) {
            return;
        }
        finished = true;
        getLogger().severe(FAIL + " mode=" + mode + ": " + reason);
        Bukkit.getScheduler().runTaskLater(this, Bukkit::shutdown, 20L);
    }
}
