// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.classsystem;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.entity.Player;

import dev.raskol.classes.RaskolClasses;
import dev.raskol.classes.resource.ResourceService;

import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.event.EventSubscription;
import net.luckperms.api.event.user.UserDataRecalculateEvent;
import net.luckperms.api.model.group.Group;
import net.luckperms.api.model.user.User;
import net.luckperms.api.node.NodeType;
import net.luckperms.api.node.types.InheritanceNode;
import net.luckperms.api.node.types.WeightNode;

/**
 * LP-бэкенд определения класса: группа LuckPerms вида class_<NAME> → PlayerClass.
 * Конструктор бросает IllegalStateException/NoClassDefFoundError, если LuckPerms
 * не загружен — ClassProvider ловит это и живёт без бэкенда.
 *
 * Подписка на UserDataRecalculateEvent: инвалидация кэша класса всегда;
 * сброс ресурса — ТОЛЬКО при фактической смене класса.
 *
 * 1.15.5 (аудит 2.6-78): ранее resourceService.clear(uuid) вызывался на ЛЮБОЙ
 * пересчёт данных LP (vault-синхронизация, выдача несвязанной группы, временная
 * нода) — шкала ресурса обнулялась посреди боя. Теперь бэкенд сверяет durable baseline
 * и сбрасывает ресурс только при подтверждённой смене класса. Оффлайн-смена помечается
 * resetOnJoin: ResourceService обнулит шкалу при входе вместо восстановления старой.
 */
public final class LuckPermsBackend {

    private final ClassProvider provider;
    private final RaskolClasses plugin;
    private final LuckPerms api;
    private final EventSubscription<UserDataRecalculateEvent> subscription;
    private final ClassBaselineStorage baselineStorage;

    private final Set<UUID> conflictWarnings = ConcurrentHashMap.newKeySet();
    private final ConcurrentHashMap<UUID, ReconciliationAttempt> activeReconciliations = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<UUID, ClassGroupResolver.Resolution> queuedReconciliations =
            new ConcurrentHashMap<>();

    private record ReconciliationAttempt(
            ClassGroupResolver.Status status, PlayerClass targetClass, CompletableFuture<Boolean> cleanup) {}

    private ResourceService resourceService;

    public LuckPermsBackend(ClassProvider provider, RaskolClasses plugin) {
        this.provider = provider;
        this.plugin = plugin;
        this.api = LuckPermsProvider.get(); // бросит, если LP не загружен
        this.baselineStorage = new ClassBaselineStorage(
                new java.io.File(plugin.getDataFolder(), ClassBaselineStorage.FILE_NAME),
                plugin.storageWriter(),
                plugin.getLogger());
        this.subscription = api.getEventBus().subscribe(plugin, UserDataRecalculateEvent.class, this::onRecalculate);
    }

    /** Ресурс-сервис для сброса шкалы при смене класса. */
    public void setResourceService(ResourceService resourceService) {
        this.resourceService = resourceService;
    }

    /**
     * Класс определяется только primary-группой class_<NAME>.
     * Несколько эффективных class_* групп или class_* не в primary — конфликт,
     * а не повод выбирать случайную наследуемую группу.
     */
    public PlayerClass resolve(Player player) {
        return resolveDetailed(player).playerClass();
    }

    public ClassGroupResolver.Resolution resolveDetailed(Player player) {
        if (api == null || player == null) {
            return ClassGroupResolver.unavailable();
        }
        return resolveUser(api.getUserManager().getUser(player.getUniqueId()));
    }

    /**
     * Join/startup path: make sure LuckPerms has loaded the user before deciding
     * that the authoritative state is NO_CLASS. A missing in-memory LP user is
     * UNAVAILABLE, never evidence that an old class should be destructively cleared.
     */
    public CompletableFuture<ClassGroupResolver.Resolution> resolveDetailedForJoin(Player player) {
        if (api == null || player == null) {
            return CompletableFuture.completedFuture(ClassGroupResolver.unavailable());
        }
        UUID playerId = player.getUniqueId();
        try {
            User cached = api.getUserManager().getUser(playerId);
            CompletableFuture<User> loaded = cached == null
                    ? api.getUserManager().loadUser(playerId)
                    : CompletableFuture.completedFuture(cached);
            return loaded.handle((user, error) -> {
                if (error != null || user == null) {
                    plugin.getLogger()
                            .warning("Не удалось загрузить LuckPerms user для безопасной сверки class baseline "
                                    + playerId + (error == null ? "" : ": " + error.getMessage()));
                    return ClassGroupResolver.unavailable();
                }
                return resolveUser(user);
            });
        } catch (RuntimeException exception) {
            plugin.getLogger()
                    .warning("Не удалось запустить загрузку LuckPerms user для " + playerId + ": "
                            + exception.getMessage());
            return CompletableFuture.completedFuture(ClassGroupResolver.unavailable());
        }
    }

