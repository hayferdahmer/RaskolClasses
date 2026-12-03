# Текущий статус разработки

**Срез:** 2026-12-03  
**Основная ветка:** `main` · **HEAD:** `21d713793adbbd15e6e223ba000542c4c339def2`  
**Релизная ветка:** `release/1.16.0` · **PR:** [#110](https://github.com/hayferdahmer/RaskolClasses/pull/110) (Draft, open, не слит)  
**Кандидат HEAD:** `b1141411a8ab0bf0511f1cdc12844a06dfd62650`  
**Версия main:** `1.16.0-SNAPSHOT` · **Версия кандидата:** `1.16.0`  
**Последний официальный релиз:** `v1.15.8`

## Mainline — подтверждённое состояние

Интегрированы:
- PR #97 — `bd6ea3ef1f7373a77298591a7c0a15df7137e5a4`.
- PR #105 — `85685f27f134a1b5d39ab683f7491bf1cd52236b`.
- PR #108 — `21d713793adbbd15e6e223ba000542c4c339def2`.

Все пять post-merge workflows прошли на одном SHA `21d713793adbbd15e6e223ba000542c4c339def2`:

| Контур | Run ID | Результат |
|---|---:|---|
| RASKOL Forge — Build & Release | 47057878296 | success |
| RASKOL Arena — Combat CI Guard | 47057878186 | success |
| RASKOL Chronicle — Live Badges | 47057878189 | success |
| RASKOL Sentinel — RIPS Security | 47057878198 | success |
| RASKOL Archivist — Storage Integrity CI | 47057878149 | success |

## Release candidate 1.16.0 — проверенное состояние

Все результаты ниже относятся к release candidate HEAD `b1141411a8ab0bf0511f1cdc12844a06dfd62650`, а не к main:

| Контур | Run ID | Результат |
|---|---:|---|
| RASKOL Forge — Build & Test, Quality Gate, Paper 26.2 Watchtower | 47060018470 | PASS |
| RASKOL Arena — Combat CI Guard | 47060018537 | PASS |
| RASKOL Sentinel — RIPS Security | 47060018382 | PASS |
| RASKOL Archivist — Storage Integrity | 47060018427 | PASS |
| RIPS Official Signing Check | 47060595081 · job 144101040884 | PASS |

Forge подтвердил Maven verify, packaged `plugin.yml: version: 1.16.0`, release artifact metadata и загрузку build/coverage artifacts. Maven: 877 тестов, 0 failures, 0 errors, 0 skipped. Quality Gate: Spotless и SpotBugs без находок. Paper 26.2 Watchtower прошёл в изолированной среде CI.

RIPS signing-verification сформировал подписанный OFFICIAL verification JAR. Actions artifact: `raskol-classes-1.16.0-official-verification`, ID `15698525535`. SHA-256 JAR:

```text
376bf659401c7bfc3c7a6da884f7fd4b3806a9ddb5bbd5e569c9643a3e253d95
```

Это временный verification artifact, а не опубликованный GitHub Release asset.

## Фактическое состояние RPG Foundation

| Направление | Состояние | Релизный контроль |
|---|---|---|
| Character progression | Уровни 1–60, PvE XP, квестовый reward ledger, admin-команды | Включено в кандидата; CI PASS |
| Unified storage | `characters.yml` schema v3: прогрессия, Spec 2.0 и reward ledger | Migration/storage CI PASS |
| Spec 2.0 storage | `Spec2Storage` — совместимый фасад; legacy migration интегрирована | Storage Integrity PASS |
| XP placeholders | `%raskolclasses_xp%`, `%raskolclasses_xp_to_next%` | Packaged metadata и build проверены |
| Class Lock | Базовая реализация интегрирована | Live-validation относится к 1.16.1 |
| Soul Tome & Equipment | Следующий функциональный этап | Release train относит завершение к 1.16.4 |

## Оставшийся gate 1.16.0

- [ ] Провести live smoke test подписанного OFFICIAL verification JAR на реальном Paper 26.2 + Java 25 сервере владельца.
- [ ] Подтвердить стартовый RIPS `VERIFIED` и runtime-переход `RUNNING → VERIFIED`; сохранить лог и сверить SHA-256.
- [ ] После smoke test выполнить финальное ревью и отдельно получить разрешения на перевод PR в Ready, merge, создание тега и публикацию.

**Запрет до отдельных подтверждений:** PR #110 остаётся Draft; не переводить его в Ready и не сливать. Не создавать тег `v1.16.0`, GitHub Release и не публиковать production JAR. `main` не изменять.

## Правило обновления

После каждого значимого изменения фиксировать точный HEAD SHA, PR state, run ID и conclusion каждого CI-контура. Не смешивать доказательства разных SHA; не объявлять DEVELOPMENT artifact официальным.
