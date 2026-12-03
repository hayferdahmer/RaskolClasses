// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.hook;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Проверки неизменяемости опубликованных снимков PlaceholderAPI. */
@DisplayName("PlaceholderSnapshot: immutable published values")
class PlaceholderSnapshotTest {

    @Test
    @DisplayName("снимок не меняется при последующем изменении исходной карты")
    void snapshotCopiesSourceMaps() {
        Map<String, String> raskol = new HashMap<>();
        raskol.put("hp", "125");
        Map<String, String> crown = new HashMap<>();
        crown.put("faction", "rassvet");

        PlaceholderSnapshot snapshot = new PlaceholderSnapshot(raskol, crown);
        raskol.put("hp", "1");
        crown.put("faction", "valradis");

        assertEquals("125", snapshot.raskolValue("hp"));
        assertEquals("rassvet", snapshot.crownValue("faction"));
    }

    @Test
    @DisplayName("опубликованные карты нельзя изменить через снимок")
    void snapshotMapsAreUnmodifiable() {
        Map<String, String> raskol = Map.of("level", "10");
        Map<String, String> crown = Map.of("crown", "Рассвет");
        PlaceholderSnapshot snapshot = new PlaceholderSnapshot(raskol, crown);

        assertUnmodifiable(snapshot.raskolValues());
        assertUnmodifiable(snapshot.crownValues());
    }

    @Test
    @DisplayName("неизвестный параметр не подменяется значением")
    void unknownParameterReturnsNull() {
        Map<String, String> raskol = Map.of("level", "10");
        Map<String, String> crown = Map.of("crown", "Рассвет");
        PlaceholderSnapshot snapshot = new PlaceholderSnapshot(raskol, crown);

        assertNull(snapshot.raskolValue("unknown"));
        assertNull(snapshot.crownValue("unknown"));
    }

    @Test
    @DisplayName("снимок прогрессии публикует уровень, текущий XP и остаток до следующего уровня")
    void progressionSnapshotPublishesXpValues() {
        var progression = new dev.raskol.classes.character.progression.CharacterExperienceService.ProgressSnapshot(
                12, 345L, java.util.OptionalLong.of(67L));

        Map<String, String> values = PlaceholderSnapshotService.progressionValues(progression);

        assertEquals("12", values.get("level"));
        assertEquals("345", values.get("xp"));
        assertEquals("67", values.get("xp_to_next"));
    }

    @Test
    @DisplayName("на максимальном уровне XP до следующего уровня равен нулю")
    void progressionSnapshotPublishesZeroXpToNextAtLevelCap() {
        var progression = new dev.raskol.classes.character.progression.CharacterExperienceService.ProgressSnapshot(
                60, 0L, java.util.OptionalLong.empty());

        Map<String, String> values = PlaceholderSnapshotService.progressionValues(progression);

        assertEquals("60", values.get("level"));
        assertEquals("0", values.get("xp_to_next"));
    }

    private static void assertUnmodifiable(Map<String, String> values) {
        assertThrows(UnsupportedOperationException.class, values::clear);
    }
}
