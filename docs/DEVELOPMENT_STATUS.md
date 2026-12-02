# Текущий статус разработки

**Срез:** 2026-12-02
**Ветка:** `main` · **HEAD:** `62d2f18401038c3dcb44b298a1bc33eeba9ae547`
**Версия:** `1.16.0-SNAPSHOT` · **Последний официальный релиз:** `v1.15.8`
**Платформа:** Paper 26.2 + Java 25

## Что уже интегрировано в main

- PR #90 — Stage 4 source characterization.
- PR #91 — Path A / Path B runtime characterization.
- PR #93 — Arena-01 controlled port.
- PR #92 — CI/CD architecture documentation.
- Собственная прогрессия персонажа 1–60, PvE XP, анти-фарм, quest reward ledger и `/rc xp`.
- AuraSkills удалён из runtime-интеграций и не используется как источник уровня.
- `characters.yml` schema 3 — единое активное хранилище прогрессии, специализаций и квестовых квитанций; `Spec2Storage` — фасад, legacy-файлы мигрируются и архивируются после подтверждённой записи/backup.
- Class Lock реализован; live validation на реальной конфигурации LuckPerms относится к 1.16.1.
- Soul Tome `replace` относится к 1.16.4, не является blocker 1.16.0.

## Текущие PR

| PR | Направление | Состояние | Следующая проверка |
|---|---|---|---|
| [#94](https://github.com/hayferdahmer/RaskolClasses/pull/94) | Pin Paper QA Surefire | Draft | Повторить Forge/Watchtower после Maven Central 429 |
| [#95](https://github.com/hayferdahmer/RaskolClasses/pull/95) | Modifier-before-cap correction | Draft | Финальное ревью, затем отдельное решение Ready/merge |
| [#99](https://github.com/hayferdahmer/RaskolClasses/pull/99) | HPpool / Plan B integrity | Draft | Forge, Quality Gate, Watchtower с формульным HP > 1024 |
| [#100](https://github.com/hayferdahmer/RaskolClasses/pull/100) | Combat formula units / Black Mass / Reflect | Draft | Forge, Arena, Watchtower; после #95 — синхронизация и повторная проверка |
| [#101](https://github.com/hayferdahmer/RaskolClasses/pull/101) | Unified progression storage / XP placeholders / integrations | Draft | Forge, Storage Integrity, Watchtower; data-copy migration validation |

Открытые PR не считаются частью main до фактического merge. PR #95 и #97 затрагивают пересекающиеся боевые файлы; перед объединением #97 требуется интеграция #95 и обновление ветки через штатный GitHub Update branch.

## Четыре направления завершения 1.16.0

| Направление | Что уже доказано | Что осталось |
|---|---|---|
| CI/CD | Forge/Arena/Sentinel/Archivist прошли на PR #92 HEAD; tree SHA совпадает с merge commit #92 | Отдельно подтвердить push-triggered runs на текущем main и единый CI на release candidate |
| HPpool / Plan B | Формула и carrier architecture source-traced; найдены дефекты конечности лечения и два владельца MAX_HEALTH | PR #96, Paper runtime сценарии scale < 1, HP > 1024, Absorption/heal/restore |
| Combat | Path A/B characterization; PR #95 targeted modifier ordering | PR #97, Reflect, Black Mass, formula/carrier parity, DoT/ActiveEffectManager semantics |
| Storage / Integrations | Schema 3, unified characters.yml, migration/backup/restore, quest ledger; focused tests уже существуют | Повторная миграция на копиях реальных данных, XP persistence/quit/restart, PAPI XP placeholders and release docs (in #98) |

## Release gate 1.16.0

1. Собственная прогрессия 1–60 и PvE XP — реализованы; AuraSkills separation подтверждена source/config/dependency search.
2. HPpool / Plan B — все подтверждённые дефекты исправлены и покрыты unit + Paper runtime tests.
3. Combat Path A / Path B — единицы измерения, Reflect, Black Mass и nested effects закрыты тестами.
4. Storage — schema 3 migration, backup/restore, retry/idempotency и финальный save подтверждены на копиях данных.
5. Forge Build & Test, Quality Gate, Arena, Sentinel, Archivist и Watchtower проходят на одном release-candidate HEAD.
6. Документация, changelog, версия и release package подготовлены; затем отдельный live smoke test на тестовом сервере.

## Правила выпуска

- Не менять формулы HP, базовые 100 HP, коэффициенты и баланс способностей без отдельного решения.
- Не менять main напрямую и не объединять PR без явного подтверждения.
- Не включать в 1.16.0 Class Lock live validation (1.16.1) и Soul Tome replace (1.16.4), если не появится отдельное решение о переносе scope.
- Не объявлять PASS без фактического run, точного SHA и нужной среды runtime.
- Все 20 talent nodes остаются disabled.
- RaskolNPC полностью вне объёма этого репозитория и этих проверок.
