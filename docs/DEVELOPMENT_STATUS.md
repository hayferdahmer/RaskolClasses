# Текущий статус разработки

**Срез:** 2026-12-03  
**Основная ветка:** `main` · **HEAD:** `21d713793adbbd15e6e223ba000542c4c339def2`  
**Релизная ветка:** `release/1.16.0` · подготовка кандидата релиза  
**Версия main:** `1.16.0-SNAPSHOT` · **Версия кандидата в релизной ветке:** `1.16.0`  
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

В Forge прошли Build & Test (Java 25), Quality Gate (Spotless + SpotBugs) и изолированный Paper 26.2 Watchtower. RIPS Official Signing Check и Signed Release Publication в обычном push-контексте были пропущены ожидаемо: они не являются доказательством подписания релизного артефакта.

## Фактическое состояние RPG Foundation

| Направление | Состояние | Релизный контроль |
|---|---|---|
| Character progression | Уровни 1–60, PvE XP, квестовый reward ledger, admin-команды | Регрессия и интеграционные сценарии кандидата |
| Unified storage | `characters.yml` schema v3: прогрессия, Spec 2.0 и reward ledger | Migration matrix, backup/rollback, отказ записи |
| Spec 2.0 storage | `Spec2Storage` — совместимый фасад; legacy migration интегрирована | Подтвердить сохранность на release candidate |
| XP placeholders | `%raskolclasses_xp%`, `%raskolclasses_xp_to_next%` | Проверить packaged plugin metadata и runtime |
| Class Lock | Базовая реализация интегрирована | Live-validation относится к 1.16.1 |
| Soul Tome & Equipment | Следующий функциональный этап | Release train относит завершение к 1.16.4 |

## Подготовка кандидата 1.16.0

Создана отдельная ветка `release/1.16.0` от main SHA `21d713793adbbd15e6e223ba000542c4c339def2`.

В релизной ветке:
- Maven-версия переключена с `1.16.0-SNAPSHOT` на `1.16.0`; `finalName` формирует `raskol-classes-1.16.0.jar`.
- `plugin.yml` сохраняет Maven resource filtering: `version: ${project.version}`; итоговое значение проверяется в собранном JAR.
- Changelog разделяет уже включённый объём кандидата 1.16.0 и незавершённые изменения Unreleased.
- `main` не изменяется и остаётся на `1.16.0-SNAPSHOT`.

Draft PR и все проверки release branch должны быть привязаны к одному точному HEAD SHA. Изменения в production-формулах, коэффициентах и балансе не входят в релизную подготовку.

## Оставшиеся gates до официальной публикации

1. Проверить diff кандидата и согласованность Maven version, changelog, plugin metadata и release-документации.
2. Дождаться PASS всех применимых PR workflows на одном SHA, включая Build & Test, Quality Gate, Watchtower, Arena, Sentinel и Archivist.
3. Подтвердить RIPS release signing policy и выполнить предусмотренную signing-verification процедуру.
4. Проверить итоговый JAR: имя, версию внутри `plugin.yml`, состав, build identity, подпись и SHA-256.
5. Провести отдельный live smoke test на Paper 26.2 + Java 25. CI Watchtower является изолированной средой и не заменяет проверку владельца сервера.

**Запрет до отдельного подтверждения:** не создавать тег `v1.16.0`, GitHub Release и не публиковать официальный JAR. Слияние релизного PR также требует отдельного разрешения.

## Правило обновления

После каждого значимого изменения фиксировать точный HEAD SHA, PR state, run ID и conclusion каждого CI-контура. Не смешивать доказательства разных SHA; не объявлять DEVELOPMENT artifact официальным.
