// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.gui.book;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;

import dev.raskol.classes.RaskolClasses;
import dev.raskol.classes.classsystem.PlayerClass;
import dev.raskol.classes.gui.ClassBook;
import dev.raskol.classes.spec.Spec;
import dev.raskol.classes.spec.SpecRole;
import dev.raskol.classes.spec.SpecRoles;
import dev.raskol.classes.spec.model.Spec2Tree;
import dev.raskol.classes.spec.registry.Spec2Registry;
import dev.raskol.classes.spec.service.Spec2Service;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

/**
 * 1.11.4 (P4b) → 1.14.0 (Б3): вкладка «Специализации» на Spec2.
 * Карточка спеки: роль (SpecRoles), превью дерева (Spec2Tree: ёмкость и вершина),
 * выбор = spec2Service.chooseMain (один раз, бесплатно, с 15 уровня).
 *
 * 1.16.1: выбор пути открывает соответствующее дерево; вторичные деревья можно
 * просматривать до снятия gate, но покупать ранги нельзя. Смена основного пути
 * выполняется отдельной подтверждаемой операцией в этой вкладке. Добавлены
 * пассивы ролей из config.yml spec2.role-passives:
 * FIGHTER +2% урона · TANK +5% ccResist и +5% получаемого лечения · HEALER +5%
 * исходящего лечения.
 */
public final class SpecsTab implements BookTabView {

    private static final long RESET_ARM_MILLIS = 30_000L;
    private static final Map<UUID, Long> RESET_ARM = new ConcurrentHashMap<>();

    static void armResetConfirmation(UUID uuid, long timestamp) {
        RESET_ARM.put(uuid, timestamp);
    }

    static boolean hasPendingResetConfirmation(UUID uuid) {
        return RESET_ARM.containsKey(uuid);
    }

    public static void clearSession(UUID uuid) {
        if (uuid != null) {
            RESET_ARM.remove(uuid);
        }
    }

    @Override
    public ClassBook.Tab id() {
        return ClassBook.Tab.SPECS;
    }

    @Override
    public void render(RenderCtx ctx) {
        List<Spec> specs = specsFor(ctx.pc());
        Spec current = specOfMain(ctx.plugin(), ctx.player());
        boolean secondaryUnlocked = current != null
                && ctx.plugin()
                        .getSpec2Service()
                        .secondaryTreesUnlocked(ctx.player().getUniqueId());
        for (int i = 0; i < specs.size() && i < BookSlots.SPEC_SLOTS.length; i++) {
            ctx.inv()
                    .setItem(
                            BookSlots.SPEC_SLOTS[i],
                            specItem(ctx.plugin(), ctx.player(), specs.get(i), current, secondaryUnlocked));
        }
        if (current != null) {
            ctx.inv().setItem(BookSlots.SLOT_RESPEC, specializationResetItem(ctx.plugin(), ctx.player()));
        }
    }

