// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.spec.model;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 1.14.0: дерево специализации Спека 2.0 — узлы, ряды, ёмкость, пререквизиты.
 * Record имеет ДВЕ компоненты (id, nodes): именно так конструируют деревья
 * файлы spec/registry/trees/*Trees.java. Ёмкость и имя — вычисляемые методы:
 * capacity() = сумма maxRank узлов (инвариант P0-4: ≥ spec2.tree-capacity-min
 * и > бюджета 46, чек 23/93 selftest).
 *
 * 1.14.8-fix (Волна 6.1, P0-6B): prereqsMet и isReachable учитывают стоп-лист
 * spec2.disabled-nodes: отключённый пререквизит считается выполненным
 * («вырезан из дерева»). Без этого включённые узлы, чьи пререквизиты попали
 * в стоп-лист, становились недостижимы — регрессия 1.14.8 блокировала
 * 25 узлов, включая 6 ультов (bm_bestial_wrath, su_shadow_blades,
 * sv_serpent_sting, as_deathmark, fury_bladestorm, guard_last_stand).
 *
 * Редакция заменяет 1/5-fix волны 6.1: восстановлена двухкомпонентная форма
 * record'а (конструктор (String, List) для *Trees.java), capacity() снова
 * вычисляемый метод, а не компонента.
 *
 * 1.15.6 (Волна 6 часть 2, аудит 2.6-95): isReachable с visited-множеством.
 * Раньше рекурсивный обход пререквизитов мог зациклиться при циклических prereq
 * (A требует B, B требует A) — StackOverflowError. Теперь каждый посещённый
 * узел добавляется в visited; повторный визит возвращает false (недостижимо).
 */
public record Spec2Tree(String id, List<Spec2Node> nodes) {
    public Spec2Tree {
        nodes = List.copyOf(nodes);
    }

    @Override
    public List<Spec2Node> nodes() {
        return List.copyOf(nodes);
    }

    /** Узел по id или null. */
    public Spec2Node find(String nodeId) {
        if (nodeId == null) {
            return null;
        }
        for (Spec2Node n : nodes) {
            if (nodeId.equals(n.id())) {
                return n;
            }
        }
        return null;
    }

    /**
     * Ёмкость дерева = сумма maxRank всех узлов (P0-4: ≥ tree-capacity-min,
     * строго больше бюджета очков 46 — закрыть дерево целиком нельзя).
     */
    public int capacity() {
        int sum = 0;
        for (Spec2Node n : nodes) {
            sum += n.maxRank();
        }
        return sum;
    }

    /** Отображаемое имя дерева: в текущей модели совпадает с id (arms, fury, …). */
    public String displayName() {
        return id;
    }

    /** Сумма рангов по узлам этого дерева (неизвестные id игнорируются). */
    public int spentInTree(Map<String, Integer> ranks) {
        int sum = 0;
        for (Spec2Node n : nodes) {
            sum += ranks.getOrDefault(n.id(), 0);
        }
        return sum;
    }

    /**
     * Проверяет, полностью ли прокачан узел типа ultimate в этом дереве.
     * Открытие шестого ряда само по себе не считается изучением ульты.
     */
    public boolean hasPurchasedUltimate(Map<String, Integer> ranks) {
        return hasPurchasedUltimate(ranks, Set.of());
    }

    /** Стоп-лист учитывается: заблокированный узел не может открыть вторичные деревья. */
    public boolean hasPurchasedUltimate(Map<String, Integer> ranks, Set<String> disabledNodes) {
        if (ranks == null || ranks.isEmpty()) {
            return false;
        }
        Set<String> disabled = disabledNodes == null ? Set.of() : disabledNodes;
        for (Spec2Node node : nodes) {
            if (node.isUltimate()
                    && !disabled.contains(node.id())
                    && ranks.getOrDefault(node.id(), 0) >= node.maxRank()) {
                return true;
            }
        }
        return false;
    }

