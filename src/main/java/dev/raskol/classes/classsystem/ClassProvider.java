// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.classsystem;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import org.bukkit.entity.Player;
import org.bukkit.plugin.PluginManager;

import dev.raskol.classes.RaskolClasses;
import dev.raskol.classes.resource.ResourceService;

/**
 * Class Lock: LuckPerms primary-group resolution is the sole source of player class.
 * If the LP API is unavailable or the group state is ambiguous, class resolution fails closed.
 */
public final class ClassProvider {

    private final ClassCache cache = new ClassCache();
    private final LuckPermsBackend backend;

    public ClassProvider(RaskolClasses plugin) {
        LuckPermsBackend resolved = null;
        PluginManager pluginManager = plugin.getServer().getPluginManager();
        if (pluginManager.getPlugin("LuckPerms") != null) {
            try {
                resolved = new LuckPermsBackend(this, plugin);
            } catch (NoClassDefFoundError | Exception e) {
                plugin.getLogger().warning("LuckPerms API недоступен: " + e.getMessage());
                resolved = null;
            }
        }
        this.backend = resolved;
    }

    /** LP-бэкенд жив. */
    public boolean isAvailable() {
        return backend != null;
    }

    /** Источник класса для диагностики: LuckPerms — каноническая группа. */
    public String sourceOf() {
        return backend != null ? "lp" : "off";
    }

    /** Resolves the current authoritative LuckPerms state without guessing on conflicts. */
    public ClassGroupResolver.Resolution resolveDetailed(Player player) {
        UUID id = player.getUniqueId();
        if (backend == null) {
            cache.put(id, null);
            return ClassGroupResolver.unavailable();
        }
        ClassGroupResolver.Resolution resolution = backend.resolveDetailed(player);
        cache.put(id, resolution.playerClass());
        return resolution;
    }

    /** Join/startup resolver that waits for the LuckPerms user snapshot when necessary. */
    public CompletableFuture<ClassGroupResolver.Resolution> resolveDetailedForJoin(Player player) {
        UUID id = player.getUniqueId();
        if (backend == null) {
            cache.put(id, null);
            return CompletableFuture.completedFuture(ClassGroupResolver.unavailable());
        }
        return backend.resolveDetailedForJoin(player).thenApply(resolution -> {
            cache.put(id, resolution.playerClass());
            return resolution;
        });
    }

    /** Runs class-scoped cleanup before ResourceService restores a player's saved resource. */
    public CompletableFuture<Boolean> prepareClassReconciliation(
            UUID playerId, ClassGroupResolver.Resolution resolution) {
        return backend == null
                ? CompletableFuture.completedFuture(false)
                : backend.prepareClassReconciliation(playerId, resolution);
    }

    public void abortClassReconciliation(
            UUID playerId,
            ClassGroupResolver.Resolution resolution,
            CompletableFuture<Boolean> cleanupCompletion) {
        if (backend != null) {
            backend.abortClassReconciliation(playerId, resolution, cleanupCompletion);
        }
    }

    /** Commits the new baseline only after specialization reconciliation and required cleanup succeeded. */
    public CompletableFuture<Boolean> completeClassReconciliation(
            UUID playerId, ClassGroupResolver.Resolution resolution, CompletableFuture<Boolean> cleanupCompletion) {
        return backend == null
                ? CompletableFuture.completedFuture(false)
                : backend.completeClassReconciliation(playerId, resolution, cleanupCompletion);
    }

    public PlayerClass getClassOf(Player player) {
        UUID id = player.getUniqueId();
        ClassCache.Entry entry = cache.get(id);
        if (entry != null) {
            return entry.playerClass();
        }

        if (backend != null) {
            ClassGroupResolver.Resolution resolution = backend.resolveDetailed(player);
            if (!resolution.authoritative()) {
                cache.put(id, null);
                return null;
            }
            PlayerClass resolved = resolution.playerClass();
            cache.put(id, resolved);
            return resolved;
        }

        // LuckPerms — единственный канонический источник класса. Если API
        // недоступен, Class Lock закрывается: Core passport не подменяет primary group.
        cache.put(id, null);
        return null;
    }

    /**
     * Единая точка замены класса в LuckPerms. Используется переходом Фолианта
     * и будущими административными сценариями Class Lock.
     */
    public boolean replaceClassGroup(UUID playerId, PlayerClass targetClass) {
        return backend != null && backend.replaceClassGroup(playerId, targetClass);
    }

    public PlayerClass getCachedClass(UUID playerId) {
        ClassCache.Entry entry = cache.get(playerId);
        return entry == null ? null : entry.playerClass();
    }

    public void invalidate(UUID playerId) {
        cache.invalidate(playerId);
    }

    public CompletableFuture<Boolean> saveClassBaselineIfDirty() {
        return backend == null ? CompletableFuture.completedFuture(true) : backend.saveClassBaselineIfDirty();
    }

    public void forget(UUID playerId) {
        invalidate(playerId);
        if (backend != null) {
            backend.forget(playerId);
        }
    }

    public void setResourceService(ResourceService resourceService) {
        if (backend != null) {
            backend.setResourceService(resourceService);
        }
    }

    public void shutdown() {
        if (backend != null) {
            backend.unsubscribe();
        }
        cache.clear();
    }
}