    @Override
    public void onClick(RenderCtx ctx, int slot, boolean left, boolean right) {
        RaskolClasses plugin = ctx.plugin();
        Player player = ctx.player();
        UUID uuid = player.getUniqueId();
        if (slot != BookSlots.SLOT_RESPEC) {
            RESET_ARM.remove(uuid);
        }
        if (slot == BookSlots.SLOT_RESPEC) {
            if (!right) {
                return;
            }
            if (plugin.getSpec2Service().mainSpec(uuid) == null) {
                player.sendMessage(Component.text("Основная специализация ещё не выбрана.", NamedTextColor.GRAY));
                ctx.refresh();
                return;
            }
            Long armed = RESET_ARM.get(uuid);
            long now = System.currentTimeMillis();
            if (armed == null || now - armed > RESET_ARM_MILLIS) {
                armResetConfirmation(uuid, now);
                player.sendMessage(Component.text(
                        "Смена специализации взведена: ПКМ по кристаллу ещё раз в течение 30 секунд. "
                                + "Будут очищены ранги всех деревьев.",
                        NamedTextColor.YELLOW));
                ctx.refresh();
                return;
            }

            RESET_ARM.remove(uuid);
            boolean free = player.hasPermission("raskolclasses.admin");
            Spec2Service.ResetSpecializationResult result =
                    plugin.getSpec2Service().resetSpecialization(player, free);
            if (result == Spec2Service.ResetSpecializationResult.OK) {
                TalentsTab.resetView(uuid);
            }
            player.sendMessage(Component.text(
                    switch (result) {
                        case OK -> "Основная специализация сброшена. Все ранги очищены — выбери новый путь.";
                        case RATE_LIMITED -> "Слишком часто.";
                        case NO_MAIN -> "Основная специализация не выбрана.";
                        case NO_CLASS -> "Текущий класс не определён.";
                        case POOR -> "Не хватает монет для смены специализации.";
                        case NO_ECONOMY -> "Экономика недоступна.";
                    },
                    result == Spec2Service.ResetSpecializationResult.OK ? NamedTextColor.GREEN : NamedTextColor.RED));
            ctx.refresh();
            return;
        }

        int idx = BookSlots.indexOf(BookSlots.SPEC_SLOTS, slot);
        if (idx < 0) {
            return;
        }
        List<Spec> specs = specsFor(ctx.pc());
        if (idx >= specs.size()) {
            return;
        }

        Spec spec = specs.get(idx);
        Spec2Service svc = plugin.getSpec2Service();
        String main = svc.mainSpec(player.getUniqueId());

        // ЛКМ открывает выбранное дерево для просмотра. Это не меняет основную специализацию.
        if (left) {
            if (main == null) {
                player.sendMessage(Component.text(
                        "Сначала выбери основную специализацию: ПКМ по пути (уровень 15+).", NamedTextColor.GRAY));
                return;
            }
            TalentsTab.selectView(player.getUniqueId(), spec.id());
            ClassBook.open(plugin, player, ClassBook.Tab.TALENTS);
            return;
        }
        if (!right) {
            return;
        }

        // ПКМ выбирает основную специализацию только если она ещё не назначена.
        if (main != null) {
            if (main.equals(spec.id())) {
                TalentsTab.selectView(player.getUniqueId(), spec.id());
                ClassBook.open(plugin, player, ClassBook.Tab.TALENTS);
            } else {
                player.sendMessage(Component.text(
                        "Основной путь уже выбран: «" + displayNameOf(main)
                                + "». ЛКМ по специализации открывает её дерево для просмотра. "
                                + "Чтобы сменить основной путь, используй кнопку «Смена специализации» здесь.",
                        NamedTextColor.RED));
            }
            return;
        }

        if (plugin.getCharacterLevels().characterLevel(player.getUniqueId()) < 15) {
            player.sendMessage(Component.text("Основной путь откроется на 15 уровне персонажа.", NamedTextColor.GRAY));
            return;
        }
        boolean ok = svc.chooseMain(player, spec.id());
        if (ok) {
            TalentsTab.selectView(player.getUniqueId(), spec.id());
            player.sendMessage(Component.text(
                    "Ты вступаешь на путь «" + spec.displayName() + "» — открывается его дерево талантов.",
                    NamedTextColor.GREEN));
            ClassBook.open(plugin, player, ClassBook.Tab.TALENTS);
        } else {
            player.sendMessage(Component.text(
                    "Путь недоступен. Проверь уровень (≥15) и отсутствие выбранной спеки.", NamedTextColor.RED));
        }
    }

    static List<Spec> specsFor(PlayerClass pc) {
        return Arrays.asList(Spec.forClass(pc));
    }

    private static String displayNameOf(String specId) {
        try {
            return Spec.valueOf(specId.toUpperCase(java.util.Locale.ROOT)).displayName();
        } catch (IllegalArgumentException ex) {
            return specId;
        }
    }

    private ItemStack specializationResetItem(RaskolClasses plugin, Player player) {
        int spent = plugin.getSpec2Service().spentGlobal(player.getUniqueId());
        int base = plugin.getConfig().getInt("spec2.respec-base-cost", 250);
        int perPoint = plugin.getConfig().getInt("spec2.respec-per-level", 10);
        int cost = Spec2Service.specializationResetCost(spent, base, perPoint);
        boolean admin = player.hasPermission("raskolclasses.admin");
        ItemStack item = new ItemStack(Material.END_CRYSTAL);
        item.editMeta(meta -> {
            meta.displayName(Component.text("Смена специализации", NamedTextColor.LIGHT_PURPLE));
            List<Component> lore = new ArrayList<>();
            lore.add(Component.empty());
            lore.add(Component.text("Снимает основной путь и очищает ранги всех трёх деревьев.", NamedTextColor.GRAY));
            lore.add(Component.text(
                    admin
                            ? "Цена: бесплатно (администратор)"
                            : spent <= 0 ? "Цена: бесплатно (нет вложенных очков)" : "Цена: " + cost + " монет",
                    admin || spent <= 0 ? NamedTextColor.GREEN : NamedTextColor.RED));
            if (spent > 0) {
                lore.add(Component.text(
                        "Формула: " + base + " + " + perPoint + "×вложенные очки", NamedTextColor.DARK_GRAY));
            }
            lore.add(Component.empty());
            lore.add(Component.text("ПКМ ×2 — подтвердить смену", NamedTextColor.YELLOW));
            meta.lore(lore);
        });
        return item;
    }

