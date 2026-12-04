// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.gui.book;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;

import dev.raskol.classes.RaskolClasses;
import dev.raskol.classes.gui.ClassBook;
import dev.raskol.classes.spec.Spec;
import dev.raskol.classes.spec.model.Spec2Node;
import dev.raskol.classes.spec.model.Spec2Points;
import dev.raskol.classes.spec.model.Spec2Tree;
import dev.raskol.classes.spec.registry.Spec2Registry;
import dev.raskol.classes.spec.service.Spec2Service;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

/**
 * 1.14.0 (Б3): вкладка «Деревья путей» на Spec2.
 * 1.14.0-fix (ряды): пагинация по рядам. Ромб BookSlots.TALENT_NODE_SLOTS (9 слотов)
 *   не вмещает 6-рядное дерево, поэтому показываем ОДИН ряд за раз горизонтальной
 *   линией ROW_LINE_SLOTS (до 9 узлов), листаем ◀ ▶ (SLOT_ROW_PREV/NEXT). Инфо (22)
 *   — сводка ряда + прогресс 6 рядов + общий бюджет очков. Сброс (44) без изменений.
 *   ЛКМ по узлу = +1 ранг; узел открыт при ряд-гейте + ранговых пререквизитах.
 * 1.14.1 (Волна 1): добавлен переключатель спек (main + 2 secondary), ROW_LINE_SLOTS
 *   расширен до 9 слотов для покрытия всех узлов ряда.
 * 1.14.4 (Волна 4, П7): респец узла через ПКМ (взвод 30 с → подтверждение).
 * 1.14.7 (Спринт 2, P1-3): purgeOfflineSessions() чистит сессионные данные рядов/узлов.
 *   NODE_RESET_ARM/RESET_ARM для оффлайн-игроков на каждом render.
 * 1.14.7 (Спринт 2, P0-6B): узлы из spec2.disabled-nodes рендерятся серыми с lore
 *   «в разработке», клик возвращает NODE_DISABLED без траты очков.
 * 1.14.7 (Спринт 4, P1-3): clearSession(UUID) — точечная чистка на PlayerQuitEvent
 *   (вызывается из RaskolClasses.onQuit); purge-on-render остаётся как страховка.
 * 1.14.7 (Спринт 4, P1-4): гейты рядов читаются через Spec2Points.rowGate(row)
 *   (аксессор immutable-снимка), deprecated-поля больше не используются.
 * 1.14.7 (Спринт 4, P1-5): сообщение HAS_DEPENDENTS в switch результата респеца.
 * 1.14.8-fix (Спринт 6, Волна 6.1):
 *   P0-6B — отрисовка пререквизитов учитывает стоп-лист (отключённый пререквизит
 *   подсвечен как выполненный), иначе включённые узлы выглядели закрытыми;
 *   P0-7B — цена респеца в lore считается по UUID просматривающего игрока,
 *   а не по первому онлайн (раньше подсказка врала при втором игроке на сервере).
 *
 * 1.15.8 (Волна 8e, аудит 2.12-16): терминология синхронизирована со spec2-контрактом:
 *   «ранг»/«узел»/«дерево» вместо legacy «talent point»/«talent cost»; стоимость
 *   1 очко за ранг (spec2.points-per-level=1); сообщения о гейтах рядов читаются
 *   из spec2.row-gates через Spec2Points.rowGate(row).
 */
public final class TalentsTab implements BookTabView {

    private static final Map<UUID, Long> RESET_ARM = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> RESET_ALL_ARM = new ConcurrentHashMap<>();
    /** Просматриваемое дерево per-player; выбор дерева не меняет основную специализацию. */
    private static final Map<UUID, String> VIEW_SPEC = new ConcurrentHashMap<>();
    /** 1.14.0-fix (ряды): просматриваемый ряд per-player (1..6). */
    private static final Map<UUID, Integer> VIEW_ROW = new ConcurrentHashMap<>();
    /** 1.14.4 (П7): взвод респеца конкретного узла. Значение = "treeId:nodeId:timestamp". */
    private static final Map<UUID, String> NODE_RESET_ARM = new ConcurrentHashMap<>();

    private static final long NODE_RESET_ARM_MILLIS = 30_000L;

    private static final int ROW_COUNT = 6;
    private static final int SPEC_COUNT = 3;

    @Override
    public ClassBook.Tab id() {
        return ClassBook.Tab.TALENTS;
    }

    /**
     * 1.14.7 (Sprint 4, P1-3): точечная чистка сессионного состояния игрока.
     * Вызывается из RaskolClasses.onQuit; идемпотентна и потокобезопасна.
     */
    public static void clearSession(UUID uuid) {
        if (uuid == null) {
            return;
        }
        VIEW_ROW.remove(uuid);
        VIEW_SPEC.remove(uuid);
        NODE_RESET_ARM.remove(uuid);
        RESET_ARM.remove(uuid);
        RESET_ALL_ARM.remove(uuid);
    }

    /** Изменяет только дерево просмотра; основная специализация хранится отдельно в Spec2Storage. */
    static void selectView(UUID uuid, String treeId) {
        if (uuid == null || treeId == null) {
            return;
        }
        VIEW_SPEC.put(uuid, treeId);
        VIEW_ROW.put(uuid, 1);
        NODE_RESET_ARM.remove(uuid);
        RESET_ARM.remove(uuid);
        RESET_ALL_ARM.remove(uuid);
    }

