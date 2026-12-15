// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.qa;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import dev.raskol.classes.RaskolClasses;
import dev.raskol.classes.ability.AbilityDef;
import dev.raskol.classes.classsystem.PlayerClass;
import dev.raskol.classes.gui.ClassBook;
import dev.raskol.classes.gui.book.SpecsTab;
import dev.raskol.classes.gui.book.TalentsTab;
import dev.raskol.classes.install.InstallationType;

/**
 * Paper integration checks for the real Class Book inventory and registered Bukkit handlers.
 * The player is a real online Paper Player supplied by the isolated protocol-client test.
 */
final class ClassBookRuntimeQa {

    private static final String PASS = "[RASKOL-CLASSBOOK-QA] ";
    private static final int SLOT_SPECS = 46;
    private static final int SLOT_CLASS = 47;
    private static final int SLOT_TALENTS = 48;
    private static final int SLOT_GEAR = 50;
    private static final int SLOT_INSTALL = 22;

    private ClassBookRuntimeQa() {}

    static void run(JavaPlugin qaPlugin, Player player) {
        RaskolClasses raskol = (RaskolClasses) Bukkit.getPluginManager().getPlugin("RaskolClasses");
        if (raskol == null || !player.isOnline()) {
            fail(qaPlugin, "RaskolClasses or the online QA player is unavailable");
            return;
        }

        Map<UUID, Object> classEntries = null;
        Object previousClassEntry = null;
        ItemStack[] previousStorage = player.getInventory().getStorageContents();
        Set<UUID> previousDrops = new HashSet<>();
        for (Item item : player.getWorld().getEntitiesByClass(Item.class)) {
            previousDrops.add(item.getUniqueId());
        }
        boolean probesPassed = false;

        try {
            classEntries = classCacheEntries(raskol);
            previousClassEntry = classEntries.get(player.getUniqueId());

            setClass(raskol, classEntries, player, PlayerClass.WARRIOR);
            ClassBook.open(raskol, player, ClassBook.Tab.ABILITIES);
            require(isBookOpen(player), "Class Book did not open for a resolved class");

            assertTabNavigation(qaPlugin, player, ClassBook.Tab.SPECS, SLOT_SPECS);
            assertTabNavigation(qaPlugin, player, ClassBook.Tab.CLASS, SLOT_CLASS);
            assertTabNavigation(qaPlugin, player, ClassBook.Tab.TALENTS, SLOT_TALENTS);
            assertTabNavigation(qaPlugin, player, ClassBook.Tab.GEAR, SLOT_GEAR);
            assertTabNavigation(qaPlugin, player, ClassBook.Tab.ABILITIES, 45);

            InventoryDragEvent drag = new InventoryDragEvent(
                    player.getOpenInventory(),
                    new ItemStack(Material.DIAMOND),
                    player.getItemOnCursor(),
                    false,
                    Map.of(0, new ItemStack(Material.DIAMOND)));
            Bukkit.getPluginManager().callEvent(drag);
            require(drag.isCancelled(), "Class Book allowed an inventory drag");

            seedPendingConfirmations(player.getUniqueId());
            InventoryClickEvent navigation = dispatchClick(player, SLOT_SPECS, ClickType.LEFT);
            require(navigation.isCancelled(), "Class Book tab navigation click was not cancelled");
            require(currentTab(player) == ClassBook.Tab.SPECS, "Pending-confirmation navigation did not open Specs");
            require(!hasPendingConfirmations(player.getUniqueId()),
                    "Changing Class Book tabs did not clear pending reset confirmations");
            qaPlugin.getLogger().info(PASS + "TAB_NAVIGATION_CONFIRMATION_CLEAR_PASS");

            seedPendingConfirmations(player.getUniqueId());
            player.closeInventory();
            require(!hasPendingConfirmations(player.getUniqueId()),
                    "Closing Class Book did not clear pending reset confirmations");
            qaPlugin.getLogger().info(PASS + "NAVIGATION_DRAG_CLOSE_PASS");

            setClass(raskol, classEntries, player, PlayerClass.WARRIOR);
            ClassBook.open(raskol, player, ClassBook.Tab.ABILITIES);
            setClass(raskol, classEntries, player, PlayerClass.MAGE);
            dispatchClick(player, 0, ClickType.LEFT);
            require(!isBookOpen(player), "Class Book stayed open after the player's class changed");
            qaPlugin.getLogger().info(PASS + "STALE_CLASS_GUARD_PASS");

            setClass(raskol, classEntries, player, PlayerClass.WARRIOR);
            assertFullInventoryScrollDelivery(qaPlugin, raskol, player, previousDrops);
            qaPlugin.getLogger().info(PASS + "SCROLL_OVERFLOW_PASS");

            probesPassed = true;
        } catch (Exception exception) {
            fail(qaPlugin, exception.toString());
        } finally {
            try {
                if (player.isOnline()) {
                    player.closeInventory();
                    player.getInventory().setStorageContents(previousStorage);
                }
            } catch (RuntimeException exception) {
                probesPassed = false;
                fail(qaPlugin, "Failed to restore QA player inventory: " + exception);
            }
            try {
                if (classEntries != null) {
                    if (previousClassEntry == null) {
                        classEntries.remove(player.getUniqueId());
                    } else {
                        classEntries.put(player.getUniqueId(), previousClassEntry);
                    }
                }
            } catch (RuntimeException exception) {
                probesPassed = false;
                fail(qaPlugin, "Failed to restore QA ClassCache entry: " + exception);
            }
            try {
                removeQaDrops(raskol, player, previousDrops);
            } catch (RuntimeException exception) {
                probesPassed = false;
                fail(qaPlugin, "Failed to clean up QA installation drops: " + exception);
            }
        }

        if (probesPassed) {
            boolean cacheRestored = classEntries != null
                    && Objects.equals(previousClassEntry, classEntries.get(player.getUniqueId()));
            boolean inventoryRestored = player.isOnline()
                    && Arrays.equals(previousStorage, player.getInventory().getStorageContents());
            if (!cacheRestored || !inventoryRestored) {
                fail(qaPlugin, "QA state restoration assertion failed: cache="
                        + cacheRestored + ", inventory=" + inventoryRestored);
                return;
            }
            qaPlugin.getLogger().info(PASS + "TEST_PLAYER_STATE_RESTORED_PASS");
            qaPlugin.getLogger().info(PASS + "CLASS_BOOK_RUNTIME_PASS");
        }
    }

