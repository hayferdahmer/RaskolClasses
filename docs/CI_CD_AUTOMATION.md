# RASKOL CI/CD — карта автоматизации

**Актуальность:** 2026-12-05 · **Платформа:** Paper 26.2 + Java 25  
Документ разделяет фактические workflow, их обязанности, известные проблемы и целевую цепочку. Описание целевой архитектуры не означает, что соответствующие изменения уже внедрены.

## Контуры и единственная ответственность

| Контур | Workflow | Единственная ответственность |
|---|---|---|
| **RASKOL Forge | Build & Release** | `.github/workflows/build.yml` | Maven Build/Test, Spotless/SpotBugs, JaCoCo, Watchtower Paper runtime, защищённые signing/release jobs |
| **RASKOL Arena | Combat CI Guard** | `.github/workflows/combat-ci.yml` | Combat diff audit, report/schema contracts, validators; будущий production-backed deterministic runner и statistical regression |
| **RASKOL Sentinel | RIPS Security** | `.github/workflows/rips-security-auditor.yml` | RIPS source/security/integrity/tamper policy |
| **RASKOL Archivist | Storage Integrity** | `.github/workflows/archivist-storage.yml` | SafeStorage invariants, migration matrix, storage writer lifecycle и integrity |
| **RASKOL Chronicle | Live Badges** | `.github/workflows/badges.yml` | Обновление JSON badges через ограниченный bot PR |
| **RASKOL Steward | License Maintenance** | `.github/workflows/license-maintenance.yml` | Лицензионные заголовки через отдельный maintenance PR |

**Watchtower — job внутри Forge**, а не отдельный workflow. Он запускает изолированный Paper 26.2 runtime QA и не является production server smoke test. Arena не запускает второй Paper runtime и не копирует Combat Core.

## Триггеры: наблюдаемое состояние и пробелы

Аудит workflow YAML на `main` выявил, что основная PR/push схема исторически ориентирована на `main`; release branch `release/1.16.0` не была последовательно включена во все нужные PR/push triggers. Перед изменением каждого файла нужно повторно проверить точный YAML и run history.

| Workflow | Назначение запуска | Выявленный вопрос/проблема |
|---|---|---|
| Forge | Каждый PR в целевую защищаемую ветку; push после merge; ручной запуск для диагностики | Добавить post-merge push coverage для `release/1.16.0`; сохранить release/signing jobs условными |
| Arena | Каждый PR должен получить явный PASS или успешный no-combat-changes; push для post-merge evidence | Добавить release PR/push coverage; исправить diff auditor mapping, который сейчас может требовать тест с совпадающим именем класса вместо допустимого contract/integration test |
| Sentinel | Каждый PR должен получать стабильный integrity check context; push audit после merge | Обеспечить release PR/push coverage; не допускать path filter, из-за которого required check отсутствует |
| Archivist | Каждый PR должен получать стабильный storage check context; push evidence после merge | Обеспечить release PR/push coverage; сохранить PR check без path-filter gaps |
| Chronicle | По расписанию/ручному запуску, когда badges действительно нужно обновить | Идемпотентность: одна стабильная bot branch и один обновляемый PR; не создавать branch/PR на каждый run |
| Steward | Ручной/обоснованный maintenance запуск при необходимости обновить license headers | Не dispatch-ить проверки повторно, если PR-trigger уже гарантирован; для bot-created PR явно обеспечить все required checks на одном head SHA |

Path filters допустимы только там, где workflow не является required check либо workflow всегда создаёт явный no-op status. Иначе GitHub может оставить required context в Pending.

## Arena: текущая зрелость

Arena-01 controlled port интегрирован в main через PR #93. Интегрированы отдельный workflow, diff auditor, JSON schemas, validators, report contracts и pending baseline.

Не считать готовыми:
- production-backed headless deterministic execution;
- approved statistical baseline;
- полную PvP/PvE matrix;
- Arena required-check status.

В аудите release candidate SHA `8e687e4a4ebf7feabcc9460591ed990b5666d78b` Arena выявила ложноположительный/избыточный failure для Spec2 production classes, когда тест сопоставлялся преимущественно по имени класса. Правильное исправление — явная карта production contract → unit/integration test evidence и поддержка допустимых тестовых владельцев. Не отключать аудит Spec2 и не подменять отсутствие теста бездоказательным PASS.

Arena не становится required check до отдельного решения владельца и успешной проверки стабильности контекста.

## Forge и release pipeline

Целевая последовательность:
1. Build & Test (Java 25).
2. Quality Gate (Spotless + SpotBugs).
3. Watchtower Paper 26.2 Runtime после успешной сборки.
4. RIPS Official Signing Check после всех применимых проверок.
5. Signed Release Publication — только при разрешённом release trigger/tag/environment.

Development artifact не равен OFFICIAL artifact. Успешная подпись verification artifact не означает публичную публикацию. Signing private key доступен только защищённым signing/release jobs через GitHub Environment.

Повтор Maven Central 429 — инфраструктурная ошибка загрузки зависимостей; повторять только упавшую job, если предыдущие успешные jobs остаются валидны для того же SHA.

## Required checks и branch protection

Документ [RASKOL_REQUIRED_CHECKS.md](architecture/RASKOL_REQUIRED_CHECKS.md) содержит целевую политику пяти checks для main:
- Build & Test (Java 25);
- Quality Gate (Spotless + SpotBugs);
- RASKOL Watchtower | Paper 26.2 Runtime;
- Integrity & Tamper Audit;
- Storage Integrity Tests (Java 25).

