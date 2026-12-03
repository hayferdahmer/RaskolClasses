
# Текущий статус разработки

**Срез:** 2026-12-03  
**Ветка:** main · **HEAD:** 85685f27f134a1b5d39ab683f7491bf1cd52236b  
**Версия:** 1.16.0-SNAPSHOT · **Последний официальный релиз:** v1.15.8

## Mainline

- PR #97 — интегрирован; merge commit bd6ea3ef1f7373a77298591a7c0a15df7137e5a4.
- PR #105 — интегрирован; текущий HEAD 85685f27f134a1b5d39ab683f7491bf1cd52236b.
- Post-merge workflows на HEAD 85685f27: Forge Build & Release — success; Arena Combat CI Guard — success; Chronicle Live Badges — success.
- Forge проверил Maven verify на Java 25, Spotless/SpotBugs и изолированный Paper 26.2 runtime QA.
- Обычный push build — DEVELOPMENT artifact. Он не является подписанным OFFICIAL JAR и не является GitHub Release.
- Archivist Storage Integrity и Sentinel RIPS Security прошли на PR HEAD до merge; их post-merge доказательства должны быть зафиксированы для единого SHA перед release tag.

## Фактическое состояние RPG Foundation

| Направление | Состояние в main | Следующий контроль |
|---|---|---|
| Character progression | Уровни 1–60, PvE XP, квестовый reward ledger, admin-команды | Интеграционные сценарии и эксплуатационная проверка |
| Unified storage | characters.yml schema v3 объединяет прогрессию, Spec 2.0 и reward ledger | Проверить migration test evidence на актуальном SHA и сценарии восстановления |
| Spec 2.0 storage | Spec2Storage — совместимый фасад над CharacterProfileStorage; legacy migration включена при старте | Проверить сохранность данных и fail-closed при ошибке |
| XP placeholders | %raskolclasses_xp%, %raskolclasses_xp_to_next% интегрированы PR #105 | Подтвердить post-merge regression CI |
| Class Lock | Реализован; единственная подтверждённая LuckPerms primary group | Live-validation относится к 1.16.1 |
| Soul Tome | Проверяемая замена группы реализована; расширение/окончательная релизная валидация | Release train относит Soul Tome & Equipment к 1.16.4 |

## Release gates 1.16.x

- **1.16.0 RPG Foundation:** прогрессия 1–60, unified storage migration, сохранность данных, XP placeholders, интеграционные/storage tests, эксплуатационная документация, post-merge CI на одном SHA и официальный RIPS-подписанный JAR.
- **1.16.1 Class System:** live-проверка и hardening Class Lock на фактической конфигурации LuckPerms.
- **1.16.2 Specialization:** завершение Spec 2.0 lifecycle.
- **1.16.4 Soul Tome & Equipment:** отдельный завершённый scope Soul Tome replace и интеграции экипировки.

Class Lock live-validation и Soul Tome не должны ошибочно оставаться блокерами 1.16.0: это противоречит принятому release train в docs/ROADMAP.md.

## Правило обновления

После значимого merge/CI указывать commit SHA, PR state, точный CI run и conclusion, среду runtime (Watchtower CI или реальный сервер), блокеры и следующее разрешённое действие. Не переносить статус PR в mainline до merge и не писать PASS без подтверждения run + SHA.
