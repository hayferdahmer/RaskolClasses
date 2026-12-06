// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.combat.lab;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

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
                CombatLabCombatantSnapshot snapshot =
                        CombatLabCombatantSnapshot.from(config, playerClass, level);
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
}
