// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.gui;

import java.util.Map;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import dev.raskol.classes.RaskolClasses;
import dev.raskol.classes.classsystem.PlayerClass;
import dev.raskol.classes.config.RaskolConfig;
import dev.raskol.classes.gui.book.AbilitiesTab;
import dev.raskol.classes.gui.book.BookItems;
import dev.raskol.classes.gui.book.BookSlots;
import dev.raskol.classes.gui.book.BookTabView;
import dev.raskol.classes.gui.book.ClassTab;
import dev.raskol.classes.gui.book.EquipmentTab;
import dev.raskol.classes.gui.book.RenderCtx;
import dev.raskol.classes.gui.book.SpecsTab;
import dev.raskol.classes.gui.book.TalentsTab;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

/**
 * Книга класса: фасад + каркас (рамка, эмблема, навигация) и роутинг кликов.
 * 1.11.4 (P4b): контент вкладок вынесен в gui/book/*Tab.
 * 1.14.0 (Б3): SpecsTab и TalentsTab переключены на Spec2.
 */
public final class ClassBook implements InventoryHolder {

    public enum Tab {
        ABILITIES,
        SPECS,
        CLASS,
        TALENTS,
        GEAR
    }

    private static final Map<Tab, BookTabView> VIEWS = Map.of(
            Tab.ABILITIES, new AbilitiesTab(),
            Tab.SPECS, new SpecsTab(),
            Tab.CLASS, new ClassTab(),
            Tab.TALENTS, new TalentsTab(),
            Tab.GEAR, new EquipmentTab());

    private Inventory inventory;
    private final UUID owner;
    private final Tab tab;
    private final PlayerClass renderedClass;

