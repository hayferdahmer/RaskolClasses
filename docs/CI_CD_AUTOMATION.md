# RASKOL CI/CD — карта автоматизации

**Актуальность:** 2026-11-29, после слияния PR #90, #91 и #93. Документ разделяет фактическое состояние `main`, открытые PR и целевую архитектуру. Наличие workflow в истории Actions или отдельной ветке не означает, что он активен на `main`.

## Целевая архитектура

| Контур | Workflow | Ответственность |
|---|---|---|
| **RASKOL Forge | Build & Release** | `.github/workflows/build.yml` | Java 25, Maven Build/Test, Spotless/SpotBugs, JaCoCo, Watchtower job, защищённые signing/release jobs |
| **RASKOL Arena | Combat CI Guard** | Отдельный `.github/workflows/combat-ci.yml` | Combat diff audit, JSON Schema validation, domain validators, baseline contract, будущие deterministic headless scenarios и statistical regression |
| **RASKOL Sentinel | RIPS Security** | `.github/workflows/rips-security-auditor.yml` | RIPS security/integrity/tamper policy |
| **RASKOL Archivist | Storage Integrity CI** | `.github/workflows/archivist-storage.yml` | Storage Integrity, SafeStorage invariants, проверки хранилища |
| **RASKOL Chronicle | Live Badges** | `.github/workflows/badges.yml` | Актуальные JSON-бейджи через ограниченный PR workflow |
| **RASKOL Steward | License Maintenance** | `.github/workflows/license-maintenance.yml` | Лицензионные заголовки через отдельные ветки и PR |

**Watchtower не отдельный workflow.** `RASKOL Watchtower | Paper 26.2 Runtime` — job внутри Forge: изолированный Paper 26.2 на Java 25, DEVELOPMENT artifact, QA harness и runtime markers. Arena не заменяет Watchtower: она проверяет боевые diff/contracts и report contracts, а в будущем — headless/statistical regression.

## Фактическое состояние main на 2026-11-29

На проверенном `main` SHA `f5cbe540e2239c8feaeb6a808b775d793833ee78` находятся шесть workflow-файлов:

- `.github/workflows/build.yml` — Forge + Watchtower job.
- `.github/workflows/combat-ci.yml` — Arena, отдельный workflow.
- `.github/workflows/rips-security-auditor.yml` — Sentinel.
- `.github/workflows/archivist-storage.yml` — Archivist.
- `.github/workflows/badges.yml` — Chronicle.
- `.github/workflows/license-maintenance.yml` — Steward.

Arena интегрирована в `main` через controlled port PR #93 (merge commit `f5cbe540e2239c8feaeb6a808b775d793833ee78`). PR #72 и #73 остались нетронутыми; они сохраняют историческую спецификацию и исходную diverged-ветку.

## Разделение ответственности

- Forge — единственный владелец общего Maven Build/Test и Spotless/SpotBugs.
- Arena — отдельный постоянный GitHub Actions workflow со своими запусками, логами, summary и артефактами. Не повторяет общий Maven verify, quality gate или запуск Paper.
- Watchtower — реальный Paper runtime job внутри Forge.
- Sentinel — безопасность и целостность.
- Archivist — storage integrity.
- Chronicle и Steward — вспомогательные workflow.

Arena запускается на PR, включая небоевые PR с явным успешным `not applicable / no combat changes`. Не использовать path filters, оставляющие check context в Pending. На дату актуализации Arena ещё не добавлена в required checks; её статус required check не менялся этим переносом.

## Arena v1 и controlled port Arena-01

Arena — единый контур проверки боевых регрессий, воспроизводимых headless-сценариев, статистического баланса и report contracts. Она использует production Combat Core; независимую копию формул урона, атрибутов, сопротивлений, мастерства и эффектов создавать нельзя.

История переноса:

- **PR #72** — исходная спецификация `RASKOL_ARENA_V1_SPEC.md`, Draft, не объединён.
- **PR #73** — исходная Arena-01 consolidation, Draft, не объединён. Его ветка diverged относительно main: merge-base `dbbccdee`, 15 commits ahead / 186 behind на 2026-11-28. Прямой merge/rebase не выполнялся.
- **PR #93** — controlled port Arena-01 из 17 файлов, объединён в `main` 2026-11-29 merge-коммитом `f5cbe540e2239c8feaeb6a808b775d793833ee78`. Включает отдельный workflow `RASKOL Arena | Combat CI Guard`, спецификацию, diff auditor, statistical comparator, JSON schemas, validators, regression tests и pending baseline. PR #72/#73 не изменялись.

