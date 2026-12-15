// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.gui.book;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;

import dev.raskol.classes.RaskolClasses;
import dev.raskol.classes.ability.AbilityDef;
import dev.raskol.classes.ability.TreeAbilities;
import dev.raskol.classes.classsystem.PlayerClass;
import dev.raskol.classes.gui.ClassBook;
import dev.raskol.classes.install.InstallationType;
import dev.raskol.classes.util.TextFx;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

/**
 * 1.11.4 (P4b): вкладка «Способности»: 5 слотов кита + слот инсталляции.
 * 1.14.0 (контент-долг 1): ряд TREE_ABILITY_SLOTS — древесные способности,
 *         открытые узлами деревьев путей (видны только разблокированные).
 * 1.14.4-fix: описание способности в lore читается через
 *         TreeAbilities.descriptionOf (treeAbilities → abilities → def).
 *         Раньше RaskolConfig.abilityDescription смотрел только в abilities.*,
 *         поэтому у древесных (slot 6+) и переносимых (slots 4–5, секции удалены
 *         в Б11.1.2-B2) описание не отображалось.
 */
public final class AbilitiesTab implements BookTabView {

    @Override
    public ClassBook.Tab id() {
        return ClassBook.Tab.ABILITIES;
    }

    @Override
    public void render(RenderCtx ctx) {
        RaskolClasses plugin = ctx.plugin();
        Player player = ctx.player();
        PlayerClass pc = ctx.pc();
        boolean hasContent = false;
        for (int i = 0; i < BookSlots.ABILITY_SLOTS.length; i++) {
            AbilityDef def = plugin.getAbilities().getBySlot(pc, i + 1);
            if (def != null) {
                ctx.inv().setItem(BookSlots.ABILITY_SLOTS[i], abilityItem(plugin, player, pc, def));
                hasContent = true;
            }
        }
        // 1.14.0: древесные способности (только открытые узлами)
        List<AbilityDef> treeDefs = TreeAbilities.defsFor(plugin, pc);
        int slotIdx = 0;
        for (AbilityDef def : treeDefs) {
            if (slotIdx >= BookSlots.TREE_ABILITY_SLOTS.length) {
                break;
            }
            if (!plugin.getSpec2Service().hasUnlocked(player.getUniqueId(), def.id())) {
                continue;
            }
            ctx.inv().setItem(BookSlots.TREE_ABILITY_SLOTS[slotIdx], abilityItem(plugin, player, pc, def, true));
            slotIdx++;
            hasContent = true;
        }
        InstallationType type = InstallationType.forClass(pc);
        if (type != null) {
            ctx.inv().setItem(BookSlots.SLOT_INSTALL, installItem(plugin, player, pc, type));
            hasContent = true;
        }
        if (!hasContent) {
            ItemStack empty = new ItemStack(Material.BARRIER);
            empty.editMeta(meta -> {
                meta.displayName(Component.text("Пока нет доступных способностей", NamedTextColor.GRAY));
                meta.lore(List.of(
                        Component.empty(),
                        Component.text(
                                "Способности появятся здесь после настройки класса или разблокировки талантов.",
                                NamedTextColor.DARK_GRAY)));
            });
            ctx.inv().setItem(BookSlots.SLOT_INSTALL, empty);
        }
    }

