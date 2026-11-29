# © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
# SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
"""Общая проверка JSON-документов по JSON Schema Draft 2020-12."""

from __future__ import annotations

import argparse
import json
from pathlib import Path
from typing import Any

from jsonschema import Draft202012Validator, FormatChecker


SCHEMA_DIR = Path(__file__).with_name("schemas")
SCHEMA_FILES = (
    "combat-lab-report.schema.json",
    "combat-lab-probe-report.schema.json",
    "combat-lab-equipment-report.schema.json",
)


class JsonSchemaValidationError(ValueError):
    pass


def load_schema(schema_path: Path) -> dict[str, Any]:
    try:
        schema = json.loads(schema_path.read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError) as exc:
        raise JsonSchemaValidationError(f"Не удалось прочитать JSON Schema {schema_path}: {exc}") from exc
    if not isinstance(schema, dict):
        raise JsonSchemaValidationError(f"{schema_path}: корень JSON Schema должен быть объектом")
    try:
        Draft202012Validator.check_schema(schema)
    except Exception as exc:
        raise JsonSchemaValidationError(f"Некорректная JSON Schema {schema_path}: {exc}") from exc
    return schema


def validate_document(document: Any, schema_path: Path) -> None:
    schema = load_schema(schema_path)
    validator = Draft202012Validator(schema, format_checker=FormatChecker())
    errors = sorted(
        validator.iter_errors(document),
        key=lambda error: (list(map(str, error.absolute_path)), error.message),
    )
    if errors:
        first = errors[0]
        location = ".".join(map(str, first.absolute_path)) or "$"
        raise JsonSchemaValidationError(f"{location}: {first.message} (ошибок: {len(errors)})")


def validate_all_schemas() -> int:
    for filename in SCHEMA_FILES:
        load_schema(SCHEMA_DIR / filename)
        print(f"JSON Schema valid: {filename} (Draft 2020-12)")
    return 0


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check-schemas", action="store_true", help="проверить все JSON Schema")
    parser.add_argument("--schema", type=Path, help="путь к JSON Schema")
    parser.add_argument("--report", type=Path, help="путь к JSON-отчёту")
    args = parser.parse_args()
    if args.check_schemas:
        return validate_all_schemas()
    if args.schema is None or args.report is None:
        parser.error("укажите --check-schemas либо оба аргумента --schema и --report")
    try:
        document = json.loads(args.report.read_text(encoding="utf-8"))
        validate_document(document, args.schema)
    except (OSError, json.JSONDecodeError, JsonSchemaValidationError) as exc:
        parser.exit(1, f"JSON Schema validation failed: {exc}\n")
    print(f"JSON Schema validation passed: {args.report}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