### Что интегрировано и проверено в Arena-01

- Отдельный workflow запускает diff auditor и Python test suites; не дублирует Forge Build/Test, Quality Gate или Watchtower.
- JSON Schema Draft 2020-12 definitions проверяются на корректность; probe и equipment report validators выполняют JSON Schema validation с format checking, после чего применяются дополнительные доменные проверки сценарной матрицы и игровых инвариантов.
- Statistical comparator проверяет baseline contract. Baseline v1.16.0 остаётся `pending`, поэтому statistical comparison не может объявлять PASS.
- Workflow не запускает второй Paper server и не заявляет production headless execution готовым.
- Не-боевые PR должны получать явный успешный no-op результат; Arena пока не добавляется в required checks.

**Финальная проверка PR #93:** на точном PR HEAD `20cf7481a1c53cc6bce1dd00409ddc3acd62ce03` Arena run `46312892699` завершился success; Forge `46312892710`, Sentinel `46312892749` и Archivist `46312892695` также завершились success. После merge Arena run `46313295194` и Forge run `46313295167` на `main` SHA `f5cbe540e2239c8feaeb6a808b775d793833ee78` завершились success. Forge включал Build & Test, Quality Gate и Watchtower; signing/release jobs были штатно skipped.

## Ограничения игрового баланса

- Baseline v1.16.0 имеет статус `pending`, это не approved baseline.
- Statistical comparison остаётся BLOCKED/PENDING без production-generated report и утверждённого baseline.
- Production headless execution ещё не интегрирован в main.
- Paper runtime принадлежит Watchtower.
- Все 20 talent nodes остаются disabled; Arena-01 не включает их и не меняет баланс.

Дальнейшие этапы: production-backed deterministic runner, единый версионированный report, reproducible scenario/seed metadata, approved baseline workflow, PvP/PvE scenario matrix и статистические регрессии. Пороговые значения утверждать только после валидного baseline.

## Общие правила GitHub Actions

1. Никаких прямых коммитов автоматизации в `main`; только отдельные PR.
2. Минимальные `permissions`, явные `timeout-minutes`, `concurrency` и стабильные job names.
3. Автоматические исправления — только отдельная ветка и PR с ограниченным diff.
4. Signing private key доступен только защищённым signing/release jobs через GitHub Environment.
5. Не дублировать проверки между Forge, Arena и Watchtower.
6. Не удалять workflow, пока не перенесены уникальные проверки и не проверены ссылки/триггеры.
7. Не менять required checks без отдельного решения и подтверждения стабильности нового контекста.
8. Не объявлять statistical PASS при pending baseline.
9. Сохранять историю запусков; очистка исторических записей не является задачей консолидации.

## Порядок работ и текущий статус

1. PR #90 (Stage 4 Canonical Modifier Order) и PR #91 (Runtime Characterization) объединены в `main`. Они фиксируют characterization, а не утверждение окончательного canonical order и не production fix.
2. PR #93 (Arena-01 controlled port) объединён в `main`; Arena теперь отдельный workflow рядом с Forge, Watchtower, Sentinel и Archivist.
3. PR #92 актуализирует эту карту и RUNBOOK после интеграции #90, #91 и #93. Его проверки выполняются на текущем HEAD PR и должны быть подтверждены перед решением о merge.
4. PR #72/#73 не менялись; не выполнять их merge/rebase в рамках этой документационной работы.
5. Только отдельными PR приводить Actions к целевой структуре; не удалять и не переименовывать действующие workflow вслепую.

## Stage 4 runtime evidence (2026-11-28)

Forge run `46180862428` на QA HEAD `b20cec62c879722ebf32747fb3af8a15360db390` подтвердил Path A MONITOR probe и Paper 26.2 runtime. Forge run `46181438024` на PR #90 updated merge ref `32ebf81edb5a1e92980142e700d728bb347489b0` завершился success: Build & Test, Quality Gate и Watchtower — PASS. Same-instance ActiveEffectManager order дал конфликтующие результаты между запусками; reflect marker не depth-safe; DoT/suppression и Black Mass edge cases зафиксированы в PR #90/#91. Это characterization, не production fix и не разрешение на merge.
