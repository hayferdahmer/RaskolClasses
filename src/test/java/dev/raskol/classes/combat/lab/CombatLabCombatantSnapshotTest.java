// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.combat.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import dev.raskol.classes.attribute.AttributeMath;
import dev.raskol.classes.attribute.PowerService;
import dev.raskol.classes.classsystem.PlayerClass;

@DisplayName("Combat Lab: combatant snapshot contract")
class CombatLabCombatantSnapshotTest {

    private static YamlConfiguration config;

    @BeforeAll
    static void loadProductionConfig() {
        config = YamlConfiguration.loadConfiguration(new File("src/main/resources/config.yml"));
    }

    @Test
    @DisplayName("all production classes produce finite snapshots at progression milestones")
    void snapshotsMatchProductionClassAndLevelDomain() {
        for (PlayerClass playerClass : PlayerClass.values()) {
            for (int level : new int[] {1, 15, 30, 45, 60}) {
                CombatLabCombatantSnapshot snapshot = CombatLabCombatantSnapshot.from(config, playerClass, level);
                assertTrue(Double.isFinite(snapshot.strength()));
                assertTrue(Double.isFinite(snapshot.agility()));
                assertTrue(Double.isFinite(snapshot.intellect()));
                assertTrue(Double.isFinite(snapshot.maxHealth()) && snapshot.maxHealth() > 0.0);
                assertTrue(Double.isFinite(snapshot.weaponPower()));
                assertTrue(Double.isFinite(snapshot.spellPower()));
                assertTrue(Double.isFinite(snapshot.healPower()));
            }
        }
    }

    @Test
    @DisplayName("snapshot repeats production AttributeService and PowerService formulas")
    void snapshotMatchesProductionAttributeAndPowerFormulas() {
        for (PlayerClass playerClass : PlayerClass.values()) {
            String path = "attributes.classes." + playerClass.name() + ".";
            for (int level : new int[] {1, 30, 60}) {
                CombatLabCombatantSnapshot snapshot = CombatLabCombatantSnapshot.from(config, playerClass, level);
                assertEquals(
                        config.getDouble(path + "base-str") + config.getDouble(path + "growth-str") * level,
                        snapshot.strength(),
                        1e-9);
                assertEquals(
                        config.getDouble(path + "base-agi") + config.getDouble(path + "growth-agi") * level,
                        snapshot.agility(),
                        1e-9);
                assertEquals(
                        config.getDouble(path + "base-int") + config.getDouble(path + "growth-int") * level,
                        snapshot.intellect(),
                        1e-9);

                boolean strengthMain = "STR".equalsIgnoreCase(config.getString(path + "main", ""));
                double expectedHp = AttributeMath.maxHp(
                        snapshot.strength(),
                        level,
                        strengthMain,
                        config.getDouble("attributes.hp.base-hp", 100.0),
                        config.getDouble("attributes.hp.per-str", 20.0),
                        config.getDouble("attributes.hp.per-level", 5.0),
                        config.getDouble("attributes.hp.main-str-bonus", 8.0));
                assertEquals(expectedHp, snapshot.maxHealth(), 1e-9);

                assertEquals(
                        PowerService.weaponPowerFormula(
                                config.getDouble(
                                        "attributes.power.base-wp." + playerClass.name(),
                                        defaultWeaponPower(playerClass)),
                                snapshot.strength(),
                                snapshot.agility(),
                                config.getDouble("attributes.power.str-to-wp", 1.5),
                                config.getDouble("attributes.power.agi-to-wp", 0.5)),
                        snapshot.weaponPower(),
                        1e-9);
                assertEquals(
                        PowerService.spellPowerFormula(
                                config.getDouble(
                                        "attributes.power.base-sp." + playerClass.name(),
                                        defaultSpellPower(playerClass)),
                                snapshot.intellect(),
                                config.getDouble("attributes.power.int-to-sp", 1.5)),
                        snapshot.spellPower(),
                        1e-9);
                assertEquals(
                        PowerService.healPowerFormula(
                                config.getDouble(
                                        "attributes.power.base-hpow." + playerClass.name(),
                                        defaultHealPower(playerClass)),
                                snapshot.intellect(),
                                config.getDouble("attributes.power.int-to-hpow", 1.4)),
                        snapshot.healPower(),
                        1e-9);
            }
        }
    }

    private static double defaultWeaponPower(PlayerClass playerClass) {
        return switch (playerClass) {
            case WARRIOR, ROGUE -> 30.0;
            case HUNTER -> 35.0;
            case MAGE, WARLOCK -> 5.0;
            case PRIEST -> 10.0;
        };
    }

    private static double defaultSpellPower(PlayerClass playerClass) {
        return switch (playerClass) {
            case WARRIOR, HUNTER, ROGUE -> 5.0;
            case MAGE -> 30.0;
            case PRIEST -> 25.0;
            case WARLOCK -> 40.0;
        };
    }

    private static double defaultHealPower(PlayerClass playerClass) {
        return switch (playerClass) {
            case MAGE -> 15.0;
            case PRIEST -> 25.0;
            case WARRIOR, HUNTER, ROGUE, WARLOCK -> 0.0;
        };
    }
}
