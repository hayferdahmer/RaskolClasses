#!/usr/bin/env python3
# © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
# SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
"""Проверяет боевой diff и наличие актуальных тестов для затронутых контрактов."""

from __future__ import annotations

import os
import re
import subprocess
import sys

COMBAT_PREFIXES = (
    "src/main/java/dev/raskol/classes/combat/",
    "src/main/java/dev/raskol/classes/ability/",
    "src/main/java/dev/raskol/classes/attribute/",
    "src/main/java/dev/raskol/classes/pet/",
    "src/main/java/dev/raskol/classes/resource/",
    "src/main/java/dev/raskol/classes/cc/",
    "src/main/java/dev/raskol/classes/spec/",
    "src/main/java/dev/raskol/classes/install/",
    "src/main/java/dev/raskol/classes/selftest/",
    "src/main/resources/kits/",
    "src/main/resources/talents/",
)
COMBAT_FILES = {"src/main/resources/config.yml", "src/main/resources/items.yml"}
TEST_PREFIX = "src/test/java/"
SELFTEST_PREFIX = "src/main/java/dev/raskol/classes/selftest/"
# Explicit production-contract -> test evidence mappings for contracts whose
# authoritative tests intentionally live in broader/domain-specific suites.
CONTRACT_TEST_MAP = {
    "src/main/java/dev/raskol/classes/spec/model/Spec2Tree.java": (
        "src/test/java/dev/raskol/classes/spec/model/Spec2TreeTest.java",
    ),
    "src/main/java/dev/raskol/classes/spec/storage/Spec2Storage.java": (
        "src/test/java/dev/raskol/classes/spec/storage/Spec2StorageAsyncTest.java",
        "src/test/java/dev/raskol/classes/spec/storage/Spec2StorageMigrationTest.java",
    ),
}

RESOURCE_TEST_HINTS = {
    "src/main/resources/config.yml": ("config",),
    "src/main/resources/items.yml": ("item",),
}


def is_combat_path(path: str) -> bool:
    return path.startswith(COMBAT_PREFIXES) or path in COMBAT_FILES


def is_test_path(path: str) -> bool:
    return path.startswith(TEST_PREFIX) or path.startswith(SELFTEST_PREFIX)


def test_paths_at_head() -> list[str]:
    """Возвращает все актуальные unit/self tests, существующие в проверяемом HEAD."""
    result = subprocess.run(
        [
            "git", "ls-tree", "-r", "--name-only", "HEAD", "--",
            TEST_PREFIX.rstrip("/"),
            SELFTEST_PREFIX.rstrip("/"),
        ],
        check=False, capture_output=True, text=True,
    )
    if result.returncode:
        raise RuntimeError(f"Не удалось перечислить тесты в HEAD: {result.stderr.strip()}")
    return sorted(path for path in result.stdout.splitlines() if is_test_path(path))


def matching_test_exists(source_path: str, test_paths: set[str]) -> bool:
    mapped_tests = CONTRACT_TEST_MAP.get(source_path)
    if mapped_tests is not None:
        return any(path in test_paths for path in mapped_tests)

    if source_path.startswith(SELFTEST_PREFIX):
        return any(path.startswith(SELFTEST_PREFIX) or path.startswith(TEST_PREFIX) for path in test_paths)
    if source_path.startswith("src/main/java/"):
        source_name = source_path.rsplit("/", 1)[-1].removesuffix(".java").lower()
        expected_names = {source_name + "test", source_name + "tests", "test" + source_name}
        for path in test_paths:
            if not path.startswith(TEST_PREFIX) or not path.lower().endswith(".java"):
                continue
            test_name = path.rsplit("/", 1)[-1].removesuffix(".java").lower()
            if test_name in expected_names:
                return True
        return False

    hints = RESOURCE_TEST_HINTS.get(source_path)
    if hints is None and source_path.startswith("src/main/resources/kits/"):
        hints = ("kit",)
    if hints is None and source_path.startswith("src/main/resources/talents/"):
        hints = ("talent",)
    return bool(hints) and any(
        any(hint in path.lower() for hint in hints)
        for path in test_paths
    )


def changed_files(base: str, head: str, event_name: str) -> list[str]:
    """Возвращает оба пути rename и сохраняет удалённые пути для аудита."""
    if not head:
        raise ValueError("Не удалось определить HEAD SHA для анализа боевого diff.")
    if not base or set(base) == {"0"}:
        base = subprocess.run(
            ["git", "hash-object", "-t", "tree", "/dev/null"],
            check=True, capture_output=True, text=True,
        ).stdout.strip()
    revision = f"{base}...{head}" if event_name == "pull_request" else f"{base} {head}"
    result = subprocess.run(
        ["git", "diff", "--name-status", "-M", *revision.split()],
        check=False, capture_output=True, text=True,
    )
    if result.returncode:
        raise RuntimeError(f"git diff завершился с ошибкой: {result.stderr.strip()}")

    paths = set()
    for line in result.stdout.splitlines():
        fields = line.split("\t")
        if not fields:
            continue
        status = fields[0]
        if status.startswith(("R", "C")):
            if len(fields) != 3:
                raise RuntimeError(f"Некорректная запись rename/copy в git diff: {line}")
            paths.update((fields[1], fields[2]))
        elif status.startswith(("A", "M", "T", "D")):
            if len(fields) != 2:
                raise RuntimeError(f"Некорректная запись изменения в git diff: {line}")
            paths.add(fields[1])
    return sorted(paths)


def audit(combat_paths: list[str], test_paths: list[str]) -> list[str]:
    tests = set(test_paths)
    failures = []
    for source in combat_paths:
        if not matching_test_exists(source, tests):
            failures.append(f"{source}: нет актуального сопровождающего теста в соответствующем контракте")
    return failures


def main() -> int:
    try:
        changed = changed_files(
            os.environ.get("BASE_SHA", ""),
            os.environ.get("HEAD_SHA", ""),
            os.environ.get("EVENT_NAME", ""),
        )
        # Боевые пути не фильтруются по наличию в HEAD: удаление также требует аудита.
        combat = [path for path in changed if is_combat_path(path)]
        tests = test_paths_at_head()
    except (ValueError, RuntimeError) as exc:
        print(f"::error::{exc}")
        return 2
    combat_changed = [path for path in changed if is_combat_path(path)]
    test_changed = [path for path in changed if is_test_path(path)]
    output_path = os.environ.get("GITHUB_OUTPUT")
    if output_path:
        with open(output_path, "a", encoding="utf-8") as output:
            output.write(f"combat_changed={'true' if combat_changed else 'false'}\n")
            output.write(f"tests_changed={'true' if test_changed else 'false'}\n")
            output.write(f"combat_file_count={len(combat_changed)}\n")
            output.write(f"test_file_count={len(test_changed)}\n")
    print(f"Изменённых путей: {len(changed)}")
    print(f"Боевых путей (включая удалённые/переименованные): {len(combat_changed)}")
    print(f"Актуальных тестовых файлов: {len(tests)}")
    if not combat_changed:
        print("Боевые изменения не обнаружены: Arena-контракт проверен, статистический прогон не заявляется.")
        return 0
    failures = audit(combat, tests)
    if failures:
        for failure in failures:
            print(f"::error::{failure}")
        return 1
    print("Для каждого изменённого боевого контракта найден актуальный сопровождающий тест.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