    @Override
    public void onClick(RenderCtx ctx, int slot, boolean left, boolean right) {
        RaskolClasses plugin = ctx.plugin();
        Player player = ctx.player();
        PlayerClass pc = ctx.pc();
        int idx = BookSlots.indexOf(BookSlots.ABILITY_SLOTS, slot);
        if (idx >= 0) {
            AbilityDef def = plugin.getAbilities().getBySlot(pc, idx + 1);
            if (def == null) {
                return;
            }
            handleAbilityClick(ctx, player, pc, def, left, right);
            return;
        }
        int treeIdx = BookSlots.indexOf(BookSlots.TREE_ABILITY_SLOTS, slot);
        if (treeIdx >= 0) {
            AbilityDef def = visibleTreeDefAt(plugin, player, pc, treeIdx);
            if (def == null) {
                return;
            }
            handleAbilityClick(ctx, player, pc, def, left, right);
            return;
        }
        if (slot == BookSlots.SLOT_INSTALL) {
            InstallationType type = InstallationType.forClass(pc);
            if (type == null) {
                return;
            }
            if (left) {
                plugin.getInstallations().tryPlace(player);
            } else {
                if (countInstallScrolls(plugin, player, type) > 0
                        || hasDroppedInstallScroll(plugin, player, type)) {
                    player.sendMessage(Component.text(
                            BookItems.msg(
                                    plugin,
                                    "book.msg.scroll.dup",
                                    "Свиток уже в инвентаре или выброшен рядом — дубль не выдан."),
                            NamedTextColor.GRAY));
                } else {
                    giveScroll(plugin, player, plugin.getInstallToken().create(type, pc), pc, type.displayName());
                }
            }
            ctx.refresh();
        }
    }

    /** Def древесной способности, отображённый в позиции posIdx (только открытые). */
    private AbilityDef visibleTreeDefAt(RaskolClasses plugin, Player player, PlayerClass pc, int posIdx) {
        int seen = 0;
        for (AbilityDef def : TreeAbilities.defsFor(plugin, pc)) {
            if (!plugin.getSpec2Service().hasUnlocked(player.getUniqueId(), def.id())) {
                continue;
            }
            if (seen == posIdx) {
                return def;
            }
            seen++;
        }
        return null;
    }

    private void handleAbilityClick(
            RenderCtx ctx, Player player, PlayerClass pc, AbilityDef def, boolean left, boolean right) {
        RaskolClasses plugin = ctx.plugin();
        if (left) {
            if (plugin.getAbilities().tryCast(player, def)) {
                plugin.getFx().onAttempt(player, def.id(), def.cooldownMillis());
            }
        } else {
            if (countAbilityScrolls(plugin, player, def.id()) > 0
                    || hasDroppedAbilityScroll(plugin, player, def.id())) {
                player.sendMessage(Component.text(
                        BookItems.msg(
                                plugin,
                                "book.msg.scroll.dup",
                                "Свиток уже в инвентаре или выброшен рядом — дубль не выдан."),
                        NamedTextColor.GRAY));
            } else {
                giveScroll(plugin, player, plugin.getTokens().create(def, pc), pc, def.displayName());
            }
        }
        ctx.refresh();
    }

    /* ------------------------------ предмет-билдеры ------------------------------ */
    private void giveScroll(RaskolClasses plugin, Player player, ItemStack scroll, PlayerClass pc, String displayName) {
        Map<Integer, ItemStack> leftovers = player.getInventory().addItem(scroll);
        if (leftovers.isEmpty()) {
            player.sendMessage(Component.text(
                            BookItems.msg(plugin, "book.msg.scroll.got", "Свиток получен: "), NamedTextColor.GRAY)
                    .append(Component.text(displayName, pc.getColor())));
            return;
        }
        leftovers.values().forEach(item -> {
            Item dropped = player.getWorld().dropItemNaturally(player.getLocation(), item);
            dropped.setOwner(player.getUniqueId());
        });
        player.sendMessage(Component.text("Инвентарь заполнен: свиток выброшен рядом с тобой.", NamedTextColor.YELLOW));
    }

    private ItemStack abilityItem(RaskolClasses plugin, Player player, PlayerClass pc, AbilityDef def) {
        return abilityItem(plugin, player, pc, def, false);
    }