    /** Возвращает выбранное дерево просмотра или безопасно откатывается к основной специализации. */
    static String resolveViewSpec(UUID uuid, String mainSpec, List<String> classTreeIds) {
        String requested = VIEW_SPEC.get(uuid);
        if (requested == null || !classTreeIds.contains(requested)) {
            requested = mainSpec;
        }
        VIEW_SPEC.put(uuid, requested);
        return requested;
    }

    /** Сбрасывает временный выбор дерева после смены основной специализации. */
    static void resetView(UUID uuid) {
        if (uuid == null) {
            return;
        }
        VIEW_SPEC.remove(uuid);
        VIEW_ROW.put(uuid, 1);
        NODE_RESET_ARM.remove(uuid);
        RESET_ARM.remove(uuid);
        RESET_ALL_ARM.remove(uuid);
    }

    /** 1.14.7 (P1-3): чистка сессионных карт для оффлайн-игроков (страховка render). */
    private static void purgeOfflineSessions() {
        VIEW_ROW.keySet().removeIf(id -> Bukkit.getPlayer(id) == null);
        VIEW_SPEC.keySet().removeIf(id -> Bukkit.getPlayer(id) == null);
        NODE_RESET_ARM.keySet().removeIf(id -> Bukkit.getPlayer(id) == null);
        RESET_ARM.keySet().removeIf(id -> Bukkit.getPlayer(id) == null);
        RESET_ALL_ARM.keySet().removeIf(id -> Bukkit.getPlayer(id) == null);
    }

    /** Узлы одного ряда, отсортированные по колонке (детерминированно для render/click). */
    private static List<Spec2Node> rowNodes(Spec2Tree tree, int row) {
        List<Spec2Node> list = new ArrayList<>();
        for (Spec2Node n : tree.nodes()) {
            if (n.row() == row) {
                list.add(n);
            }
        }
        list.sort(Comparator.comparingInt(Spec2Node::row).thenComparingInt(Spec2Node::col));
        return list;
    }

    private static int clampRow(int row) {
        return Math.max(1, Math.min(ROW_COUNT, row));
    }