    /** Резолв по LP-User; работает и для офлайн-событий. */
    private ClassGroupResolver.Resolution resolveUser(User user) {
        if (user == null) {
            return ClassGroupResolver.unavailable();
        }
        List<String> inheritedNames = user.getInheritedGroups(user.getQueryOptions()).stream()
                .map(Group::getName)
                .toList();
        return ClassGroupResolver.resolve(user.getPrimaryGroup(), inheritedNames);
    }

    /**
     * Атомарно заменяет единственную class_* группу и выставляет её primary.
     * При невозможности подтвердить итоговую primary-группу исходные узлы
     * восстанавливаются, а переход отклоняется.
     */
    public boolean replaceClassGroup(UUID uuid, PlayerClass targetClass) {
        if (api == null || uuid == null || targetClass == null) {
            return false;
        }

        String targetGroup = "class_" + targetClass.name().toLowerCase(java.util.Locale.ROOT);
        User user = null;
        List<InheritanceNode> previousClassNodes = new ArrayList<>();
        String previousPrimary = null;
        boolean snapshotCaptured = false;
        try {
            ensureClassGroup(targetGroup);
            user = api.getUserManager().loadUser(uuid).join();
            if (user == null) {
                return false;
            }

            previousPrimary = user.getPrimaryGroup();
            for (InheritanceNode node : user.getNodes(NodeType.INHERITANCE)) {
                if (isClassGroup(node.getGroupName())) {
                    previousClassNodes.add(node);
                }
            }
            snapshotCaptured = true;

            for (InheritanceNode node : previousClassNodes) {
                user.data().remove(node);
            }
            user.data().add(InheritanceNode.builder(targetGroup).build());

            if (!user.setPrimaryGroup(targetGroup).wasSuccessful()) {
                restoreClassGroups(user, previousClassNodes, previousPrimary);
                return false;
            }

            api.getUserManager().saveUser(user).join();
            ClassGroupResolver.Resolution resolution = resolveUser(user);
            if (resolution.status() != ClassGroupResolver.Status.RESOLVED || resolution.playerClass() != targetClass) {
                restoreClassGroups(user, previousClassNodes, previousPrimary);
                return false;
            }

            conflictWarnings.remove(uuid);
            provider.invalidate(uuid);
            return true;
        } catch (Exception exception) {
            if (user != null && snapshotCaptured) {
                restoreClassGroups(user, previousClassNodes, previousPrimary);
            }
            plugin.getLogger()
                    .warning("Не удалось заменить class-группу игрока " + uuid + ": " + exception.getMessage());
            return false;
        }
    }

    private void ensureClassGroup(String groupName) {
        Group group = api.getGroupManager().getGroup(groupName);
        if (group == null) {
            group = api.getGroupManager().createAndLoadGroup(groupName).join();
        }

        int requiredWeight = 15;
        for (PlayerClass playerClass : PlayerClass.values()) {
            String otherGroupName = "class_" + playerClass.name().toLowerCase(java.util.Locale.ROOT);
            if (groupName.equalsIgnoreCase(otherGroupName)) {
                continue;
            }
            Group existing = api.getGroupManager().getGroup(otherGroupName);
            if (existing != null && existing.getWeight().isPresent()) {
                requiredWeight = Math.max(requiredWeight, existing.getWeight().getAsInt());
            }
        }

        if (group.getWeight().isEmpty() || group.getWeight().getAsInt() < requiredWeight) {
            for (WeightNode node : group.getNodes(NodeType.WEIGHT)) {
                group.data().remove(node);
            }
            group.data().add(WeightNode.builder(requiredWeight).build());
            api.getGroupManager().saveGroup(group).join();
        }
    }

    private static boolean isClassGroup(String groupName) {
        return groupName != null && groupName.toLowerCase(java.util.Locale.ROOT).startsWith("class_");
    }

    private void restoreClassGroups(User user, List<InheritanceNode> previousClassNodes, String previousPrimary) {
        try {
            for (InheritanceNode node : user.getNodes(NodeType.INHERITANCE)) {
                if (isClassGroup(node.getGroupName())) {
                    user.data().remove(node);
                }
            }
            for (InheritanceNode node : previousClassNodes) {
                user.data().add(node);
            }
            if (previousPrimary != null && !previousPrimary.isBlank()) {
                user.setPrimaryGroup(previousPrimary);
            }
            api.getUserManager().saveUser(user).join();
            provider.invalidate(user.getUniqueId());
        } catch (Exception exception) {
            plugin.getLogger()
                    .severe("Не удалось откатить class-группы игрока " + user.getUniqueId() + ": "
                            + exception.getMessage());
        }
    }