    private ItemStack abilityItem(
            RaskolClasses plugin, Player player, PlayerClass pc, AbilityDef def, boolean treeAbility) {
        UUID uuid = player.getUniqueId();
        long remaining = plugin.getCooldowns().getRemainingMillis(uuid, def.id());
        double resource = plugin.getResources().getValue(uuid);
        int level = plugin.getCharacterLevels().characterLevel(uuid);
        boolean unlocked = level >= def.unlockLevel();
        boolean ready = remaining <= 0 && resource >= def.cost() && unlocked;
        int scrolls = countAbilityScrolls(plugin, player, def.id());

        ItemStack item = new ItemStack(treeAbility ? Material.ENCHANTED_BOOK : Material.BOOK);
        item.editMeta(meta -> {
            Component name = unlocked
                    ? TextFx.gradient(
                            (treeAbility ? "⌥ " : "[" + def.slot() + "] ") + def.displayName(),
                            plugin.getRaskolConfig().themeOf(pc).primary(),
                            plugin.getRaskolConfig().themeOf(pc).secondary())
                    : Component.text("[" + def.slot() + "] " + def.displayName(), NamedTextColor.DARK_GRAY);
            meta.displayName(name);
            List<Component> lore = new ArrayList<>();
            // 1.14.4-fix: фолбэк treeAbilities → abilities → def (древесные и переносимые)
            String desc = TreeAbilities.descriptionOf(plugin, pc, def.id());
            if (!desc.isEmpty()) {
                lore.add(Component.text(desc, NamedTextColor.GRAY));
            }
            if (treeAbility) {
                lore.add(Component.text("Способность дерева путей", NamedTextColor.DARK_AQUA));
            }
            lore.add(Component.empty());
            lore.add(Component.text("Цена: ", NamedTextColor.GRAY)
                    .append(Component.text(
                            def.cost() + " " + pc.getResourceName(),
                            resource >= def.cost() ? NamedTextColor.WHITE : NamedTextColor.RED)));
            if (remaining > 0) {
                lore.add(Component.text(
                        BookItems.msg(plugin, "book.recharging", "Перезарядка: {sec} с")
                                .replace("{sec}", String.valueOf(remaining / 1000L + 1)),
                        NamedTextColor.RED));
            } else {
                lore.add(Component.text(
                        BookItems.msg(plugin, "book.cooldown", "Кулдаун: {sec} с")
                                .replace("{sec}", String.valueOf(def.cooldownMillis() / 1000L)),
                        NamedTextColor.GRAY));
            }
            lore.add(Component.text(
                    scrolls > 0
                            ? BookItems.msg(plugin, "book.scroll.have", "Свиток: в инвентаре ({count})")
                                    .replace("{count}", String.valueOf(scrolls))
                            : BookItems.msg(plugin, "book.scroll.none", "Свиток: нет"),
                    scrolls > 0 ? NamedTextColor.WHITE : NamedTextColor.DARK_GRAY));
            lore.add(Component.empty());
            lore.add(Component.text(BookItems.msg(plugin, "book.use.left", "ЛКМ — применить"), NamedTextColor.YELLOW));
            lore.add(Component.text(
                    BookItems.msg(plugin, "book.use.right", "ПКМ — свиток в хотбар"), NamedTextColor.GRAY));
            meta.lore(lore);
            if (ready) {
                meta.addEnchant(Enchantment.LURE, 1, true);
                meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
            }
        });
        return item;
    }