На 2026-12-05 GitHub API для `main` вернул `protected=false`, `protection.enabled=false`, `required_status_checks.enforcement_level=off` и пустой список contexts: branch protection для `main` не включена. Состояние repository-level rulesets и защита `release/1.16.0` через доступный API подтвердить не удалось, поэтому наличие дополнительного enforcement исключать нельзя. Перед релизом владелец должен проверить GitHub Settings → Rules → Rulesets и фактическую защиту обеих веток. Не добавлять Arena в required set без отдельного решения.

Bot-created PR через GITHUB_TOKEN могут не запускать обычные pull_request workflows автоматически. Для Chronicle/Steward требуется гарантировать Forge, Sentinel и Archivist checks на точном head SHA. Сам факт успешного dispatch request не доказывает завершение checks.

## Целевая release readiness orchestration

Целевая схема для PR в `main` и `release/1.16.0`:
1. Forge, Arena, Sentinel и Archivist запускаются независимо на один и тот же PR head.
2. Не применимые проверки возвращают явный успешный no-op с объяснением, а не пропадают из check list.
3. Readiness aggregator читает результаты по конкретному commit SHA и проверяет только применимые контуры.
4. Для release candidate aggregator дополнительно требует успешный Watchtower, signing verification и актуальную storage/security evidence.
5. Aggregator не делает merge, не создаёт tag, не публикует artifact и не deploy-ит. Это только доказательство готовности и блокирующие статусы.

Пока aggregator не реализован и не проверен, release readiness собирается вручную по точным SHA/run IDs. Не объявлять единый gate действующим раньше его внедрения.

## Chronicle idempotency

Требуемое поведение:
- одна стабильная bot branch (например, `bot/live-badges`);
- один PR на целевую ветку;
- последующий запуск обновляет ту же ветку/PR;
- если generated files не изменились — PR не создаётся и пустой commit не делается;
- concurrency group предотвращает параллельные гонки;
- минимальные permissions; bot PR не имеет права обходить required checks;
- закрытые/устаревшие badge PR рассматриваются отдельно, автоматическая массовая очистка не выполняется.

## Общие правила безопасности

1. Никаких прямых коммитов автоматизации в `main` или `release/*`; только отдельные PR.
2. Минимальные `permissions`, явные `timeout-minutes`, `concurrency` и стабильные job names.
3. Автоматические исправления — только отдельная ветка и PR с ограниченным diff.
4. Не дублировать Maven/quality/Paper runtime между Forge, Arena и Watchtower.
5. Не удалять workflow, пока не перенесены уникальные проверки и не проверены ссылки/triggers.
6. Не менять required checks без отдельного решения и подтверждения стабильности новых contexts.
7. Не объявлять statistical PASS при pending baseline.
8. Сохранять историю запусков; очистка исторических записей не является задачей консолидации.
9. Все release gates должны ссылаться на SHA, а не только на название ветки или PR.

## Следующий технический этап

Отдельный implementation PR должен:
- включить release branch в нужные PR/push triggers;
- проверить, что все required contexts появляются на обычных и bot-created PR;
- исправить Arena production-to-test mapping с тестами самого auditor;
- сделать Chronicle idempotent;
- устранить дублирующие dispatches Steward без потери bot PR coverage;
- добавить readiness aggregator после стабилизации отдельных контуров;
- добавить workflow-level tests или fixture validation для триггеров/ветвей;
- подтвердить результат на main и release/1.16.0, не меняя required checks без отдельного разрешения.

Документ фиксирует архитектурные требования. Изменения workflow YAML находятся в отдельном implementation PR; branch protection, rulesets и открытые исторические PR этим этапом не меняются.

## Реализация: release-ветки и проверка bot PR

В отдельном implementation PR вносятся следующие изменения:

- Forge, Arena, Sentinel и Archivist запускаются на pull request в `main` и `release/**`.
- Forge и Arena также проверяют push в `main` и `release/**`. Sentinel и Archivist сохраняют целевые path filters на push, но запускаются для каждого PR.
- Ручной запуск Arena требует явный `base_ref`, загружает целевую ветку и вычисляет diff от merge-base. Без базовой ветки workflow завершается ошибкой.
- Chronicle использует одну стабильную ветку `bot/live-badges` и обновляет один PR вместо создания новой ветки с run ID при каждом запуске.
- Steward использует одну стабильную maintenance-ветку для каждой целевой ветки.
- Оба bot workflow вызывают общий action `.github/actions/verify-bot-pr-checks`. Он проверяет точные head/base refs открытого PR, запускает Forge, Arena, Sentinel и Archivist, ожидает успешного завершения всех четырёх `workflow_dispatch` runs на одном head SHA и повторно проверяет, что SHA PR не изменился во время проверок.
- Ошибка или timeout любого workflow блокирует bot job. Сам факт принятия команды dispatch не считается успешной проверкой.
- Arena diff auditor перечисляет все tracked tests в проверяемом HEAD и использует явную карту production contract → test evidence для `Spec2Tree` и `Spec2Storage`. Если сопоставленный тест отсутствует, аудит по-прежнему завершается ошибкой; удалённые combat paths также остаются под аудитом.
- Arena не добавляется в пять обязательных branch-protection contexts. Набор required checks, branch protection и rulesets этим PR не меняются.
- Старые bot PR и ветки автоматически не закрываются и не удаляются: перед очисткой для них отдельно проверяются история, ancestry и связи с PR.

