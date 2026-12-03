// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.combat;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Bukkit-independent bounded insertion-order budget for temporary damage indicators. */
final class DamageIndicatorBudget {
    private final Map<Long, UUID> entries = new LinkedHashMap<>();

    /**
     * Registers one indicator and returns the oldest IDs evicted to satisfy both limits.
     * The new ID is retained after eviction.
     */
    List<Long> register(long id, UUID targetId, int maxActive, int maxPerTarget) {
        if (id < 0 || targetId == null || maxActive < 1 || maxPerTarget < 1) {
            throw new IllegalArgumentException("Invalid damage indicator budget entry or limits");
        }
        if (entries.containsKey(id)) {
            throw new IllegalArgumentException("Duplicate damage indicator ID: " + id);
        }

        List<Long> evicted = new ArrayList<>();
        while (countFor(targetId) >= maxPerTarget) {
            evictOldestForTarget(targetId, evicted);
        }
        while (entries.size() >= maxActive) {
            Long oldest = entries.keySet().iterator().next();
            entries.remove(oldest);
            evicted.add(oldest);
        }
        entries.put(id, targetId);
        return List.copyOf(evicted);
    }

    void remove(long id) {
        entries.remove(id);
    }

    int countFor(UUID targetId) {
        int count = 0;
        for (UUID current : entries.values()) {
            if (current.equals(targetId)) {
                count++;
            }
        }
        return count;
    }

    int size() {
        return entries.size();
    }

    void clear() {
        entries.clear();
    }

    private void evictOldestForTarget(UUID targetId, List<Long> evicted) {
        var iterator = entries.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<Long, UUID> entry = iterator.next();
            if (entry.getValue().equals(targetId)) {
                evicted.add(entry.getKey());
                iterator.remove();
                return;
            }
        }
        throw new IllegalStateException("Target count is inconsistent with budget entries");
    }
}
