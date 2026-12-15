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
        reconcilePlayer(event.getPlayer());
        plugin.saveCharacterProfilesIfDirty();
    }

    /** Разовая синхронизация онлайна при старте плагина (игроки, зашедшие до enable). */
    public void resyncOnline() {
        for (Player online : plugin.getServer().getOnlinePlayers()) {
            reconcilePlayer(online);
        }
        plugin.saveCharacterProfilesIfDirty();
    }

    /**
     * Сначала сравнивает durable class baseline и при подтверждённой смене
     * ставит reset ресурса, затем выполняет Spec2 reconcile. LOWEST на join
     * гарантирует, что ResourceService ещё не восстановил старое значение.
     */
    private void reconcilePlayer(Player player) {
        UUID playerId = player.getUniqueId();
        plugin.ensureCharacterProfile(playerId);
        plugin.getClassProvider().invalidate(playerId);
        dev.raskol.classes.classsystem.ClassGroupResolver.Resolution resolution =
                plugin.getClassProvider().resolveDetailedForJoin(player);
        java.util.concurrent.CompletableFuture<Boolean> cleanup =
                plugin.getClassProvider().prepareClassReconciliation(playerId, resolution);
        plugin.getSpec2Service().reconcile(playerId);
        plugin.getClassProvider().completeClassReconciliation(playerId, resolution, cleanup);
        plugin.getHpSync().sync(player);
    }
}