    @Override
    public void render(RenderCtx ctx) {
        purgeOfflineSessions(); // 1.14.7 (P1-3)
        RaskolClasses plugin = ctx.plugin();
        Player player = ctx.player();
        UUID uuid = player.getUniqueId();
        Spec2Service svc = plugin.getSpec2Service();
        String main = svc.mainSpec(uuid);
        if (main == null) {
            ctx.inv()
                    .setItem(
                            BookSlots.SLOT_TALENT_INFO,
                            BookItems.infoItem(
                                    Material.BARRIER,
                                    "Деревья путей недоступны",
                                    List.of(
                                            "Сначала выбери основную спеку",
                                            "во вкладке «Специализации» (уровень 15+)")));
            return;
        }

        // Все три дерева остаются видимыми. Выбор здесь меняет только просмотр,
        // но не основную специализацию и не активный набор способностей.
        List<String> allSpecs = svc.classTreeIds(uuid);
        if (allSpecs.isEmpty() || !allSpecs.contains(main)) {
            ctx.inv()
                    .setItem(
                            BookSlots.SLOT_TALENT_INFO,
                            BookItems.infoItem(
                                    Material.BARRIER,
                                    "Деревья специализаций недоступны",
                                    List.of("Проверь выбранный класс и основную специализацию")));
            return;
        }
        final String currentSpec = resolveViewSpec(uuid, main, allSpecs);
        int specIdx = allSpecs.indexOf(currentSpec);
        boolean secondaryUnlocked = svc.secondaryTreesUnlocked(uuid);
        boolean secondaryLocked = !currentSpec.equals(main) && !secondaryUnlocked;
        Spec currentDefinition = Spec.fromId(currentSpec);
        String currentSpecName = currentDefinition == null ? currentSpec : currentDefinition.displayName();

        Spec2Tree tree = Spec2Registry.treeOf(currentSpec);
        if (tree == null) {
            ctx.inv()
                    .setItem(
                            BookSlots.SLOT_TALENT_INFO,
                            BookItems.infoItem(
                                    Material.BARRIER,
                                    "Дерево пока не добавлено",
                                    List.of("Контент появится в батчах 1.14.4–1.14.7")));
            return;
        }

        int available = svc.availablePoints(uuid);
        int earned = svc.earnedPoints(uuid);
        int spent = svc.spentGlobal(uuid);
        Map<String, Integer> ranks = svc.storage().getRanks(uuid, currentSpec);
        int inTree = tree.spentInTree(ranks);
        int row = clampRow(VIEW_ROW.getOrDefault(uuid, 1));
        VIEW_ROW.put(uuid, row);
        // 1.14.8-fix (Волна 6.1): стоп-лист одним снимком на весь render
        Set<String> disabledIds = svc.disabledSet();

        // --- инфо текущего ряда + прогресс 6 рядов + бюджет ---
        int gate = Spec2Points.rowGate(row); // 1.14.7 (P1-4): аксессор снимка
        boolean rowOpen = inTree >= gate;
        List<Spec2Node> nodes = rowNodes(tree, row);

        // 1.14.0-fix (компиляция): мутабельные аккумуляторы НЕ попадают в лямбду;
        // в лямбду передаём финальные копии ownedInRow / maxInRow.
        int ownedAcc = 0;
        int maxAcc = 0;
        for (Spec2Node n : nodes) {
            maxAcc += n.maxRank();
            ownedAcc += Math.min(n.maxRank(), ranks.getOrDefault(n.id(), 0));
        }
        final int ownedInRow = ownedAcc;
        final int maxInRow = maxAcc;

        ItemStack info = new ItemStack(Material.EXPERIENCE_BOTTLE);
        info.editMeta(meta -> {
            meta.displayName(Component.text("Дерево: " + currentSpecName, NamedTextColor.GOLD));
            List<Component> lore = new ArrayList<>();
            lore.add(Component.empty());
            lore.add(Component.text(
                            "Ряд " + row + " из " + ROW_COUNT + (row == ROW_COUNT ? " (ульт)" : ""),
                            row == ROW_COUNT ? NamedTextColor.LIGHT_PURPLE : NamedTextColor.AQUA)
                    .append(Component.text(
                            rowOpen ? "  ✔ открыт" : "  🔒 закрыт",
                            rowOpen ? NamedTextColor.GREEN : NamedTextColor.RED)));
            lore.add(Component.text(
                    "Гейт ряда: " + gate + " очков в дереве (сейчас " + inTree
                            + (rowOpen ? "" : ", нужно ещё " + (gate - inTree)) + ")",
                    NamedTextColor.GRAY));
            lore.add(Component.text(
                    "Узлов в ряду: " + nodes.size() + " · прокачано " + ownedInRow + "/" + maxInRow,
                    NamedTextColor.DARK_GRAY));
            lore.add(Component.empty());
            lore.add(Component.text("Очков доступно: ", NamedTextColor.GRAY)
                    .append(Component.text(String.valueOf(available), NamedTextColor.WHITE)));
            lore.add(Component.text("Потрачено: ", NamedTextColor.GRAY)
                    .append(Component.text(String.valueOf(spent), NamedTextColor.WHITE))
                    .append(Component.text(" · заработано: ", NamedTextColor.GRAY))
                    .append(Component.text(String.valueOf(earned), NamedTextColor.WHITE)));
            lore.add(Component.text("В этом дереве: ", NamedTextColor.GRAY)
                    .append(Component.text(String.valueOf(inTree), NamedTextColor.AQUA)));
            lore.add(Component.empty());
            lore.add(Component.text("Ряды: ", NamedTextColor.YELLOW).append(rowProgress(tree, ranks)));
            lore.add(Component.empty());
            lore.add(Component.text("◀ ▶ — листать ряды", NamedTextColor.DARK_GRAY));
            lore.add(Component.text("ЛКМ по узлу — купить ранг (1 очко)", NamedTextColor.DARK_GRAY));
            lore.add(Component.text("ПКМ по купленному узлу — респец (×2, 30 с)", NamedTextColor.DARK_GRAY));
            meta.lore(lore);
            meta.addEnchant(Enchantment.LURE, 1, true);
            meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
        });
        ctx.inv().setItem(BookSlots.SLOT_TALENT_INFO, info);

        // --- селектор спек ---
        for (int i = 0; i < SPEC_COUNT; i++) {
            int slot = BookSlots.SPEC_SLOTS[i];
            if (i < allSpecs.size()) {
                String spec = allSpecs.get(i);
                boolean isMain = spec.equals(main);
                boolean isCurrent = i == specIdx;
                ctx.inv().setItem(slot, specSelectorItem(spec, isMain, isCurrent, secondaryUnlocked));
            } else {
                ctx.inv().setItem(slot, new ItemStack(Material.AIR));
            }
        }

        // --- навигация рядов ---
        ctx.inv()
                .setItem(
                        BookSlots.SLOT_ROW_PREV,
                        navItem(Material.ARROW, row > 1 ? "◀ Ряд " + (row - 1) : "◀", row > 1));
        ctx.inv()
                .setItem(
                        BookSlots.SLOT_ROW_NEXT,
                        navItem(Material.ARROW, row < ROW_COUNT ? "Ряд " + (row + 1) + " ▶" : "▶", row < ROW_COUNT));

        // --- линия узлов текущего ряда ---
        String armedKey = armedKey(uuid);

        int limit = Math.min(nodes.size(), BookSlots.ROW_LINE_SLOTS.length);
        for (int i = 0; i < limit; i++) {
            Spec2Node n = nodes.get(i);
            boolean isArmed = n.id().equals(armedKey);
            ctx.inv()
                    .setItem(
                            BookSlots.ROW_LINE_SLOTS[i],
                            nodeItem(
                                    plugin,
                                    currentSpec,
                                    tree,
                                    n,
                                    ranks,
                                    available,
                                    inTree,
                                    isArmed,
                                    uuid,
                                    disabledIds,
                                    secondaryLocked));
        }

        // --- сброс дерева ---
        ItemStack reset = new ItemStack(Material.END_CRYSTAL);
        reset.editMeta(meta -> {
            meta.displayName(Component.text("Сброс дерева", NamedTextColor.LIGHT_PURPLE));
            List<Component> lore = new ArrayList<>();
            lore.add(Component.empty());
            lore.add(Component.text("Цена: ", NamedTextColor.GRAY)
                    .append(Component.text(
                            plugin.getConfig().getInt("spec2.respec-base-cost", 250)
                                    + " + " + plugin.getConfig().getInt("spec2.respec-per-level", 10)
                                    + "×потрачено в дереве",
                            NamedTextColor.RED))
                    .append(Component.text(" монет", NamedTextColor.GRAY)));
            lore.add(Component.text("Очки возвращаются в общий пул", NamedTextColor.GRAY));
            lore.add(Component.empty());
            lore.add(Component.text("ПКМ №1 — взвести · ПКМ №2 (30 с) — сбросить", NamedTextColor.YELLOW));
            meta.lore(lore);
        });
        ctx.inv().setItem(BookSlots.SLOT_TALENT_RESET, reset);

        int resetAllSpent = svc.spentGlobal(uuid);
        int resetAllBaseCost = plugin.getConfig().getInt("spec2.respec-base-cost", 250);
        int resetAllPerPointCost = plugin.getConfig().getInt("spec2.respec-per-level", 10);
        int resetAllCost = resetAllSpent <= 0 ? 0 : resetAllBaseCost + resetAllPerPointCost * resetAllSpent;
        ItemStack resetAll = new ItemStack(Material.BARRIER);
        resetAll.editMeta(meta -> {
            meta.displayName(Component.text("Полный сброс талантов", NamedTextColor.RED));
            meta.lore(List.of(
                    Component.empty(),
                    Component.text("Сбрасывает ранги во всех трёх деревьях класса", NamedTextColor.GRAY),
                    Component.text("Основная специализация останется выбранной", NamedTextColor.GRAY),
                    Component.text(
                            resetAllSpent > 0
                                    ? "Стоимость сейчас: " + resetAllCost + " монет"
                                    : "Сейчас нет вложенных очков для сброса",
                            resetAllSpent > 0 ? NamedTextColor.RED : NamedTextColor.GRAY),
                    Component.text(
                            "Формула: " + resetAllBaseCost + " + " + resetAllPerPointCost + "×все потраченные очки",
                            NamedTextColor.GRAY),
                    Component.empty(),
                    Component.text("ПКМ №1 — взвести · ПКМ №2 (30 с) — сбросить", NamedTextColor.YELLOW)));
        });
        ctx.inv().setItem(BookSlots.SLOT_TALENT_RESET_ALL, resetAll);
    }