    private ClassBook(UUID owner, Tab tab, PlayerClass renderedClass) {
        this.owner = owner;
        this.tab = tab;
        this.renderedClass = renderedClass;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    public static void open(RaskolClasses plugin, Player player, Tab tab) {
        PlayerClass pc = plugin.getClassProvider().getClassOf(player);
        if (pc == null) {
            player.sendMessage(Component.text(
                    plugin.getRaskolConfig().message("no-class", "Класс не выбран — посетите герольда"),
                    NamedTextColor.GRAY));
            return;
        }
        ClassBook book = new ClassBook(player.getUniqueId(), tab, pc);
        Inventory inv = Bukkit.createInventory(
                book,
                BookSlots.SIZE,
                Component.text(plugin.getRaskolConfig().message("book.title", "Книга класса: "))
                        .append(Component.text(pc.getDisplayName(), pc.getColor())));
        book.inventory = inv;
        book.fill(plugin, player, pc);
        player.openInventory(inv);
        RaskolConfig.ClassTheme theme = plugin.getRaskolConfig().themeOf(pc);
        if (theme != null && theme.sound() != null) {
            plugin.getFx().playSound(player.getLocation(), theme.sound(), 0.5f, 1.1f);
        }
    }

    public void refresh(RaskolClasses plugin, Player player) {
        PlayerClass pc = plugin.getClassProvider().getClassOf(player);
        if (inventory == null) {
            return;
        }
        if (!classMatches(renderedClass, pc)) {
            player.closeInventory();
            player.sendMessage(Component.text(
                    "Класс изменился. Книга закрыта — открой её заново.", NamedTextColor.YELLOW));
            return;
        }
        fill(plugin, player, pc);
    }

    private void fill(RaskolClasses plugin, Player player, PlayerClass pc) {
        for (int i = 0; i < BookSlots.SIZE; i++) {
            inventory.setItem(i, BookItems.filler());
        }
        inventory.setItem(BookSlots.SLOT_EMBLEM, BookItems.emblem(plugin, player, pc));
        inventory.setItem(
                BookSlots.SLOT_TAB_ABILITIES,
                BookItems.tabIcon(plugin, Material.BOOK, "book.tab.abilities", "Способности", tab == Tab.ABILITIES));
        inventory.setItem(
                BookSlots.SLOT_TAB_SPECS,
                BookItems.tabIcon(plugin, Material.NETHER_STAR, "book.tab.specs", "Специализации", tab == Tab.SPECS));
        inventory.setItem(
                BookSlots.SLOT_TAB_CLASS,
                BookItems.tabIcon(plugin, Material.NAME_TAG, "book.tab.class", "Класс и пассивки", tab == Tab.CLASS));
        inventory.setItem(
                BookSlots.SLOT_TAB_TALENTS,
                BookItems.tabIcon(
                        plugin, Material.END_CRYSTAL, "book.tab.talents", "Деревья путей", tab == Tab.TALENTS));
        inventory.setItem(
                BookSlots.SLOT_TAB_GEAR,
                BookItems.tabIcon(plugin, Material.ANVIL, "book.tab.gear", "Шмот и сеты", tab == Tab.GEAR));
        inventory.setItem(BookSlots.SLOT_CLOSE, BookItems.closeIcon());

        BookTabView view = VIEWS.get(tab);
        if (view != null) {
            view.render(new RenderCtx(plugin, player, pc, inventory, this));
        }
    }

    static boolean classMatches(PlayerClass renderedClass, PlayerClass currentClass) {
        return renderedClass != null && renderedClass == currentClass;
    }

    public static final class ClickHandler implements Listener {

        private final RaskolClasses plugin;

        public ClickHandler(RaskolClasses plugin) {
            this.plugin = plugin;
        }

        @EventHandler(priority = EventPriority.HIGH)
        public void onClick(InventoryClickEvent event) {
            if (!(event.getInventory().getHolder() instanceof ClassBook book)) {
                return;
            }
            event.setCancelled(true);
            if (!(event.getWhoClicked() instanceof Player player)) {
                return;
            }
            if (!book.owner.equals(player.getUniqueId())) {
                player.closeInventory();
                return;
            }
            int slot = event.getRawSlot();
            if (slot != event.getSlot()) {
                return;
            }
            boolean left = event.getClick() == ClickType.LEFT;
            boolean right = event.getClick() == ClickType.RIGHT;
            if (!left && !right) {
                return;
            }
            PlayerClass pc = plugin.getClassProvider().getClassOf(player);
            if (pc == null) {
                player.closeInventory();
                return;
            }
            if (!classMatches(book.renderedClass, pc)) {
                player.closeInventory();
                player.sendMessage(Component.text(
                        "Класс изменился. Книга закрыта — открой её заново.", NamedTextColor.YELLOW));
                return;
            }
            if (slot == BookSlots.SLOT_CLOSE) {
                player.closeInventory();
                return;
            }
            if (slot == BookSlots.SLOT_TAB_ABILITIES) {
                open(plugin, player, Tab.ABILITIES);
                return;
            }
            if (slot == BookSlots.SLOT_TAB_SPECS) {
                open(plugin, player, Tab.SPECS);
                return;
            }
            if (slot == BookSlots.SLOT_TAB_CLASS) {
                open(plugin, player, Tab.CLASS);
                return;
            }
            if (slot == BookSlots.SLOT_TAB_TALENTS) {
                open(plugin, player, Tab.TALENTS);
                return;
            }
            if (slot == BookSlots.SLOT_TAB_GEAR) {
                open(plugin, player, Tab.GEAR);
                return;
            }

            BookTabView view = VIEWS.get(book.tab);
            if (view != null) {
                view.onClick(new RenderCtx(plugin, player, pc, book.inventory, book), slot, left, right);
            }
        }

        @EventHandler(priority = EventPriority.MONITOR)
        public void onClose(InventoryCloseEvent event) {
            if (event.getInventory().getHolder() instanceof ClassBook book) {
                SpecsTab.clearSession(book.owner);
                TalentsTab.clearPendingConfirmations(book.owner);
            }
        }

        @EventHandler(priority = EventPriority.HIGH)
        public void onDrag(InventoryDragEvent event) {
            if (event.getInventory().getHolder() instanceof ClassBook) {
                event.setCancelled(true);
            }
        }
    }
}
