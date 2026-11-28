# RASKOL CI/CD — карта автоматизации

**Актуальность:** 2026-11-28. Документ разделяет фактическое состояние `main`, открытые PR и целевую архитектуру. Наличие workflow в истории Actions или старой ветке не означает, что он активен на `main`.

## Целевая архитектура

| Контур | Workflow | Ответственность |
|---|---|---|
| **RASKOL Forge | Build & Release** | `.github/workflows/build.yml` | Java 25, Maven Build/Test, Spotless/SpotBugs, JaCoCo, Watchtower job, защищённые signing/release jobs |
| **RASKOL Arena | Combat CI Guard** | Целевой отдельный `.github/workflows/combat-ci.yml` | Combat diff audit, report/schema validators, baseline contract, будущие deterministic headless scenarios и statistical regression |
| **RASKOL Sentinel | RIPS Security** | `.github/workflows/rips-security-auditor.yml` | RIPS security/integrity/tamper policy |
| **RASKOL Archivist | Storage Integrity CI** | `.github/workflows/archivist-storage.yml` | Storage Integrity, SafeStorage invariants, проверки хранилища |
| **RASKOL Chronicle | Live Badges** | `.github/workflows/badges.yml` | Актуальные JSON-бейджи через ограниченный PR workflow |
| **RASKOL Steward | License Maintenance** | `.github/workflows/license-maintenance.yml` | Лицензионные заголовки через отдельные ветки и PR |

**Watchtower не отдельный workflow.** `RASKOL Watchtower | Paper 26.2 Runtime` — job внутри Forge: изолированный Paper 26.2 на Java 25, DEVELOPMENT artifact, QA harness и runtime markers. Arena не заменяет Watchtower: она проверяет боевые diff/contracts и headless/statistical regression.

## Фактическое состояние main на 2026-11-28

На проверенном `main` находятся пять workflow-файлов:

- `.github/workflows/build.yml` — Forge + Watchtower.
- `.github/workflows/rips-security-auditor.yml` — Sentinel.
- `.github/workflows/archivist-storage.yml` — Archivist.
- `.github/workflows/badges.yml` — Chronicle.
- `.github/workflows/license-maintenance.yml` — Steward.

**Arena ещё не интегрирована в main.** Спецификация — PR #72; Arena-01 — PR #73. Оба PR открыты, Draft и не объединены. `.github/workflows/combat-ci.yml` присутствует в ветке PR #73, но отсутствует на main. Исторические записи Actions не являются доказательством активного workflow.

## Разделение ответственности

- Forge — единственный владелец общего Maven Build/Test и Spotless/SpotBugs.
- Arena — отдельный постоянный GitHub Actions workflow со своими запусками, логами, summary и артефактами. Не повторяет общий Maven verify, quality gate или запуск Paper.
- Watchtower — реальный Paper runtime job внутри Forge.
- Sentinel — безопасность и целостность.
- Archivist — storage integrity.
- Chronicle и Steward — вспомогательные workflow.

Arena должна запускаться на каждом PR в main, включая небоевые PR с явным успешным `not applicable / no combat changes`. Не использовать path filters, оставляющие обязательный контекст в Pending. Пока Arena не стабилизирована и не интегрирована, не добавлять её в required checks и не менять действующие required contexts.

## Arena v1 и Arena-01

Arena — единый контур проверки боевых регрессий, воспроизводимых headless-сценариев, статистического баланса и report contracts. Она использует production Combat Core; независимую копию формул урона, атрибутов, сопротивлений, мастерства и эффектов создавать нельзя.

Arena-01 в PR #73 содержит:
- отдельный `combat-ci.yml`;
- diff auditor и unit tests;
- statistical comparator и JSON report schemas;
- probe/equipment validators;
- проверку pending baseline contract;
- summary и артефакты контрактов.

Фактические ограничения:
- baseline v1.16.0 имеет статус `pending`, это не approved baseline;
- statistical comparison остаётся BLOCKED/PENDING без production-generated report и утверждённого baseline;
- production headless execution ещё не интегрирован в main;
- Paper runtime принадлежит Watchtower;
- все 20 talent nodes остаются disabled; Arena-01 не включает их и не меняет баланс.

Дальнейшие этапы: production-backed deterministic runner, единый версионированный report, reproducible scenario/seed metadata, approved baseline workflow, PvP/PvE scenario matrix и статистические регрессии. Пороговые значения утверждать только после валидного baseline.

## История и состояние PR #72/#73

- **PR #72** — `RASKOL_ARENA_V1_SPEC.md`, архитектурная спецификация; Draft, не объединён.
- **PR #73** — Arena-01, Combat CI Consolidation; Draft, не объединён; 13 файлов, включая workflow, diff auditor, comparator, schemas, validators и tests.

Сравнение ветки PR #73 с main на 2026-11-28: merge-base `dbbccdee`, 15 commits ahead / 186 behind, status `diverged`. Нельзя считать PR готовым к merge или просто переключать его base. Нужен controlled port/review каждого файла на актуальную базу и повторный CI. Не выполнять массовый rebase и не менять PR #54–#58.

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

## Порядок работ

1. Закрыть ревью Stage 4 characterization: PR #91 runtime harness и PR #90 modifier-order audit. Не объявлять canonical order утверждённым, пока нестабильный same-priority handler order не разрешён.
2. Зафиксировать карту CI/CD и эксплуатационные процедуры в этом документе и RUNBOOK.
3. Повторно проверить PR #72/#73 и выполнить контролируемый порт Arena-01 на актуальную базу.
4. Сопоставить пять workflow на main с целевой шестиконтурной схемой.
5. Только отдельными PR привести Actions к целевой структуре; не удалять и не переименовывать действующие workflow вслепую.

## Stage 4 runtime evidence (2026-11-28)

Forge run `46180862428` на QA HEAD `b20cec62c879722ebf32747fb3af8a15360db390` подтвердил Path A MONITOR probe и Paper 26.2 runtime. Forge run `46181438024` на PR #90 updated merge ref `32ebf81edb5a1e92980142e700d728bb347489b0` завершился success: Build & Test, Quality Gate и Watchtower — PASS. Same-instance ActiveEffectManager order дал конфликтующие результаты между запусками; reflect marker не depth-safe; DoT/suppression и Black Mass edge cases зафиксированы в PR #90/#91. Это characterization, не production fix и не разрешение на merge.