    /** Извлечь nodeId из armed-ключа uuid, если он активен. */
    private static String armedKey(UUID uuid) {
        String v = NODE_RESET_ARM.get(uuid);
        if (v == null) {
            return null;
        }
        String[] parts = v.split(":", 3);
        if (parts.length < 3) {
            NODE_RESET_ARM.remove(uuid);
            return null;
        }
        long ts;
        try {
            ts = Long.parseLong(parts[2]);
        } catch (NumberFormatException ex) {
            NODE_RESET_ARM.remove(uuid);
            return null;
        }
        if (System.currentTimeMillis() - ts > NODE_RESET_ARM_MILLIS) {
            NODE_RESET_ARM.remove(uuid);
            return null;
        }
        return parts[1];
    }

    /** Построить armed-ключ из treeId + nodeId + now. */
    private static String buildArmedKey(String treeId, String nodeId) {
        return treeId + ":" + nodeId + ":" + System.currentTimeMillis();
    }

    private ItemStack specSelectorItem(String spec, boolean isMain, boolean isCurrent, boolean secondaryUnlocked) {
        ItemStack item = new ItemStack(isMain ? Material.BEACON : Material.NETHER_STAR);
        Spec definition = Spec.fromId(spec);
        String displayName = definition == null ? spec : definition.displayName();
        item.editMeta(meta -> {
            NamedTextColor color = isCurrent ? NamedTextColor.GREEN : NamedTextColor.GRAY;
            String prefix = isMain ? "★ " : "";
            String suffix = isCurrent ? " (просмотр)" : "";
            meta.displayName(Component.text(prefix + displayName + suffix, color));
            List<Component> lore = new ArrayList<>();
            lore.add(Component.text(
                    isMain ? "Основная специализация" : "Вторичная специализация",
                    isMain ? NamedTextColor.GOLD : NamedTextColor.GRAY));
            lore.add(Component.empty());
            lore.add(Component.text(
                    isCurrent ? "✔ Сейчас просматривается" : "ЛКМ — просмотреть дерево",
                    isCurrent ? NamedTextColor.GREEN : NamedTextColor.YELLOW));
            if (!isMain && !secondaryUnlocked) {
                lore.add(Component.text(
                        "Прокачка откроется после полного изучения ульты основной специализации", NamedTextColor.RED));
            } else if (!isMain) {
                lore.add(Component.text("Прокачка разблокирована", NamedTextColor.GREEN));
            }
            meta.lore(lore);
            if (isCurrent) {
                meta.addEnchant(Enchantment.LURE, 1, true);
                meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
            }
        });
        return item;
    }

