# Текущий статус разработки

**Актуальный срез:** 2026-12-06  
**Платформа:** Paper 26.2 + Java 25  
**Последний релиз:** [RaskolClasses 1.16.0](https://github.com/hayferdahmer/RaskolClasses/releases/tag/v1.16.0)  
**main / release commit:** `a6e309d3e77c64968d83f16b8213e95525edb32f`  
**Следующий рабочий патч:** **1.16.1 — Class System & Class Book**

## Сводка релиза 1.16.0

- PR #110 объединён в `main`; merge commit `a6e309d3e77c64968d83f16b8213e95525edb32f`. PR #112 и #114 также учтены в истории релиза.
- Тег `v1.16.0` указывает на тот же commit; GitHub Release опубликован, draft/prerelease выключены.
- Официальный asset: `raskol-classes-1.16.0.jar`, 1,570,671 bytes.
- SHA-256 опубликованного JAR: `47139e55bbe452225351ad65e0f29a001c78c91b706a2ecc55b672d156c014ad`.
- Build identity: `OFFICIAL`, version `1.16.0`, build id `47688208556-1`, source commit `a6e309d3e77c64968d83f16b8213e95525edb32f`.
- Release pipeline signing policy — PASS; Ed25519 signature valid; все 639 RIPS manifest entries проверены без missing/hash/size mismatch.
- Forge tag workflow #47688208556: Build & Test Java 25, Quality Gate, Paper 26.2 Watchtower и Signed Release Publication — PASS. Maven Central HTTP 429 был transient; повторный запуск завершился успешно.
- Дополнительные контуры на том же release commit: Arena #47687170609 — PASS; Sentinel #47687170635 — PASS; Archivist #47687170552 — PASS; Chronicle #47687170537 — PASS.
- Владелец подтвердил live smoke test подписанного verification JAR на Paper 26.2 + Java 25. Это пользовательское подтверждение; production-сервер не проверялся ассистентом напрямую.
- Релизный JAR независимо проверен по опубликованному SHA-256, ZIP integrity, build identity, Ed25519 signature и 639 manifest entries.

## Релизный артефакт

| Поле | Подтверждённое значение |
|---|---|
| GitHub Release | [v1.16.0](https://github.com/hayferdahmer/RaskolClasses/releases/tag/v1.16.0) |
| Tag target | `a6e309d3e77c64968d83f16b8213e95525edb32f` |
| JAR | `raskol-classes-1.16.0.jar` |
| SHA-256 | `47139e55bbe452225351ad65e0f29a001c78c91b706a2ecc55b672d156c014ad` |
| Build type / version | `OFFICIAL / 1.16.0` |
| Build ID | `47688208556-1` |
| Signing | Ed25519 PASS; active key fingerprint `274ed8b8a8c6dd094a1a42f44a32fe734203d85f101b39e68dd8ddb0cc485cfd` |
| RIPS manifest | 639/639 verified; 0 mismatches |

## История candidate validation

Предрелизные проверки и промежуточные verification artifacts сохранены как исторические доказательства в [RELEASE_CANDIDATE_LIVE_DEFECTS.md](RELEASE_CANDIDATE_LIVE_DEFECTS.md). Их SHA и run IDs относятся только к тем промежуточным commit; итоговый release provenance приведён выше. Не использовать старые candidate artifacts вместо JAR из GitHub Release.

## Состояние функциональных направлений

| Направление | Подтверждённое состояние | Следующий патч/контроль |
|---|---|---|
| RPG progression / XP | Выпущено в 1.16.0: прогрессия 1–60, PvE XP, quest reward ledger и placeholders | Поддержка и регрессии в последующих патчах |
| AuraSkills separation | AuraSkills не является источником XP/level | Проверить отсутствие остаточных runtime dependencies при release audit |
| Character storage | `characters.yml` schema v3 и migration foundation присутствуют | Migration matrix, recovery и Archivist evidence |
| Class Lock | Базовая реализация присутствует | 1.16.1 live validation и hardening |
| Spec 2.0 | Базовая интеграция; исправления GUI, secondary-tree policy и reset включены в release candidate | 1.16.1/1.16.2 full lifecycle |
| Talent nodes | 20 узлов ранее зафиксированы как disabled; каждый требует полной реализации и тестов | 1.16.2 |
| Class Book | Существующие вкладки есть; согласованная навигация и GUI audit не завершены | 1.16.1 |
| Ability/talent descriptions | Согласована целевая модель; unified player-facing source не подтверждён | 1.16.3 |
| Warlock Black Mass | Старый эффект в исходниках требует замены согласно новому решению | 1.16.4 |
| Damage Indicators | Базовый Paper TextDisplay и lethal-hit fixes входят в candidate; кастомизация/60-min stats/Plus integration не подтверждены | 1.16.5 |
| Equipment / sets | Базовая вкладка экипировки существует; полный аудит и 18 sets не подтверждены | 1.16.6 |
| Plus | Subscription service и базовое хранение существуют; единая entitlement integration и rename ещё требуются | 1.16.7 |
| Personal build library | Полный согласованный lifecycle не подтверждён | 1.16.7 |
| Public build community | Полная SQLite community система не подтверждена | 1.16.8 |
| Arena | Workflow и Arena-01 contracts интегрированы; production-backed runner/approved baseline не готовы | 1.16.9 |
| Final stabilization | Не выполнена | 1.16.9 |

## CI / workflow status

- Forge, Arena, Sentinel и Archivist покрывают PR в `main` и `release/**`.
- Chronicle и Steward используют стабильные bot branches; общий action проверяет точный PR head SHA и ожидает успешного завершения всех четырёх workflow_dispatch runs.
- Реальный тест Chronicle на PR #115 завершился успешно. Автоматический pull_request event для bot PR вернул `action_required`, но отдельные workflow_dispatch runs на том же SHA прошли; итоговый check set PR #115 — PASS.
- Для release commit `a6e309d` все применимые CI контуры Forge, Arena, Sentinel, Archivist и Chronicle — PASS.
- При push в release branch и одновременном открытом PR запускаются дублирующие push и pull_request проверки. Это не сломало текущую проверку, но оставляет возможность сократить повторные сборки отдельным улучшением.
- До релиза GitHub API подтверждал для `main`: `protected=false`, `required_status_checks.enforcement_level=off`, пустые required contexts. После релиза protection/rulesets требуют отдельной настройки и повторной проверки.

## Ветки

Ранее выявленные 16 веток без уникальных коммитов и без открытых PR heads прошли ancestry-проверку относительно main/release. Удаление веток ещё не выполнено: доступная GitHub-интеграция не предоставляет операцию delete branch/ref. Не заменять удаление перепривязкой refs и не удалять ветки открытых/зависимых PR.

## Следующие этапы

1. Начать 1.16.1 — Class System & Class Book: live validation Class Lock на фактической конфигурации LuckPerms, навигация Class Book и согласованные GUI-потоки.
2. Перед каждым следующим патчем фиксировать scope, архитектурные решения, миграции, тесты и release gates; формулы/коэффициенты/caps/balance не менять без явного разрешения.
3. Отдельно проверить и настроить branch protection/rulesets для `main` и release branches; на момент последней проверки required checks не enforced.
4. Удалить ранее выявленные безопасные stale branches только когда GitHub API/tooling поддерживает реальное удаление refs; перепривязку веток не использовать.

## Правило обновления

После значимого merge/CI фиксировать commit SHA, PR state, run IDs/conclusions, runtime environment (Watchtower CI или реальный сервер), тесты, миграции, блокеры и следующее разрешённое действие. Не переносить статус PR в mainline до merge; не писать PASS без подтверждения run + SHA.