    private ItemStack specItem(
            RaskolClasses plugin, Player player, Spec spec, Spec current, boolean secondaryUnlocked) {
        Spec2Tree tree = Spec2Registry.treeOf(spec.id());
        ItemStack item = new ItemStack(Material.NETHER_STAR);
        item.editMeta(meta -> {
            boolean chosen = current != null && current == spec;
            meta.displayName(Component.text(spec.displayName(), chosen ? NamedTextColor.GOLD : NamedTextColor.GRAY));
            List<Component> lore = new ArrayList<>();
            SpecRole role = SpecRoles.roleOf(spec.id());
            lore.add(Component.text("Роль: " + roleName(role), roleColor(role)));
            // 1.15.8 (2.12-16): пассивы ролей из config.yml spec2.role-passives
            String rolePassive = rolePassive(plugin, role);
            if (rolePassive != null) {
                lore.add(Component.text(rolePassive, NamedTextColor.YELLOW));
            }
            if (tree != null) {
                lore.add(Component.text(
                        "Путь: " + tree.nodes().size() + " узлов · ёмкость " + tree.capacity() + " ранг",
                        NamedTextColor.DARK_AQUA));
            } else {
                lore.add(Component.text("Путь будет доступен в будущем батче.", NamedTextColor.DARK_GRAY));
            }
            lore.add(Component.empty());
            if (chosen) {
                lore.add(Component.text("✔ Основной путь", NamedTextColor.GREEN));
                lore.add(Component.text("ЛКМ — открыть дерево талантов", NamedTextColor.YELLOW));
            } else if (current != null) {
                lore.add(Component.text("Вторичная специализация", NamedTextColor.GRAY));
                lore.add(Component.text("ЛКМ — открыть дерево для просмотра", NamedTextColor.YELLOW));
                if (secondaryUnlocked) {
                    lore.add(Component.text("Прокачка разблокирована", NamedTextColor.GREEN));
                } else {
                    lore.add(Component.text(
                            "Прокачка закрыта: полностью изучи ульту основного пути", NamedTextColor.RED));
                }
                lore.add(Component.text(
                        "Смена основного пути: кнопка «Смена специализации» ниже", NamedTextColor.DARK_GRAY));
            } else {
                lore.add(Component.text("ПКМ — выбрать основную специализацию (уровень 15+)", NamedTextColor.YELLOW));
            }
            meta.lore(lore);
            if (chosen) {
                meta.addEnchant(Enchantment.LURE, 1, true);
                meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
            }
        });
        return item;
    }

    /**
     * 1.15.8 (2.12-16): пассив роли из config.yml spec2.role-passives.
     * FIGHTER: +2% урона · TANK: +5% ccResist, +5% получаемого лечения ·
     * HEALER: +5% исходящего лечения.
     */
    private static String rolePassive(RaskolClasses plugin, SpecRole role) {
        if (role == null) {
            return null;
        }
        return switch (role) {
            case FIGHTER -> "Пассив: +" + rolePercent(plugin, "FIGHTER.damage-mult", 0.02) + "% урона";
            case TANK ->
                "Пассив: +" + rolePercent(plugin, "TANK.cc-resist", 0.05)
                        + "% ccResist, +" + rolePercent(plugin, "TANK.heal-received", 0.05)
                        + "% получаемого лечения";
            case HEALER -> "Пассив: +" + rolePercent(plugin, "HEALER.heal-mult", 0.05) + "% исходящего лечения";
        };
    }

    private static String rolePercent(RaskolClasses plugin, String path, double fallback) {
        double percent = dev.raskol.classes.config.ConfigReads.finiteDouble(
                        plugin.getConfig(), "spec2.role-passives." + path, fallback)
                * 100.0;
        if (Math.abs(percent - Math.rint(percent)) < 1.0e-9) {
            return Long.toString(Math.round(percent));
        }
        return String.format(java.util.Locale.ROOT, "%.1f", percent);
    }

    private static Spec specOfMain(RaskolClasses plugin, Player player) {
        String main = plugin.getSpec2Service().mainSpec(player.getUniqueId());
        if (main == null) {
            return null;
        }
        try {
            return Spec.valueOf(main.toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private static String roleName(SpecRole role) {
        if (role == null) {
            return "—";
        }
        return switch (role) {
            case FIGHTER -> "ДД · Боец";
            case TANK -> "Танк · Защита";
            case HEALER -> "Лекарь · Поддержка";
        };
    }

    private static NamedTextColor roleColor(SpecRole role) {
        if (role == null) {
            return NamedTextColor.GRAY;
        }
        return switch (role) {
            case TANK -> NamedTextColor.GREEN;
            case HEALER -> NamedTextColor.WHITE;
            case FIGHTER -> NamedTextColor.RED;
        };
    }
}