    private static void assertTabNavigation(JavaPlugin qaPlugin, Player player, ClassBook.Tab expected, int slot)
            throws ReflectiveOperationException {
        Inventory previous = player.getOpenInventory().getTopInventory();
        InventoryClickEvent event = dispatchClick(player, slot, ClickType.LEFT);
        require(event.isCancelled(), "Class Book navigation click was not cancelled");
        require(isBookOpen(player), "Class Book closed during navigation to " + expected);
        Inventory current = player.getOpenInventory().getTopInventory();
        require(current != previous, "Navigation did not replace the rendered inventory for " + expected);
        Field tabField = ClassBook.class.getDeclaredField("tab");
        tabField.setAccessible(true);
        require(tabField.get(current.getHolder()) == expected, "Navigation opened the wrong tab; expected " + expected);
        if (expected == ClassBook.Tab.SPECS) {
            for (int specSlot : new int[] {20, 22, 24}) {
                ItemStack card = current.getItem(specSlot);
                require(card != null && card.getType() != Material.BLACK_STAINED_GLASS_PANE,
                        "Specialization card was not rendered at slot " + specSlot);
            }
        } else if (expected == ClassBook.Tab.TALENTS) {
            ItemStack emptyTree = current.getItem(13);
            require(emptyTree != null && emptyTree.getType() == Material.BARRIER,
                    "Unselected specialization did not render the locked talent-tree state");
        }
        qaPlugin.getLogger().info(PASS + "TAB_PASS tab=" + expected);
    }