    /** Компактная строка прогресса рядов: 1✔ 2✔ 3🔒 4· 5· 6★ */
    private static Component rowProgress(Spec2Tree tree, Map<String, Integer> ranks) {
        int inTree = tree.spentInTree(ranks);
        Component acc = Component.empty();
        for (int r = 1; r <= ROW_COUNT; r++) {
            int g = Spec2Points.rowGate(r); // 1.14.7 (P1-4): аксессор снимка
            boolean open = inTree >= g;
            String sym = (r == ROW_COUNT ? "★" : (open ? "✔" : "🔒"));
            NamedTextColor col = r == ROW_COUNT
                    ? (open ? NamedTextColor.LIGHT_PURPLE : NamedTextColor.DARK_GRAY)
                    : (open ? NamedTextColor.GREEN : NamedTextColor.RED);
            if (r > 1) {
                acc = acc.append(Component.text(" ", NamedTextColor.DARK_GRAY));
            }
            acc = acc.append(Component.text(r + sym, col));
        }
        return acc;
    }

    private ItemStack navItem(Material mat, String label, boolean enabled) {
        ItemStack item = new ItemStack(mat);
        item.editMeta(meta -> {
            meta.displayName(Component.text(label, enabled ? NamedTextColor.YELLOW : NamedTextColor.DARK_GRAY));
            List<Component> lore = new ArrayList<>();
            lore.add(
                    enabled
                            ? Component.text("ЛКМ — перейти", NamedTextColor.GRAY)
                            : Component.text("край дерева", NamedTextColor.DARK_GRAY));
            meta.lore(lore);
            if (enabled) {
                meta.addEnchant(Enchantment.LURE, 1, true);
                meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
            }
        });
        return item;
    }

