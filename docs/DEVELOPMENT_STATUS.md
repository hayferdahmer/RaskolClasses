# Текущий статус разработки

**Актуальный срез:** 2026-12-06  
**Платформа:** Paper 26.2 + Java 25  
**main HEAD:** `8f9ccfa16da1a5b3db0f8f055d4a9b9d752c2381`  
**release/1.16.0 HEAD:** `76d49881b300b9c628c497dd4cfb11fa3934d561`

## Сводка

- PR #114 с исправлениями GitHub Actions объединён в `main`; merge commit `8f9ccfa`.
- Chronicle проверен на реальном bot PR #115: стабильная ветка `bot/live-badges`, все четыре workflow_dispatch проверки прошли на неизменном SHA `0e807587c5c948af6a0c4b49101d617fc42aa5ad`; сам Chronicle завершился success.
- PR #112 объединён в `release/1.16.0`; merge commit `8e687e4`.
- `release/1.16.0` синхронизирована с актуальным main merge commit `76d49881`; PR #110 теперь mergeable, но остаётся Draft.
- PR #110 checks на SHA `76d49881`: Forge Build/Test, Quality Gate, Watchtower, Arena, Sentinel и Archivist — PASS. Signing job и publication job на PR event — SKIPPED штатно.
- Предыдущий подписанный verification artifact #15880832667 проверен на SHA `8e687e4`; для текущего SHA требуется отдельный signing run и новый artifact.
- Публичный tag `v1.16.0`, GitHub Release и production deployment не создавались.

## 1.16.0 release candidate evidence

Предыдущий verification candidate на SHA `8e687e4a4ebf7feabcc9460591ed990b5666d78b`:
- Forge #4744, attempt 2: Build & Test — PASS; Quality Gate — PASS; Watchtower Paper 26.2 — PASS; RIPS Official Signing Check — PASS.
- Signed Release Publication — SKIPPED штатно.
- Artifact: `raskol-classes-1.16.0-official-verification`, ID `15880832667`.
- ZIP SHA-256: `c417296e460a2b5ad8074fcb92de1f003415b4afc69604191cf811e8b20e12f2`.
- JAR SHA-256: `eb0f5c208da37948998ca0895f8ee9521deb2109ab7e093d3aa8fd4732619a31`.
- Ed25519 signature valid; 639 manifest entries verified; `build.type=OFFICIAL`; version 1.16.0.

На текущем PR #110 SHA `76d49881` все шесть CI контуров прошли. Signing verification на этом SHA пока не запускался. Предыдущий artifact не следует выдавать за артефакт текущего SHA. Подпись и manifest нужно перепроверить на новом artifact, затем владелец должен выполнить live smoke test на Paper 26.2 + Java 25.

## Состояние функциональных направлений

| Направление | Подтверждённое состояние | Следующий патч/контроль |
|---|---|---|
| RPG progression / XP | Базовая прогрессия 1–60, PvE XP, quest reward ledger и placeholders присутствуют | 1.16.0 release gate |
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
- Для PR #110 на SHA `76d49881` все шесть CI контуров — PASS.
- При push в release branch и одновременном открытом PR запускаются дублирующие push и pull_request проверки. Это не сломало текущую проверку, но оставляет возможность сократить повторные сборки отдельным улучшением.
- GitHub API подтвердил для `main`: `protected=false`, `required_status_checks.enforcement_level=off`, пустые required contexts. Repository-level rulesets и защита `release/1.16.0` не подтверждены; проверить их перед merge/release.

## Ветки

Ранее выявленные 16 веток без уникальных коммитов и без открытых PR heads прошли ancestry-проверку относительно main/release. Удаление веток ещё не выполнено: доступная GitHub-интеграция не предоставляет операцию delete branch/ref. Не заменять удаление перепривязкой refs и не удалять ветки открытых/зависимых PR.

## Следующие этапы

1. Получить новый signed verification artifact на текущем release HEAD `76d49881`.
2. Проверить подпись/manifest и провести live smoke test владельца на новом JAR.
3. Завершить финальное ревью PR #110 и отдельно решить перевод в Ready/merge.
4. После проверки закрыть вопрос с branch protection/rulesets.
5. Очистить устаревшие ветки через GitHub с поддержкой удаления refs; пока только проверена безопасность кандидатов.
6. Продолжить 1.16.x по согласованному roadmap; весь согласованный scope остаётся в серии 1.16.x.

## Правило обновления

После значимого merge/CI фиксировать commit SHA, PR state, run IDs/conclusions, runtime environment (Watchtower CI или реальный сервер), тесты, миграции, блокеры и следующее разрешённое действие. Не переносить статус PR в mainline до merge; не писать PASS без подтверждения run + SHA.
