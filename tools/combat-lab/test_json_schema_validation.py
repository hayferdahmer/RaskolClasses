# © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
# SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
import unittest

from json_schema_validation import (
    JsonSchemaValidationError,
    SCHEMA_DIR,
    SCHEMA_FILES,
    load_schema,
    validate_document,
)


class JsonSchemaValidationTests(unittest.TestCase):
    def test_all_report_schemas_are_valid_draft_2020_12(self):
        for filename in SCHEMA_FILES:
            with self.subTest(schema=filename):
                self.assertIsInstance(load_schema(SCHEMA_DIR / filename), dict)

    def test_probe_schema_rejects_unknown_top_level_properties(self):
        with self.assertRaises(JsonSchemaValidationError):
            validate_document(
                {"unexpected": True},
                SCHEMA_DIR / "combat-lab-probe-report.schema.json",
            )

    def test_probe_schema_rejects_invalid_timestamp_format(self):
        document = {
            "schema_version": "1.0",
            "report_type": "combat-lab-probe-report",
            "simulator_version": "test",
            "scenario_set": "pvp-unarmed-melee-probe-v1",
            "simulation_scope": "schema test",
            "source_commit": "a" * 40,
            "seed": 1,
            "iterations_per_scenario": 1200,
            "generated_at": "not-a-timestamp",
            "scenarios": [{
                "scenario_id": "schema-test",
                "mode": "pvp",
                "sample_count": 1200,
                "invariant_violations": [],
                "metrics": {
                    "win_rate": {"value": 0.5, "ci95_low": 0.4, "ci95_high": 0.6, "ci95_method": "wilson"},
                    "ttk_median_seconds": {"value": 10, "ci95_low": 9, "ci95_high": 11, "ci95_method": "bootstrap_percentile"},
                    "dps_mean": {"value": 10, "ci95_low": 9, "ci95_high": 11, "ci95_method": "bootstrap_percentile"},
                    "hps_mean": {"value": 1, "ci95_low": 0.9, "ci95_high": 1.1, "ci95_method": "bootstrap_percentile"},
                    "crit_rate": {"value": 0.1, "ci95_low": 0.08, "ci95_high": 0.12, "ci95_method": "wilson"},
                    "avoidance_rate": {"value": 0.2, "ci95_low": 0.18, "ci95_high": 0.22, "ci95_method": "wilson"}
                }
            }],
        }
        with self.assertRaisesRegex(JsonSchemaValidationError, "generated_at"):
            validate_document(document, SCHEMA_DIR / "combat-lab-probe-report.schema.json")

    def test_equipment_schema_rejects_invalid_attack_type(self):
        document = {
            "schema_version": "1.0",
            "report_type": "combat-lab-equipment-report",
            "simulator_version": "test",
            "scenario_set": "pvp-equipment-auto-attack-v1",
            "simulation_scope": "schema test",
            "source_commit": "a" * 40,
            "seed": 1,
            "iterations_per_scenario": 1200,
            "generated_at": "2026-11-28T00:00:00Z",
            "loaded_item_definitions": 1,
            "rarity": "EPIC",
            "scenarios": [{
                "scenario_id": "test",
                "mode": "pvp",
                "sample_count": 1200,
                "invariant_violations": [],
                "equipment": {
                    "first_items": ["sword"],
                    "second_items": ["staff"],
                    "first_weapon_type": "SWORD",
                    "second_weapon_type": "STAFF",
                    "first_attack_type": "INVALID",
                    "second_attack_type": "MAGIC",
                    "first_mastery": 1.0,
                    "second_mastery": 1.0,
                },
                "metrics": {},
            }],
        }
        with self.assertRaises(JsonSchemaValidationError):
            validate_document(document, SCHEMA_DIR / "combat-lab-equipment-report.schema.json")


if __name__ == "__main__":
    unittest.main()