    @Override
    public void onClick(RenderCtx ctx, int slot, boolean left, boolean right) {
        RaskolClasses plugin = ctx.plugin();
        Player player = ctx.player();
        UUID uuid = player.getUniqueId();
        Spec2Service svc = plugin.getSpec2Service();
        String main = svc.mainSpec(uuid);
        if (main == null) {
            return;
        }
        List<String> allSpecs = svc.classTreeIds(uuid);
        if (allSpecs.isEmpty() || !allSpecs.contains(main)) {
            return;
        }

        // Селектор меняет только просматриваемое дерево; mainSpec остаётся неизменным.
        int specSlotIndex = BookSlots.indexOf(BookSlots.SPEC_SLOTS, slot);
        if (left && specSlotIndex >= 0 && specSlotIndex < allSpecs.size()) {
            selectView(uuid, allSpecs.get(specSlotIndex));
            ctx.refresh();
            return;
        }
        // Любое другое действие снимает незавершённое подтверждение сброса.
        if (slot != BookSlots.SLOT_TALENT_RESET) {
            RESET_ARM.remove(uuid);
        }
        if (slot != BookSlots.SLOT_TALENT_RESET_ALL) {
            RESET_ALL_ARM.remove(uuid);
        }
        String requestedSpec = VIEW_SPEC.get(uuid);
        if (requestedSpec == null || !allSpecs.contains(requestedSpec)) {
            requestedSpec = main;
        }
        final String currentSpec = requestedSpec;
        VIEW_SPEC.put(uuid, currentSpec);

        // --- навигация рядов ---
        if (left && (slot == BookSlots.SLOT_ROW_PREV || slot == BookSlots.SLOT_ROW_NEXT)) {
            int cur = clampRow(VIEW_ROW.getOrDefault(uuid, 1));
            int next = slot == BookSlots.SLOT_ROW_PREV ? cur - 1 : cur + 1;
            VIEW_ROW.put(uuid, clampRow(next));
            NODE_RESET_ARM.remove(uuid);
            ctx.refresh();
            return;
        }

        // --- полный сброс всех деревьев класса (ПКМ ×2) ---
        if (slot == BookSlots.SLOT_TALENT_RESET_ALL && right) {
            Long armed = RESET_ALL_ARM.get(uuid);
            long now = System.currentTimeMillis();
            if (armed == null || now - armed > BookSlots.RESET_ARM_MILLIS) {
                RESET_ALL_ARM.put(uuid, now);
                RESET_ARM.remove(uuid);
                NODE_RESET_ARM.remove(uuid);
                player.sendMessage(Component.text(
                        "Полный сброс взведён: ПКМ по барьеру ещё раз в течение 30 с.", NamedTextColor.YELLOW));
            } else {
                RESET_ALL_ARM.remove(uuid);
                int spentBefore = svc.spentGlobal(uuid);
                boolean free = player.hasPermission("raskolclasses.admin");
                Spec2Service.ResetAllResult result = svc.resetAllTrees(player, free);
                player.sendMessage(Component.text(
                        switch (result) {
                            case OK -> "Все деревья сброшены. Возвращено очков: " + spentBefore + ".";
                            case NO_MAIN -> "Основная специализация не выбрана.";
                            case NO_CLASS -> "Текущий класс не определён.";
                            case NO_RANKS -> "В деревьях нет вложенных очков.";
                            case POOR -> "Не хватает монет на полный сброс.";
                            case NO_ECONOMY -> "Экономика недоступна.";
                            case RATE_LIMITED -> "Слишком часто.";
                        },
                        result == Spec2Service.ResetAllResult.OK ? NamedTextColor.GREEN : NamedTextColor.RED));
            }
            ctx.refresh();
            return;
        }

        // --- сброс текущего дерева (ПКМ ×2) ---
        if (slot == BookSlots.SLOT_TALENT_RESET && right) {
            Long armed = RESET_ARM.get(uuid);
            long now = System.currentTimeMillis();
            if (armed == null || now - armed > BookSlots.RESET_ARM_MILLIS) {
                RESET_ARM.put(uuid, now);
                NODE_RESET_ARM.remove(uuid);
                player.sendMessage(Component.text(
                        "Сброс дерева взведён: ПКМ по кристаллу ещё раз в течение 30 с.", NamedTextColor.YELLOW));
            } else {
                RESET_ARM.remove(uuid);
                boolean free = player.hasPermission("raskolclasses.admin");
                Spec2Service.ResetResult result = svc.resetTree(player, currentSpec, free);
                player.sendMessage(Component.text(
                        switch (result) {
                            case OK -> "Дерево сброшено: очки возвращены в общий пул.";
                            case NO_MAIN -> "Основная спека не выбрана.";
                            case WRONG_SPECIALIZATION -> "Это дерево не принадлежит текущему классу.";
                            case TREE_NOT_FOUND -> "Дерево не найдено.";
                            case NO_RANKS -> "В дереве нет рангов.";
                            case POOR -> "Не хватает монет на сброс.";
                            case NO_ECONOMY -> "Экономика недоступна.";
                            case RATE_LIMITED -> "Слишком часто.";
                        },
                        result == Spec2Service.ResetResult.OK ? NamedTextColor.GREEN : NamedTextColor.RED));
            }
            ctx.refresh();
            return;
        }

        int lineIdx = BookSlots.indexOf(BookSlots.ROW_LINE_SLOTS, slot);
        if (lineIdx < 0) {
            return;
        }
        Spec2Tree tree = Spec2Registry.treeOf(currentSpec);
        if (tree == null) {
            return;
        }
        int row = clampRow(VIEW_ROW.getOrDefault(uuid, 1));
        List<Spec2Node> nodes = rowNodes(tree, row); // тот же порядок, что в render
        if (lineIdx >= nodes.size()) {
            return;
        }
        Spec2Node node = nodes.get(lineIdx);

        // 1.14.4 (П7): ПКМ по купленному узлу — респец с взводом
        if (right) {
            Map<String, Integer> ranks = svc.storage().getRanks(uuid, currentSpec);
            int currentRank = ranks.getOrDefault(node.id(), 0);
            if (currentRank <= 0) {
                player.sendMessage(
                        Component.text("«" + node.name() + "» не прокачан — снимать нечего.", NamedTextColor.GRAY));
                ctx.refresh();
                return;
            }
            String armedKey = armedKey(uuid);
            boolean isSameNodeArmed = node.id().equals(armedKey);
            if (!isSameNodeArmed) {
                NODE_RESET_ARM.put(uuid, buildArmedKey(currentSpec, node.id()));
                int cost = svc.nodeResetCost(currentSpec, node.id(), uuid);
                boolean free = player.hasPermission("raskolclasses.admin");
                player.sendMessage(Component.text(
                        "Респец узла «" + node.name() + "» взведён (ранг " + currentRank
                                + "→" + (currentRank - 1) + ", цена: " + cost + " монет"
                                + (free ? ", admin: бесплатно" : "")
                                + "). ПКМ по узлу ещё раз в течение 30 с.",
                        NamedTextColor.YELLOW));
                ctx.refresh();
                return;
            }
            NODE_RESET_ARM.remove(uuid);
            boolean free = player.hasPermission("raskolclasses.admin");
            Spec2Service.NodeResetResult result = svc.resetNode(player, currentSpec, node.id(), free);
            int newRank = svc.storage().getRanks(uuid, currentSpec).getOrDefault(node.id(), 0);
            player.sendMessage(Component.text(
                    switch (result) {
                        case OK ->
                            "«" + node.name() + "» — ранг " + newRank + "/" + node.maxRank()
                                    + ". Очко возвращено в пул.";
                        case NO_MAIN -> "Основная спека не выбрана.";
                        case WRONG_SPECIALIZATION -> "Это дерево не принадлежит текущему классу.";
                        case TREE_NOT_FOUND, NODE_NOT_FOUND -> "Узел не найден.";
                        case NO_RANKS -> "Узел уже 0/× — снимать нечего.";
                        case POOR -> "Не хватает монет на респец.";
                        case NO_ECONOMY -> "Экономика недоступна.";
                        case RATE_LIMITED -> "Слишком часто.";
                        // 1.14.7 (Sprint 4, P1-5): узел нужен другим купленным узлам/гейтам рядов
                        case HAS_DEPENDENTS ->
                            "«" + node.name() + "» нельзя снять: от него зависят"
                                    + " купленные узлы или открытые ряды. Сначала сними зависимые.";
                    },
                    result == Spec2Service.NodeResetResult.OK ? NamedTextColor.GREEN : NamedTextColor.RED));
            ctx.refresh();
            return;
        }

        if (!left) {
            return;
        }

        // ЛКМ по узлу — сброс взвода (если был) + покупка
        NODE_RESET_ARM.remove(uuid);
        Spec2Service.PurchaseResult result = svc.purchase(player, currentSpec, node.id());
        int newRank = svc.storage().getRanks(uuid, currentSpec).getOrDefault(node.id(), 0);
        player.sendMessage(Component.text(
                switch (result) {
                    case OK -> "«" + node.name() + "» — ранг " + newRank + "/" + node.maxRank() + ".";
                    case DISABLED -> "Деревья путей отключены.";
                    case RATE_LIMITED -> "Слишком часто.";
                    case NO_MAIN -> "Основная спека не выбрана.";
                    case WRONG_SPECIALIZATION ->
                        currentSpec.equals(main)
                                ? "Дерево не принадлежит текущему классу."
                                : "Вторичные ветки откроются после полного изучения ульты основной специализации.";
                    case WRONG_CLASS_TREE, TREE_NOT_FOUND -> "Дерево не найдено.";
                    case NODE_NOT_FOUND -> "Узел не найден.";
                    // 1.14.7 (P0-6B): узел в стоп-листе — очки не потрачены
                    case NODE_DISABLED -> "«" + node.name() + "» в разработке: очки не потрачены.";
                    case ROW_GATE -> "Ряд закрыт: нужно больше очков в дереве.";
                    case PREREQ -> "Нужны пререквизиты (требуемые ранги).";
                    case MAX_RANK -> "Узел уже прокачан до максимума.";
                    case NOT_ENOUGH_POINTS -> "Не хватает очков.";
                },
                result == Spec2Service.PurchaseResult.OK ? NamedTextColor.GREEN : NamedTextColor.GRAY));
        ctx.refresh();
    }

