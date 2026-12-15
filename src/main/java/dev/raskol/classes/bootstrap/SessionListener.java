// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.bootstrap;

import java.util.UUID;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import dev.raskol.classes.RaskolClasses;
import dev.raskol.classes.gui.book.SpecsTab;
import dev.raskol.classes.gui.book.TalentsTab;

/**
 * 1.14.10 (Sprint 7, Волна 7.2, P0-4-01): сессионные слушатели входа/выхода,
 * вынесенные из анонимных new Listener() в RaskolClasses.onEnable (аудит 4-01).
 *  - onQuit: чистка резистов/атрибутов/spec2-кэша + GUI-сессии книги (P1-3);
 *  - onJoin: reconcile spec2 и синхронизация HP-атрибута;
 *  - resyncOnline(): разовый прогон по онлайну при старте.
 *
 * Изменения Spec2 при выходе ставятся в очередь асинхронной записи.
 * YAML-снимок формируется на основном потоке, дисковая операция выполняется
 * выделенным последовательным writer без блокировки PlayerQuitEvent.
 */
public final class SessionListener implements Listener {

    private final RaskolClasses plugin;

    public SessionListener(RaskolClasses plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID quitUuid = event.getPlayer().getUniqueId();
        plugin.getResources().cancelDeferredJoinRestore(quitUuid);
        plugin.getResists().clear(quitUuid);
        plugin.getAttributes().clear(quitUuid);
        plugin.getSpec2Service().clear(quitUuid);
        // Классовые proc-кулдауны и незавершённые proc-reservations не переживают сессию.
        if (plugin.getPassives() != null) {
            plugin.getPassives().clear(quitUuid);
        }
        // 1.14.7 (Sprint 4, P1-3): GUI-сессия книги не переживает выход
        TalentsTab.clearSession(quitUuid);
        SpecsTab.clearSession(quitUuid);
        // Прогресс и Spec 2.0 записываются одним снимком characters.yml.
        plugin.saveCharacterProfilesIfDirty();
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        plugin.getResources().deferJoinRestore(player.getUniqueId());
        reconcilePlayer(player, true);
        plugin.saveCharacterProfilesIfDirty();
    }

    /** Разовая синхронизация онлайна при старте плагина (игроки, зашедшие до enable). */
    public void resyncOnline() {
        for (Player online : plugin.getServer().getOnlinePlayers()) {
            plugin.getResources().deferJoinRestore(online.getUniqueId());
            reconcilePlayer(online, true);
        }
        plugin.saveCharacterProfilesIfDirty();
    }

    /**
     * LuckPerms user загружается асинхронно. Bukkit-состояние меняется только
     * после возврата на основной поток; ResourceService ждёт завершения этой
     * сверки на PlayerJoin, чтобы не восстановить старый ресурс до проверки класса.
     */
    private void reconcilePlayer(Player player, boolean restoreResourceAfterward) {
        UUID playerId = player.getUniqueId();
        plugin.ensureCharacterProfile(playerId);
        plugin.getClassProvider().invalidate(playerId);
        plugin.getClassProvider().resolveDetailedForJoin(player).whenComplete((resolution, loadError) -> {
            runOnMainThread(() -> {
                if (!plugin.isEnabled() || !player.isOnline()) {
                    return;
                }
                if (loadError != null || resolution == null) {
                    plugin.getLogger()
                            .warning("Class Lock: не удалось разрешить LuckPerms state для " + playerId
                                    + "; destructive cleanup пропущен");
                    finishJoinReconciliation(
                            player,
                            null,
                            java.util.concurrent.CompletableFuture.completedFuture(false),
                            false,
                            restoreResourceAfterward);
                    return;
                }

                java.util.concurrent.CompletableFuture<Boolean> cleanup =
                        plugin.getClassProvider().prepareClassReconciliation(playerId, resolution);
                boolean reconcileSucceeded = false;
                try {
                    plugin.getSpec2Service().reconcile(playerId);
                    plugin.getHpSync().sync(player);
                    reconcileSucceeded = true;
                } catch (RuntimeException exception) {
                    plugin.getLogger()
                            .log(
                                    java.util.logging.Level.SEVERE,
                                    "Не удалось согласовать Spec2 после проверки класса " + playerId,
                                    exception);
                }
                if (!reconcileSucceeded) {
                    plugin.getClassProvider().abortClassReconciliation(playerId, resolution, cleanup);
                }
                finishJoinReconciliation(player, resolution, cleanup, reconcileSucceeded, restoreResourceAfterward);
            });
        });
    }

    private void finishJoinReconciliation(
            Player player,
            dev.raskol.classes.classsystem.ClassGroupResolver.Resolution resolution,
            java.util.concurrent.CompletableFuture<Boolean> cleanup,
            boolean reconcileSucceeded,
            boolean restoreResourceAfterward) {
        java.util.concurrent.CompletableFuture<Boolean> baseline = reconcileSucceeded
                ? plugin.getClassProvider().completeClassReconciliation(player.getUniqueId(), resolution, cleanup)
                : java.util.concurrent.CompletableFuture.completedFuture(false);
        baseline.whenComplete((saved, error) -> runOnNextTick(() -> {
            if (restoreResourceAfterward && player.isOnline()) {
                plugin.getResources().restoreDeferredJoin(player);
            }
            if (error != null || !Boolean.TRUE.equals(saved)) {
                plugin.getLogger()
                        .warning("Class Lock: reconciliation не подтверждён для " + player.getUniqueId()
                                + "; baseline не продвинут");
            }
        }));
    }

    /** ResourceService's normal-priority join handler must observe the deferral gate first. */
    private void runOnNextTick(Runnable task) {
        try {
            plugin.getServer().getScheduler().runTask(plugin, task);
        } catch (RuntimeException exception) {
            plugin.getLogger()
                    .log(
                            java.util.logging.Level.WARNING,
                            "Class Lock: не удалось отложить завершение join reconciliation",
                            exception);
        }
    }

    private void runOnMainThread(Runnable task) {
        try {
            if (org.bukkit.Bukkit.isPrimaryThread()) {
                task.run();
            } else {
                plugin.getServer().getScheduler().runTask(plugin, task);
            }
        } catch (RuntimeException exception) {
            plugin.getLogger()
                    .log(
                            java.util.logging.Level.WARNING,
                            "Class Lock: не удалось вернуть reconciliation на основной поток",
                            exception);
        }
    }
}
