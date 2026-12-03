// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.attribute;

import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;

import dev.raskol.classes.RaskolClasses;
import dev.raskol.classes.bootstrap.runtime.PlayerCallbackRuntimeOwner;

/**
 * 1.9.3 (план B — виртуальный пул HP):
 * Ванильный MAX_HEALTH = carrier = min(formula, 1024) — носитель-пропорция.
 * Реальный боевой пул = formula (effective), живёт в HpBarService/CombatService.
 * Sync устанавливает carrier на join/respawn/reload/invalidate + sweep 5 с.
 * Datapack больше НЕ требуется: потолок 1024 обходится масштабированием, а не оверрайдом.
 *
 * 1.15.7 (Волна 7c): без изменений. 2.6-85 (max_health сохраняется в данных
 * игрока) относится к HpBarService (PDC-сохранение в health.yml), не к
 * HpAttributeSync (baseValue — runtime-атрибут, не сохраняется в player data).
 */
public final class HpAttributeSync implements Listener {

    private final RaskolClasses plugin;
    private final PlayerCallbackRuntimeOwner respawnCallbacks;

    public HpAttributeSync(RaskolClasses plugin, PlayerCallbackRuntimeOwner respawnCallbacks) {
        this.plugin = plugin;
        this.respawnCallbacks = respawnCallbacks;
    }

    /**
     * Синхронизация делегируется единственному владельцу MAX_HEALTH.
     * HpBarService учитывает сторонние AttributeModifier и корректирует
     * собственный модификатор без конкурирующей записи в baseValue.
     */
    public void sync(Player player) {
        var hpBarService = plugin.getHpBarService();
        if (!shouldDelegate(player, hpBarService != null)) {
            return;
        }
        hpBarService.syncMaxHealth(player);
    }

    static boolean shouldDelegate(Player player, boolean canonicalOwnerReady) {
        return player != null && player.isOnline() && canonicalOwnerReady;
    }

    /** Массовая синхронизация всех онлайн-игроков (для /rc reload и reconcile). */
    public void syncAll() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            sync(p);
        }
    }

    /** Синхронизация по UUID (для вызова из AttributeService.invalidate). */
    public void syncByUuid(UUID uuid) {
        Player p = Bukkit.getPlayer(uuid);
        if (p != null && p.isOnline()) {
            sync(p);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        sync(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        try {
            respawnCallbacks.cancel(event.getPlayer().getUniqueId());
        } catch (RuntimeException exception) {
            plugin.getLogger()
                    .log(
                            java.util.logging.Level.WARNING,
                            "Не удалось отменить HP attribute respawn callback",
                            exception);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRespawn(PlayerRespawnEvent event) {
        UUID playerId = event.getPlayer().getUniqueId();
        respawnCallbacks.schedule(playerId, 2L, id -> {
            Player current = Bukkit.getPlayer(id);
            if (current != null && current.isOnline()) {
                sync(current);
            }
        });
    }
}