    /**
     * 1.14.8-fix (P0-6B): пререквизиты узла выполнены?
     * Пререквизит из стоп-листа (disabledNodes) считается выполненным —
     * он вырезан из дерева, а не «не куплен».
     *
     * @param disabledNodes узлы spec2.disabled-nodes; null/пусто → ничто не отключено
     */
    public boolean prereqsMet(Spec2Node node, Map<String, Integer> ranks, Set<String> disabledNodes) {
        if (node == null) {
            return false;
        }
        for (Map.Entry<String, Integer> e : node.prereqs().entrySet()) {
            if (disabledNodes != null && disabledNodes.contains(e.getKey())) {
                continue; // отключённый пререквизит = выполнен
            }
            if (ranks.getOrDefault(e.getKey(), 0) < e.getValue()) {
                return false;
            }
        }
        return true;
    }

    /**
     * @deprecated используй {@link #prereqsMet(Spec2Node, Map, Set)} со стоп-листом;
     *             оверлод оставлен для внешних вызовов (BalanceSimulator и др.).
     */
    @Deprecated
    public boolean prereqsMet(Spec2Node node, Map<String, Integer> ranks) {
        return prereqsMet(node, ranks, null);
    }

    /**
     * Можно ли купить ранг узла сейчас: не макс-ранг, ряд открыт по очкам дерева,
     * пререквизиты выполнены, есть свободное очко.
     * Принадлежность узла стоп-листу проверяет вызывающий (Spec2Service.purchase).
     *
     * @param disabledNodes стоп-лист для учёта пререквизитов; null → ничто не отключено
     */
    public boolean canBuy(Spec2Node node, Map<String, Integer> ranks, int availablePoints, Set<String> disabledNodes) {
        if (node == null) {
            return false;
        }
        if (ranks.getOrDefault(node.id(), 0) >= node.maxRank()) {
            return false;
        }
        if (!Spec2Points.rowUnlocked(node.row(), spentInTree(ranks))) {
            return false;
        }
        if (!prereqsMet(node, ranks, disabledNodes)) {
            return false;
        }
        return availablePoints >= 1;
    }

    /**
     * @deprecated используй {@link #canBuy(Spec2Node, Map, int, Set)} со стоп-листом.
     */
    @Deprecated
    public boolean canBuy(Spec2Node node, Map<String, Integer> ranks, int availablePoints) {
        return canBuy(node, ranks, availablePoints, null);
    }

    /**
     * 1.14.8-fix (P0-6B): достижим ли включённый узел при текущем стоп-листе.
     * 1.15.6 (2.6-95): защита от циклов в графе пререквизитов.
     * Повторное использование общего предка в разных ветвях DAG не считается циклом.
     */
    public boolean isReachable(String nodeId, Set<String> disabledNodes) {
        return isReachable(nodeId, disabledNodes, new HashSet<>(), new HashMap<>());
    }

    /**
     * Проверяет достижимость с отдельным набором текущего пути и мемоизацией результатов.
     *
     * @param nodeId        id узла для проверки
     * @param disabledNodes стоп-лист; null → ничто не отключено
     * @param visiting      узлы текущего рекурсивного пути (обнаружение циклов)
     * @param memo          уже вычисленные результаты для повторных ветвей DAG
     */
    private boolean isReachable(
            String nodeId, Set<String> disabledNodes, Set<String> visiting, Map<String, Boolean> memo) {
        if (nodeId == null || (disabledNodes != null && disabledNodes.contains(nodeId))) {
            return false;
        }
        Boolean cached = memo.get(nodeId);
        if (cached != null) {
            return cached;
        }
        if (!visiting.add(nodeId)) {
            return false;
        }

        boolean reachable = false;
        try {
            Spec2Node node = find(nodeId);
            if (node != null) {
                reachable = true;
                for (String prereqId : node.prereqs().keySet()) {
                    if (disabledNodes != null && disabledNodes.contains(prereqId)) {
                        continue; // отключённый пререквизит = выполнен
                    }
                    if (!isReachable(prereqId, disabledNodes, visiting, memo)) {
                        reachable = false;
                        break;
                    }
                }
            }
        } finally {
            visiting.remove(nodeId);
        }

        memo.put(nodeId, reachable);
        return reachable;
    }
}
