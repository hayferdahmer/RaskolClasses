# © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
# SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
"""Регрессионные тесты diff-аудитора Arena."""

import subprocess
import unittest
from unittest.mock import patch

from check_combat_diff import (
    audit, changed_files, is_combat_path, is_test_path, matching_test_exists, test_paths_at_head,
)


class CombatDiffAuditTests(unittest.TestCase):
    def test_combat_packages_are_detected(self):
        self.assertTrue(is_combat_path("src/main/java/dev/raskol/classes/combat/DamageService.java"))
        self.assertTrue(is_combat_path("src/main/resources/items.yml"))
        self.assertFalse(is_combat_path("src/main/java/dev/raskol/classes/gui/Menu.java"))

    def test_test_paths_include_unit_tests_and_selftests(self):
        self.assertTrue(is_test_path("src/test/java/dev/raskol/classes/combat/DamageServiceTest.java"))
        self.assertTrue(is_test_path("src/main/java/dev/raskol/classes/selftest/CombatSelftest.java"))

    def test_exact_class_test_covers_java_source(self):
        source = "src/main/java/dev/raskol/classes/combat/DamageService.java"
        tests = {"src/test/java/dev/raskol/classes/combat/DamageServiceTest.java"}
        self.assertTrue(matching_test_exists(source, tests))
        self.assertEqual([], audit([source], list(tests)))

    def test_unrelated_test_in_same_package_does_not_cover_source(self):
        source = "src/main/java/dev/raskol/classes/combat/DamageService.java"
        tests = ["src/test/java/dev/raskol/classes/combat/OtherCombatServiceTest.java"]
        self.assertFalse(matching_test_exists(source, set(tests)))
        self.assertEqual(1, len(audit([source], tests)))

    def test_test_in_unrelated_package_does_not_cover_source(self):
        source = "src/main/java/dev/raskol/classes/combat/DamageService.java"
        tests = ["src/test/java/dev/raskol/classes/gui/MenuTest.java"]
        self.assertEqual(1, len(audit([source], tests)))

    def test_test_inventory_comes_from_all_tracked_tests_at_head(self):
        output = (
            "src/test/java/dev/raskol/classes/combat/DamageServiceTest.java\n"
            "src/test/java/dev/raskol/classes/spec/model/Spec2TreeTest.java\n"
        )
        with patch(
            "check_combat_diff.subprocess.run",
            return_value=subprocess.CompletedProcess([], 0, stdout=output, stderr=""),
        ) as run:
            self.assertEqual(
                [
                    "src/test/java/dev/raskol/classes/combat/DamageServiceTest.java",
                    "src/test/java/dev/raskol/classes/spec/model/Spec2TreeTest.java",
                ],
                test_paths_at_head(),
            )
        self.assertIn("ls-tree", run.call_args.args[0])

    def test_test_inventory_failure_blocks_audit(self):
        with patch(
            "check_combat_diff.subprocess.run",
            return_value=subprocess.CompletedProcess([], 1, stdout="", stderr="git failure"),
        ):
            with self.assertRaises(RuntimeError):
                test_paths_at_head()

    def test_spec2_tree_uses_explicit_existing_contract_test(self):
        source = "src/main/java/dev/raskol/classes/spec/model/Spec2Tree.java"
        tests = {"src/test/java/dev/raskol/classes/spec/model/Spec2TreeTest.java"}
        self.assertTrue(matching_test_exists(source, tests))
        self.assertEqual([], audit([source], list(tests)))

    def test_spec2_storage_uses_async_and_migration_test_evidence(self):
        source = "src/main/java/dev/raskol/classes/spec/storage/Spec2Storage.java"
        tests = {
            "src/test/java/dev/raskol/classes/spec/storage/Spec2StorageAsyncTest.java",
            "src/test/java/dev/raskol/classes/spec/storage/Spec2StorageMigrationTest.java",
        }
        self.assertTrue(matching_test_exists(source, tests))
        self.assertFalse(
            matching_test_exists(
                source,
                {"src/test/java/dev/raskol/classes/spec/storage/Spec2StorageAsyncTest.java"},
            ),
            "both async-storage and migration evidence are required",
        )
        self.assertFalse(matching_test_exists(source, {"src/test/java/dev/raskol/classes/spec/storage/OtherTest.java"}))

    def test_deleted_combat_source_remains_in_audit(self):
        deleted = "src/main/java/dev/raskol/classes/combat/DamageService.java"
        self.assertTrue(is_combat_path(deleted))
        self.assertEqual(1, len(audit([deleted], [])))

    def test_git_diff_preserves_deleted_paths(self):
        output = "D\tsrc/main/java/dev/raskol/classes/combat/DamageService.java\n"
        with patch("check_combat_diff.subprocess.run", return_value=subprocess.CompletedProcess([], 0, stdout=output, stderr="")):
            self.assertEqual(
                ["src/main/java/dev/raskol/classes/combat/DamageService.java"],
                changed_files("base", "head", "pull_request"),
            )

    def test_git_diff_includes_both_sides_of_rename(self):
        old = "src/main/java/dev/raskol/classes/combat/DamageService.java"
        new = "src/main/java/dev/raskol/classes/combat/DamageResolver.java"
        output = f"R100\t{old}\t{new}\n"
        with patch("check_combat_diff.subprocess.run", return_value=subprocess.CompletedProcess([], 0, stdout=output, stderr="")):
            self.assertEqual(sorted([old, new]), changed_files("base", "head", "pull_request"))

    def test_rename_out_of_combat_scope_still_audits_old_combat_path(self):
        old = "src/main/java/dev/raskol/classes/combat/DamageService.java"
        new = "src/main/java/dev/raskol/classes/gui/DamageService.java"
        output = f"R100\t{old}\t{new}\n"
        with patch("check_combat_diff.subprocess.run", return_value=subprocess.CompletedProcess([], 0, stdout=output, stderr="")):
            changed = changed_files("base", "head", "pull_request")
        combat = [path for path in changed if is_combat_path(path)]
        self.assertEqual([old], combat)

    def test_resource_change_requires_domain_specific_test(self):
        resource = "src/main/resources/items.yml"
        self.assertEqual(1, len(audit([resource], [])))
        self.assertEqual(1, len(audit([resource], ["src/test/java/dev/raskol/classes/config/ConfigTest.java"])))
        self.assertEqual([], audit([resource], ["src/test/java/dev/raskol/classes/item/ItemConfigLoaderTest.java"]))

    def test_kit_and_talent_resources_require_matching_tests(self):
        self.assertEqual(
            1,
            len(audit(["src/main/resources/kits/warrior.yml"], ["src/test/java/dev/raskol/classes/item/ItemTest.java"])),
        )
        self.assertEqual(
            [],
            audit(["src/main/resources/talents/warrior.yml"], ["src/test/java/dev/raskol/classes/talent/TalentConfigTest.java"]),
        )

    def test_no_combat_changes_is_a_valid_noop(self):
        self.assertEqual([], audit([], []))


if __name__ == "__main__":
    unittest.main()