    /**
     * 1.14.7 (P0-6B): disabled-узел рендерится серым с пометкой «в разработке»;
     * 1.14.4 (П7): armed-узел подсвечен жёлтым.
     * 1.14.8-fix (Волна 6.1): viewer — UUID просматривающего (цена респеца в lore
     * считается по его рангам); disabledIds — снимок стоп-листа на render
     * (пререквизит из стоп-листа подсвечен как выполненный).
     */
    private ItemStack nodeItem(
            RaskolClasses plugin,
            String treeId,
            Spec2Tree tree,
            Spec2Node node,
            Map<String, Integer> ranks,
            int available,
            int inTree,
            boolean isArmed,
            UUID viewer,
            Set<String> disabledIds,
            boolean secondaryLocked) {
        int rank = ranks.getOrDefault(node.id(), 0);
        boolean isOwned = rank > 0;
        boolean maxed = rank >= node.maxRank();
        boolean disabled = disabledIds.contains(node.id());
        int gate = Spec2Points.rowGate(node.row()); // 1.14.7 (P1-4): аксессор снимка
        boolean rowOk = inTree >= gate;
        // 1.14.8-fix (P0-6B): пререквизиты с учётом стоп-листа
        boolean prereqOk = tree.prereqsMet(node, ranks, disabledIds);
        boolean affordable = available >= 1;

        ItemStack item = new ItemStack(node.isUltimate() ? Material.BEACON : Material.NETHER_STAR);
        item.editMeta(meta -> {
            NamedTextColor nameColor;
            if (disabled) {
                nameColor = NamedTextColor.DARK_GRAY;
            } else if (isArmed) {
                nameColor = NamedTextColor.YELLOW;
            } else if (secondaryLocked && !isOwned) {
                nameColor = NamedTextColor.DARK_GRAY;
            } else if (maxed) {
                nameColor = NamedTextColor.GREEN;
            } else if (isOwned) {
                nameColor = NamedTextColor.GOLD;
            } else if (!rowOk || !prereqOk) {
                nameColor = NamedTextColor.DARK_GRAY;
            } else {
                nameColor = affordable ? NamedTextColor.WHITE : NamedTextColor.RED;
            }
            String prefix = node.isUltimate() ? "★ " : "";
            meta.displayName(Component.text(prefix + node.name() + " " + rank + "/" + node.maxRank(), nameColor));
            List<Component> lore = new ArrayList<>();
            lore.add(Component.text(
                    "Ряд " + node.row()
                            + (node.isUltimate() ? " · УЛЬТ" : "")
                            + " · гейт " + gate + " — " + (rowOk ? "ОТКРЫТ" : "ЗАБЛОКИРОВАН"),
                    rowOk ? NamedTextColor.GREEN : NamedTextColor.RED));
            lore.add(Component.text(node.lore(), NamedTextColor.GRAY));
            lore.add(Component.text(describeEffect(node), NamedTextColor.WHITE));
            lore.add(Component.text("столбец " + node.col() + " · " + node.type(), branchColor(treeId)));
            if (secondaryLocked) {
                lore.add(Component.text(
                        "🔒 Покупка рангов закрыта до полного изучения ульты основной специализации",
                        NamedTextColor.RED));
            }
            for (Map.Entry<String, Integer> e : node.prereqs().entrySet()) {
                Spec2Node prereqNode = tree.find(e.getKey());
                String prereqName = prereqNode != null ? prereqNode.name() : e.getKey();
                // 1.14.8-fix (P0-6B): отключённый пререквизит показан выполненным
                boolean prereqDisabled = disabledIds.contains(e.getKey());
                int have = prereqDisabled ? e.getValue() : ranks.getOrDefault(e.getKey(), 0);
                boolean met = prereqDisabled || have >= e.getValue();
                lore.add(Component.text(
                        (met ? "↑ ✔ " : "↑ требует " + e.getValue() + ": ")
                                + "«" + prereqName + "»"
                                + (prereqDisabled ? " (в разработке — учтён)" : ""),
                        met ? NamedTextColor.DARK_GRAY : NamedTextColor.RED));
            }
            lore.add(Component.empty());
            if (disabled) {
                // 1.14.7 (P0-6B): стоп-лист — очки не тратятся; вложенные ранги
                // вернутся через reconcile-прунинг или resetNode
                lore.add(Component.text("⚒ В РАЗРАБОТКЕ: покупка закрыта", NamedTextColor.DARK_GRAY));
                if (isOwned) {
                    lore.add(Component.text(
                            "Вложенные ранги вернутся: ПКМ-респец или авто-прунинг", NamedTextColor.YELLOW));
                }
            } else if (isArmed) {
                // 1.14.8-fix (P0-7B): цена по рангам ПРОСМАТРИВАЮЩЕГО, а не первого онлайн
                int cost = plugin.getSpec2Service().nodeResetCost(treeId, node.id(), viewer);
                lore.add(Component.text("⚠ ВЗВЕДЁН ДЛЯ РЕСПЕЦА", NamedTextColor.YELLOW));
                lore.add(Component.text(
                        "ПКМ ещё раз — снять ранг " + rank + "→" + (rank - 1) + " (" + cost + " монет)",
                        NamedTextColor.YELLOW));
            } else if (secondaryLocked) {
                lore.add(Component.text(
                        "Прокачка вторичного дерева откроется после ульты основной специализации", NamedTextColor.RED));
                if (isOwned) {
                    lore.add(Component.text("ПКМ — снять 1 ранг (респец)", NamedTextColor.YELLOW));
                }
            } else if (maxed) {
                lore.add(Component.text("✔ МАКСИМУМ " + rank + "/" + node.maxRank(), NamedTextColor.GREEN));
                lore.add(Component.text("ПКМ — снять 1 ранг (респец)", NamedTextColor.YELLOW));
            } else if (isOwned) {
                lore.add(Component.text(
                        "ЛКМ — купить ранг " + (rank + 1) + "/" + node.maxRank(), NamedTextColor.YELLOW));
                lore.add(Component.text("ПКМ — снять 1 ранг (респец)", NamedTextColor.YELLOW));
            } else if (!rowOk) {
                lore.add(Component.text(
                        "Ряд откроется при " + gate + " очках в дереве (сейчас " + inTree + ", нужно ещё "
                                + (gate - inTree) + ")",
                        NamedTextColor.RED));
            } else if (!prereqOk) {
                lore.add(Component.text("Нужны пререквизиты (требуемые ранги)", NamedTextColor.RED));
            } else if (!affordable) {
                lore.add(Component.text("Не хватает очков", NamedTextColor.RED));
            } else {
                lore.add(Component.text(
                        "ЛКМ — купить ранг " + (rank + 1) + "/" + node.maxRank(), NamedTextColor.YELLOW));
            }
            meta.lore(lore);
            if (maxed || isArmed) {
                meta.addEnchant(Enchantment.LURE, 1, true);
                meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
            }
        });
        return item;
    }