    private static void assertFullInventoryScrollDelivery(
            JavaPlugin qaPlugin, RaskolClasses raskol, Player player, Set<UUID> previousDrops) {
        InstallationType expected = InstallationType.WAR_BANNER;
        require(InstallationType.forClass(PlayerClass.WARRIOR) == expected,
                "Warrior installation mapping changed; scroll probe requires WAR_BANNER");

        ItemStack[] full = new ItemStack[player.getInventory().getStorageContents().length];
        for (int i = 0; i < full.length; i++) {
            full[i] = new ItemStack(Material.COBBLESTONE, 64);
        }
        player.getInventory().setStorageContents(full);

        ClassBook.open(raskol, player, ClassBook.Tab.ABILITIES);
        require(isBookOpen(player), "Abilities tab did not open for scroll overflow probe");
        InventoryClickEvent event = dispatchClick(player, SLOT_INSTALL, ClickType.RIGHT);
        require(event.isCancelled(), "Installation scroll click was not cancelled");

        Item delivered = null;
        for (Item item : player.getWorld().getEntitiesByClass(Item.class)) {
            if (!previousDrops.contains(item.getUniqueId())
                    && raskol.getInstallToken().readType(item.getItemStack()) == expected) {
                delivered = item;
                break;
            }
        }
        require(delivered != null, "Full inventory did not drop the installation scroll nearby");
        require(player.getUniqueId().equals(delivered.getOwner()),
                "Dropped installation scroll is not reserved for its requesting player");
        dispatchClick(player, SLOT_INSTALL, ClickType.RIGHT);
        long installationDropCount = player.getWorld().getEntitiesByClass(Item.class).stream()
                .filter(item -> !previousDrops.contains(item.getUniqueId()))
                .filter(item -> player.getUniqueId().equals(item.getOwner()))
                .filter(item -> raskol.getInstallToken().readType(item.getItemStack()) == expected)
                .count();
        require(installationDropCount == 1,
                "Repeated full-inventory click created a duplicate installation scroll");
        delivered.remove();
        qaPlugin.getLogger().info(PASS + "FULL_INVENTORY_SCROLL_DROPPED type=" + expected);
        qaPlugin.getLogger().info(PASS + "FULL_INVENTORY_DUPLICATE_BLOCK_PASS type=" + expected);

        AbilityDef ability = raskol.getAbilities().getBySlot(PlayerClass.WARRIOR, 1);
        require(ability != null, "Warrior ability slot 1 is unavailable for overflow probe");
        dispatchClick(player, 11, ClickType.RIGHT);
        Item abilityDrop = null;
        for (Item item : player.getWorld().getEntitiesByClass(Item.class)) {
            if (!previousDrops.contains(item.getUniqueId())
                    && player.getUniqueId().equals(item.getOwner())
                    && ability.id().equals(raskol.getTokens().readId(item.getItemStack()))) {
                abilityDrop = item;
                break;
            }
        }
        require(abilityDrop != null, "Full inventory did not drop the ability scroll nearby");
        dispatchClick(player, 11, ClickType.RIGHT);
        long abilityDropCount = player.getWorld().getEntitiesByClass(Item.class).stream()
                .filter(item -> !previousDrops.contains(item.getUniqueId()))
                .filter(item -> player.getUniqueId().equals(item.getOwner()))
                .filter(item -> ability.id().equals(raskol.getTokens().readId(item.getItemStack())))
                .count();
        require(abilityDropCount == 1, "Repeated full-inventory click created a duplicate ability scroll");
        abilityDrop.remove();
        qaPlugin.getLogger().info(PASS + "FULL_INVENTORY_ABILITY_SCROLL_DROPPED id=" + ability.id());
        qaPlugin.getLogger().info(PASS + "FULL_INVENTORY_DUPLICATE_BLOCK_PASS type=ABILITY");
    }

    private static InventoryClickEvent dispatchClick(Player player, int slot, ClickType click) {
        InventoryClickEvent event = new InventoryClickEvent(
                player.getOpenInventory(),
                InventoryType.SlotType.CONTAINER,
                slot,
                click,
                InventoryAction.NOTHING);
        Bukkit.getPluginManager().callEvent(event);
        return event;
    }