    /**
     * Пересчёт данных LP: кэш класса инвалидируется всегда. Только авторитетное
     * состояние сравнивается с durable baseline; class-scoped cleanup выполняется
     * на главном потоке, а новый baseline фиксируется после успешного reconcile.
     */
    private void onRecalculate(UserDataRecalculateEvent event) {
        UUID uuid = event.getUser().getUniqueId();
        ClassGroupResolver.Resolution resolution = resolveUser(event.getUser());
        if (resolution.status() == ClassGroupResolver.Status.CONFLICT) {
            if (conflictWarnings.add(uuid)) {
                plugin.getLogger()
                        .warning("Конфликт class-групп LuckPerms у "
                                + uuid
                                + ": "
                                + resolution.classGroups()
                                + "; класс не назначен, baseline сохранён, очистка пропущена.");
            }
            provider.invalidate(uuid);
            return;
        }
        if (!resolution.authoritative()) {
            provider.invalidate(uuid);
            return;
        }
        conflictWarnings.remove(uuid);
        provider.invalidate(uuid);

        plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (!plugin.isEnabled()) {
                return;
            }
            Player online = plugin.getServer().getPlayer(uuid);
            CompletableFuture<Boolean> cleanup = prepareClassReconciliation(uuid, resolution);
            if (online == null || plugin.getSpec2Service() == null) {
                // Offline cleanup may persist the resource reset marker, but the
                // baseline stays old until Spec2 can reconcile on the next join.
                abortClassReconciliation(uuid, resolution, cleanup);
                return;
            }
            try {
                plugin.getSpec2Service().reconcile(uuid);
            } catch (RuntimeException exception) {
                plugin.getLogger()
                        .log(
                                java.util.logging.Level.SEVERE,
                                "Не удалось согласовать специализацию после смены class-группы " + uuid,
                                exception);
                abortClassReconciliation(uuid, resolution, cleanup);
                return;
            }
            completeClassReconciliation(uuid, resolution, cleanup);
        });
    }

    /**
     * Сравнивает только два авторитетных наблюдения. При CONFLICT/недоступном
     * хранилище baseline не меняется и разрушительная очистка не запускается.
     */
    public CompletableFuture<Boolean> prepareClassReconciliation(UUID uuid, ClassGroupResolver.Resolution resolution) {
        if (uuid == null || resolution == null || !baselineStorage.isAvailable() || !resolution.authoritative()) {
            return CompletableFuture.completedFuture(false);
        }

        PlayerClass previous = baselineStorage.get(uuid);
        ClassTransitionPolicy.Decision decision =
                ClassTransitionPolicy.decide(baselineStorage.isAvailable(), previous, resolution);
        if (decision == ClassTransitionPolicy.Decision.SKIP) {
            return CompletableFuture.completedFuture(false);
        }

        ReconciliationAttempt existing = activeReconciliations.get(uuid);
        if (existing != null) {
            if (existing.status() == resolution.status() && existing.targetClass() == resolution.playerClass()) {
                return existing.cleanup();
            }
            queuedReconciliations.put(uuid, resolution);
            return CompletableFuture.completedFuture(false);
        }

        CompletableFuture<Boolean> cleanup = new CompletableFuture<>();
        ReconciliationAttempt attempt =
                new ReconciliationAttempt(resolution.status(), resolution.playerClass(), cleanup);
        ReconciliationAttempt raced = activeReconciliations.putIfAbsent(uuid, attempt);
        if (raced != null) {
            if (raced.status() == resolution.status() && raced.targetClass() == resolution.playerClass()) {
                return raced.cleanup();
            }
            queuedReconciliations.put(uuid, resolution);
            return CompletableFuture.completedFuture(false);
        }

        if (decision != ClassTransitionPolicy.Decision.CLEANUP) {
            cleanup.complete(true);
            return cleanup;
        }

        try {
            if (plugin.getInstallations() != null) {
                plugin.getInstallations().removeAllOf(uuid);
            }
            if (plugin.getAttributes() != null) {
                plugin.getAttributes().clear(uuid);
                plugin.getAttributes().invalidate(uuid);
            }
            if (plugin.getResists() != null) {
                plugin.getResists().clear(uuid);
            }
            if (plugin.getPassives() != null) {
                plugin.getPassives().clear(uuid);
            }

            if (resourceService == null) {
                cleanup.complete(false);
                return cleanup;
            }
            Player online = plugin.getServer().getPlayer(uuid);
            CompletableFuture<Boolean> persisted = online != null
                    ? resourceService.clearAndPersist(uuid)
                    : resourceService.markResetOnJoinAndPersist(uuid);
            persisted.whenComplete(
                    (successful, error) -> cleanup.complete(error == null && Boolean.TRUE.equals(successful)));
            return cleanup;
        } catch (RuntimeException exception) {
            plugin.getLogger()
                    .log(
                            java.util.logging.Level.SEVERE,
                            "Не удалось безопасно очистить class-scoped состояние игрока " + uuid,
                            exception);
            cleanup.complete(false);
            return cleanup;
        }
    }

    /** Фиксирует baseline только после успешной очистки и reconcile Spec2. */
    public CompletableFuture<Boolean> completeClassReconciliation(
            UUID uuid, ClassGroupResolver.Resolution resolution, CompletableFuture<Boolean> cleanupCompletion) {
        if (uuid == null
                || resolution == null
                || cleanupCompletion == null
                || !baselineStorage.isAvailable()
                || !resolution.authoritative()) {
            return CompletableFuture.completedFuture(false);
        }
        ReconciliationAttempt attempt = activeReconciliations.get(uuid);
        if (attempt == null
                || attempt.status() != resolution.status()
                || attempt.targetClass() != resolution.playerClass()
                || attempt.cleanup() != cleanupCompletion) {
            return CompletableFuture.completedFuture(false);
        }
        return cleanupCompletion
                .thenCompose(successful -> {
                    if (!Boolean.TRUE.equals(successful)) {
                        return CompletableFuture.completedFuture(false);
                    }
                    PlayerClass current = resolution.playerClass();
                    return current == null ? baselineStorage.remove(uuid) : baselineStorage.record(uuid, current);
                })
                .whenComplete((saved, error) -> {
                    activeReconciliations.remove(uuid, attempt);
                    if (error != null || !Boolean.TRUE.equals(saved)) {
                        plugin.getLogger()
                                .warning("ClassBaselineStorage: baseline игрока " + uuid
                                        + " не подтверждён; при следующем входе переход будет проверен повторно");
                    }
                    ClassGroupResolver.Resolution queued = queuedReconciliations.remove(uuid);
                    if (queued != null) {
                        scheduleQueuedReconciliation(uuid, queued);
                    }
                });
    }

    /** Снимает незавершённую попытку, если Spec2 reconciliation завершился исключением. */
    public void abortClassReconciliation(
            UUID uuid, ClassGroupResolver.Resolution resolution, CompletableFuture<Boolean> cleanup) {
        if (uuid == null || resolution == null || cleanup == null) {
            return;
        }
        ReconciliationAttempt attempt = activeReconciliations.get(uuid);
        if (attempt == null
                || attempt.status() != resolution.status()
                || attempt.targetClass() != resolution.playerClass()
                || attempt.cleanup() != cleanup) {
            return;
        }
        activeReconciliations.remove(uuid, attempt);
        ClassGroupResolver.Resolution queued = queuedReconciliations.remove(uuid);
        if (queued != null) {
            scheduleQueuedReconciliation(uuid, queued);
        }
    }

    /** Выполняет отложенное последнее наблюдение после завершения текущего UUID-перехода. */
    private void scheduleQueuedReconciliation(UUID uuid, ClassGroupResolver.Resolution resolution) {
        try {
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (!plugin.isEnabled()) {
                    return;
                }
                Player online = plugin.getServer().getPlayer(uuid);
                CompletableFuture<Boolean> cleanup = prepareClassReconciliation(uuid, resolution);
                if (online == null || plugin.getSpec2Service() == null) {
                    // Keep the durable baseline unchanged until an online Spec2 reconcile succeeds.
                    abortClassReconciliation(uuid, resolution, cleanup);
                    return;
                }
                try {
                    plugin.getSpec2Service().reconcile(uuid);
                    completeClassReconciliation(uuid, resolution, cleanup);
                } catch (RuntimeException exception) {
                    plugin.getLogger()
                            .log(
                                    java.util.logging.Level.SEVERE,
                                    "Не удалось повторно согласовать class transition для " + uuid,
                                    exception);
                    abortClassReconciliation(uuid, resolution, cleanup);
                }
            });
        } catch (RuntimeException exception) {
            plugin.getLogger()
                    .log(
                            java.util.logging.Level.WARNING,
                            "Не удалось поставить повторную class reconciliation в очередь для " + uuid,
                            exception);
        }
    }

    /**
     * Сбрасывает только диагностическое состояние сессии. Последний известный
     * класс сохраняется между выходами: LP может пересчитать оффлайн-пользователя,
     * и тогда смена класса должна пройти через тот же cleanup, что и онлайн-смена.
     */
    public CompletableFuture<Boolean> saveClassBaselineIfDirty() {
        return baselineStorage.saveIfDirty();
    }

    public void forget(UUID uuid) {
        conflictWarnings.remove(uuid);
    }

    /** Отписка от EventBus (onDisable плагина). */
    public void unsubscribe() {
        if (subscription != null) {
            subscription.close();
        }
        conflictWarnings.clear();
        queuedReconciliations.clear();
        activeReconciliations.clear();
    }
}