    private static NamedTextColor branchColor(String treeId) {
        return switch (treeId) {
            case "arms", "marksmanship", "discipline", "arcane", "assassination", "affliction" -> NamedTextColor.AQUA;
            default -> NamedTextColor.LIGHT_PURPLE;
        };
    }

    private String describeEffect(Spec2Node node) {
        if (node.effect() == null) {
            return "";
        }
        var e = node.effect();
        return switch (e.kind()) {
            case "attr" ->
                "+" + (int) e.value() + " "
                        + switch (e.target()) {
                            case "str" -> "СИЛЫ";
                            case "agi" -> "ЛОВКОСТИ";
                            case "int" -> "ИНТЕЛЛЕКТА";
                            default -> e.target();
                        }
                        + " за ранг";
            case "resist" -> {
                dev.raskol.classes.combat.school.School school =
                        dev.raskol.classes.combat.school.School.fromId(e.target());
                if (school != null) {
                    yield "+" + (int) e.value() + "% резиста школы " + school.id() + " за ранг";
                }
                yield "both".equals(e.target())
                        ? "+" + (int) e.value() + "% физ и +" + (int) e.value2() + "% маг резиста за ранг"
                        : "+" + (int) e.value() + "% " + ("phys".equals(e.target()) ? "физ" : "маг")
                                + "резиста за ранг";
            }
            case "kit_base" -> "+" + (int) e.value() + " к базе «" + e.target() + "» за ранг";
            case "kit_mult" -> "+" + (int) Math.round(e.value() * 100) + "% к коэф. «" + e.target() + "» за ранг";
            case "cd" -> "−" + (int) Math.round(e.value() * 100) + "% кулдауна «" + e.target() + "» за ранг";
            case "kit_cd" -> "−" + (int) e.value() + " с кулдауна «" + e.target() + "» за ранг";
            case "kit_dur" -> "+" + (int) e.value() + " с длительности «" + e.target() + "» за ранг";
            case "regen" -> "+" + (int) e.value() + " ресурс/с за ранг";
            case "avoid" ->
                "+" + (int) e.value() + "% " + ("dodge".equals(e.target()) ? "уклонения" : "парирования") + " за ранг";
            case "pen_phys_pct", "pen_magic_pct" -> "+" + (int) e.value() + "% пробития " + e.kind() + " за ранг";
            case "proc" -> "+" + e.value() + " к проце «" + e.target() + "» за ранг";
            case "unlock_ability" ->
                node.isUltimate()
                        ? "УЛЬТ: открывает «" + e.target() + "»"
                        : "открывает способность «" + e.target() + "»";
            default -> e.kind() + " " + e.target();
        };
    }
}
