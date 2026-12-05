# Текущий статус разработки

**Срез:** 2026-12-05  
**Платформа:** Paper 26.2 + Java 25  
**main HEAD:** `21d713793adbbd15e6e223ba000542c4c339def2`  
**release/1.16.0 HEAD:** `8e687e4a4ebf7feabcc9460591ed990b5666d78b`

## Сводка

- `main` и `release/1.16.0` — разные линии; PR #112 объединён в release/1.16.0, но не переносит изменения автоматически в main.
- PR #110 остаётся Draft; его base/head/ancestry и diff нельзя менять без отдельного решения.
- 1.16.0 verification artifact прошёл официальный signing verification на release HEAD; публичный tag/GitHub Release/deployment не создавались.
- Согласованный новый scope фиксируется в [ROADMAP.md](ROADMAP.md) и [DECISIONS.md](DECISIONS.md); перечисленные там будущие функции не считаются реализованными.

## 1.16.0 release candidate evidence

На commit `8e687e4a4ebf7feabcc9460591ed990b5666d78b`:
- Forge run #4744, attempt 2: Build & Test — PASS.
- Quality Gate — PASS.
- Watchtower Paper 26.2 Runtime — PASS.
- RIPS Official Signing Check — PASS.
- Signed Release Publication — SKIPPED штатно, так как tag/public release не запрашивались.
- Artifact: `raskol-classes-1.16.0-official-verification`, artifact ID `15880832667`.
- ZIP SHA-256: `c417296e460a2b5ad8074fcb92de1f003415b4afc69604191cf811e8b20e12f2`.
- JAR SHA-256: `eb0f5c208da37948998ca0895f8ee9521deb2109ab7e093d3aa8fd4732619a31`.
- Manifest: 639 entries verified; Ed25519 signature valid; `build.type=OFFICIAL`; version 1.16.0.

Artifact verification не заменяет окончательное решение о публичном релизе и не является live-server smoke test. Не утверждать, что JAR развёрнут на production.

## Состояние функциональных направлений

| Направление | Подтверждённое состояние | Следующий патч/контроль |
|---|---|---|
| RPG progression / XP | Базовая прогрессия 1–60, PvE XP, quest reward ledger и placeholders присутствуют | 1.16.0 release gate и регрессия |
| AuraSkills separation | AuraSkills не является источником XP/level | Проверить отсутствие остаточных runtime dependencies при release audit |
| Character storage | `characters.yml` schema v3 и migration foundation присутствуют | Проверить migration matrix, recovery и один-SHA Archivist evidence |
| Class Lock | Базовая реализация присутствует | 1.16.1 live validation и hardening |
| Spec 2.0 | Базовая интеграция; PR #112 в release исправляет отдельные spec/indicator defects | 1.16.1/1.16.2 full lifecycle |
| Talent nodes | 20 узлов ранее зафиксированы как disabled; каждый требует полной реализации и тестов | 1.16.2 |
| Class Book | Существующие вкладки есть; согласованная навигация и GUI audit не завершены | 1.16.1 |
| Ability/talent descriptions | Согласована целевая модель; unified player-facing source не подтверждён | 1.16.3 |
| Warlock Black Mass | Старый эффект в исходниках требует замены согласно новому решению | 1.16.4 |
| Damage Indicators | Базовый Paper TextDisplay; полная кастомизация/60-min stats/Plus integration не подтверждены | 1.16.5 |
| Equipment / sets | Базовая вкладка экипировки существует; полный аудит и 18 sets не подтверждены | 1.16.6 |
| Plus | Subscription service и базовое хранение существуют; единая entitlement integration и rename ещё требуются | 1.16.7 |
| Personal build library | Полный согласованный lifecycle не подтверждён | 1.16.7 |
| Public build community | Полная SQLite community система не подтверждена | 1.16.8 |
| Arena | Workflow и Arena-01 contracts интегрированы; production-backed runner/approved baseline не готовы | 1.16.9 |
| Final stabilization | Не выполнена | 1.16.9 |

## CI / workflow status

Шесть контуров описаны в [CI_CD_AUTOMATION.md](CI_CD_AUTOMATION.md). Важно:
- наличие workflow не доказывает, что его triggers охватывают обе ветки;
- release branch needs explicit PR/push coverage;
- Arena имеет выявленную проблему diff-to-test mapping для некоторых Spec2 production classes;
- Chronicle требует устранить дублирование bot branches/PR;
- фактическая защита main required checks не подтверждена этим документом;
- ни один proposed workflow fix не считается выполненным до PR, CI и проверки SHA.

## Следующие этапы

1. Завершить review документационного PR, синхронизирующего roadmap/decisions/status/CI architecture.
2. Отдельным PR исправить Actions triggers, Arena mapping, Chronicle idempotency и единый release readiness gate.
3. Отдельно разобрать и безопасно очистить устаревшие ветки/PR после проверки ancestry и уникальных commits.
4. Начать 1.16.1 по согласованному scope после документационного baseline.
5. Публичный выпуск 1.16.0 — только после отдельного решения владельца.

## Правило обновления

После значимого merge/CI фиксировать commit SHA, PR state, run IDs/conclusions, runtime environment (Watchtower CI или реальный сервер), тесты, миграции, блокеры и следующее разрешённое действие. Не переносить статус PR в mainline до merge; не писать PASS без подтверждения run + SHA.