    private static ClassBook.Tab currentTab(Player player) throws ReflectiveOperationException {
        if (!isBookOpen(player)) {
            return null;
        }
        Field tabField = ClassBook.class.getDeclaredField("tab");
        tabField.setAccessible(true);
        return (ClassBook.Tab) tabField.get(player.getOpenInventory().getTopInventory().getHolder());
    }

    private static boolean isBookOpen(Player player) {
        return player.getOpenInventory().getTopInventory().getHolder() instanceof ClassBook;
    }

    private static Map<UUID, Object> classCacheEntries(RaskolClasses raskol) throws ReflectiveOperationException {
        Field cacheField = raskol.getClassProvider().getClass().getDeclaredField("cache");
        cacheField.setAccessible(true);
        Object cache = cacheField.get(raskol.getClassProvider());
        Field entriesField = cache.getClass().getDeclaredField("entries");
        entriesField.setAccessible(true);
        @SuppressWarnings("unchecked")
        Map<UUID, Object> entries = (Map<UUID, Object>) entriesField.get(cache);
        return entries;
    }

    private static void setClass(
            RaskolClasses raskol, Map<UUID, Object> entries, Player player, PlayerClass playerClass)
            throws ReflectiveOperationException {
        Class<?> entryType = Class.forName("dev.raskol.classes.classsystem.ClassCache$Entry");
        Constructor<?> constructor = entryType.getDeclaredConstructor(PlayerClass.class, long.class);
        constructor.setAccessible(true);
        Object entry = constructor.newInstance(playerClass, System.currentTimeMillis() + 60_000L);
        entries.put(player.getUniqueId(), entry);
        require(raskol.getClassProvider().getClassOf(player) == playerClass,
                "QA class cache did not resolve " + playerClass);
    }

    private static void seedPendingConfirmations(UUID playerId) throws ReflectiveOperationException {
        putSessionValue(SpecsTab.class, "RESET_ARM", playerId, System.currentTimeMillis());
        putSessionValue(TalentsTab.class, "RESET_ARM", playerId, System.currentTimeMillis());
        putSessionValue(TalentsTab.class, "NODE_RESET_ARM", playerId, "fire:inferno:1");
    }

    private static void putSessionValue(Class<?> owner, String fieldName, UUID playerId, Object value)
            throws ReflectiveOperationException {
        Field field = owner.getDeclaredField(fieldName);
        field.setAccessible(true);
        @SuppressWarnings("unchecked")
        Map<UUID, Object> values = (Map<UUID, Object>) field.get(null);
        values.put(playerId, value);
    }

    private static boolean hasPendingConfirmations(UUID playerId) throws ReflectiveOperationException {
        return containsSessionValue(SpecsTab.class, "RESET_ARM", playerId)
                || containsSessionValue(TalentsTab.class, "RESET_ARM", playerId)
                || containsSessionValue(TalentsTab.class, "NODE_RESET_ARM", playerId);
    }

    private static boolean containsSessionValue(Class<?> owner, String fieldName, UUID playerId)
            throws ReflectiveOperationException {
        Field field = owner.getDeclaredField(fieldName);
        field.setAccessible(true);
        @SuppressWarnings("unchecked")
        Map<UUID, Object> values = (Map<UUID, Object>) field.get(null);
        return values.containsKey(playerId);
    }

    private static void removeQaDrops(RaskolClasses raskol, Player player, Set<UUID> previousDrops) {
        if (raskol == null || player == null || !player.isOnline()) {
            return;
        }
        for (Item item : player.getWorld().getEntitiesByClass(Item.class)) {
            if (!previousDrops.contains(item.getUniqueId())
                    && (raskol.getInstallToken().readType(item.getItemStack()) == InstallationType.WAR_BANNER
                            || raskol.getTokens().readId(item.getItemStack()) != null)) {
                item.remove();
            }
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }

    private static void fail(JavaPlugin plugin, String message) {
        plugin.getLogger().severe("[RASKOL-CLASSBOOK-QA] CLASS_BOOK_RUNTIME_FAIL: " + message);
    }
}