    private ItemStack installItem(RaskolClasses plugin, Player player, PlayerClass pc, InstallationType type) {
        int scrolls = countInstallScrolls(plugin, player, type);
        ItemStack item = new ItemStack(type.displayItem());
        item.editMeta(meta -> {
            meta.displayName(TextFx.gradient(
                    "⚙ " + type.displayName(),
                    plugin.getRaskolConfig().themeOf(pc).primary(),
                    plugin.getRaskolConfig().themeOf(pc).secondary()));
            List<Component> lore = new ArrayList<>();
            lore.add(Component.text(
                    BookItems.msg(
                            plugin, "book.install.desc." + type.id().toLowerCase(Locale.ROOT), installDescDef(type)),
                    NamedTextColor.GRAY));
            lore.add(Component.empty());
            lore.add(Component.text(
                    BookItems.msg(plugin, "book.install.active", "Активно: {count}/2 · TTL {ttl} с")
                            .replace(
                                    "{count}",
                                    String.valueOf(plugin.getInstallations().countOf(player.getUniqueId())))
                            .replace(
                                    "{ttl}",
                                    String.valueOf(plugin.getConfig().getInt("installations.ttl-seconds", 60))),
                    NamedTextColor.WHITE));
            lore.add(Component.text(
                    scrolls > 0
                            ? BookItems.msg(plugin, "book.scroll.have", "Свиток: в инвентаре ({count})")
                                    .replace("{count}", String.valueOf(scrolls))
                            : BookItems.msg(plugin, "book.scroll.none", "Свиток: нет"),
                    scrolls > 0 ? NamedTextColor.WHITE : NamedTextColor.DARK_GRAY));
            lore.add(Component.empty());
            lore.add(Component.text(
                    BookItems.msg(plugin, "book.place.left", "ЛКМ — поставить здесь"), NamedTextColor.YELLOW));
            lore.add(Component.text(
                    BookItems.msg(plugin, "book.place.right", "ПКМ — свиток постановки"), NamedTextColor.GRAY));
            meta.lore(lore);
        });
        return item;
    }

    private static String installDescDef(InstallationType type) {
        return switch (type) {
            case WAR_BANNER -> "Аура: Resistance I союзникам в радиусе 6 на 8 с";
            case BEAR_TRAP -> "Мина: Slowness VI 2 с + 3 урона шагнувшему врагу";
            case LIGHT_WARD -> "Зона: +2 HP/с союзникам в радиусе 4 на 6 с";
            case FROST_RUNE ->
                "Руна-зона 8 блоков 30 с: урон+замедление врагам с нарастанием; магу внутри +3 маны/с и ИНТ×2";
            case SMOKE_BOMB -> "Мина: Blindness 2 с врагам + Speed I себе 3 с";
            case HERESY_CIRCLE ->
                "Пентаграмма: круг 6 блоков 25 с: врагам маг-урон и запрет лечения; чернокнижнику +3 Скверны/с; в аду урон ×6";
        };
    }

    private static boolean hasDroppedAbilityScroll(RaskolClasses plugin, Player player, String id) {
        if (id == null) {
            return false;
        }
        UUID owner = player.getUniqueId();
        for (Item dropped : player.getWorld().getEntitiesByClass(Item.class)) {
            if (owner.equals(dropped.getOwner())
                    && id.equals(plugin.getTokens().readId(dropped.getItemStack()))) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasDroppedInstallScroll(RaskolClasses plugin, Player player, InstallationType type) {
        if (type == null) {
            return false;
        }
        UUID owner = player.getUniqueId();
        for (Item dropped : player.getWorld().getEntitiesByClass(Item.class)) {
            if (owner.equals(dropped.getOwner())
                    && plugin.getInstallToken().readType(dropped.getItemStack()) == type) {
                return true;
            }
        }
        return false;
    }

    private static int countAbilityScrolls(RaskolClasses plugin, Player player, String id) {
        if (id == null) {
            return 0;
        }
        ItemStack[] contents = player.getInventory().getContents();
        if (contents == null) {
            return 0;
        }
        int count = 0;
        for (ItemStack item : contents) {
            if (item != null && id.equals(plugin.getTokens().readId(item))) {
                count++;
            }
        }
        return count;
    }

    private static int countInstallScrolls(RaskolClasses plugin, Player player, InstallationType type) {
        if (type == null) {
            return 0;
        }
        ItemStack[] contents = player.getInventory().getContents();
        if (contents == null) {
            return 0;
        }
        int count = 0;
        for (ItemStack item : contents) {
            if (item != null && plugin.getInstallToken().readType(item) == type) {
                count++;
            }
        }
        return count;
    }
}
