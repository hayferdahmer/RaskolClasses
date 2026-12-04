# Релизный контрольный список — RaskolClasses 1.16.0

**Актуальный статус:** исправления live smoke test реализованы в PR #112 Draft; Forge #4738 прошёл на head `bdb1bd8051a81e6387db9f5de02a738ca9447192`. После добавления дополнительного теста и обновления документации требуется повторный Forge на новом HEAD. Релиз заблокирован до итогового ревью и повторного live smoke test.  
**Основная ветка:** `main` · SHA `21d713793adbbd15e6e223ba000542c4c339def2` (не изменялась).  
**Релизная ветка:** `release/1.16.0` · HEAD `988ec408203336cece7a67bbb1b886942c5820f0`.  
**PR #112:** [Draft, open](https://github.com/hayferdahmer/RaskolClasses/pull/112), base `release/1.16.0`; branch `fix/1.16.0-live-smoke-regressions`.  
**Платформа:** Paper 26.2 + Java 25.

## 1. Исправления по live smoke test

- [x] Все три дерева специализаций видимы; просмотр вторичного дерева не меняет `mainSpec`.
- [x] Покупка и применение билдов во вторичных деревьях закрыты до полного изучения доступной ульты основной специализации.
- [x] Существующие вторичные ранги остаются видимыми; сброс отдельного дерева/узла не запрещён только из-за того, что дерево вторичное.
- [x] Добавлен полный сброс всех деревьев текущего класса одной storage batch-операцией с сохранением `mainSpec`.
- [x] Добавлены тесты атомарного полного сброса, сохранения main spec и persistence/reload.
- [x] Добавлен тест независимости: очистка одного дерева сохраняет ранги остальных после reload (коммит `f8f1f145e2ff0126a417c5f8d33474645d22add7`; CI ещё ожидается).
- [x] Damage Indicators для Path A, Path B и DoT используют независимый numeric-only TextDisplay и цвет школы.
- [x] Standard HUD не менялся; пользователь ранее подтвердил PASS.

## 2. CI — Forge #4738

[Forge run 47384250391](https://github.com/hayferdahmer/RaskolClasses/actions/runs/47384250391), PR head SHA `bdb1bd8051a81e6387db9f5de02a738ca9447192`:

- [x] Build & Test (Java 25), job `145220240157` — PASS.
- [x] Quality Gate (Spotless + SpotBugs), job `145220240601` — PASS.
- [x] Paper 26.2 Watchtower, job `145220768705` — PASS.
- [x] Path B settlement matrix — 7/7.
- [x] Path A settlement matrix — 4/4.
- [x] Damage Indicator matrix — Path B lethal ability, Path A vanilla Bukkit, DoT.
- [x] Black Mass main integration и nested-context probe — PASS.
- [ ] Повторить Forge после коммита нового storage regression test и документационных обновлений.

RIPS Official Signing Check и Signed Release Publication в run #4738 были SKIPPED. Verification artifact не создавался. Runtime log artifact: [ID 15865119703](https://github.com/hayferdahmer/RaskolClasses/actions/runs/47384250391/artifacts/15865119703).

### Characterization findings — не скрывать и не трактовать как PASS

Watchtower сохранил предупреждения по direct nested Black Mass delta, cancelled-hit lifesteal, multi-component Black Mass, DoT suppression interaction и Path A MONITOR-before-health-application. Они не провалили текущий runtime gate, но остаются открытыми предметами characterization/follow-up. В рамках PR #112 не менялись боевые формулы, коэффициенты и баланс.

## 3. Оставшиеся gates

- [ ] Повторный Forge на одном актуальном PR head SHA после всех изменений.
- [ ] Итоговое ревью всех 29 файлов PR diff, включая production, tests, workflows и docs.
- [ ] Решение о запуске Arena, Sentinel и Archivist на feature SHA (в текущем согласованном этапе они не запускались).
- [ ] Новый verification artifact — только после отдельного разрешения.
- [ ] Повторный live smoke test владельца на Paper 26.2 + Java 25.
- [ ] Отдельные разрешения на Ready, merge, tag и publication.

## 4. Публикация и запреты

- [ ] Перевод PR #112 в Ready — только по отдельному решению.
- [ ] Merge PR #112 в `release/1.16.0` — только по отдельному разрешению.
- [ ] Создание тега `v1.16.0` — только по отдельному разрешению.
- [ ] GitHub Release и Signed Release Publication — только после закрытия gates и отдельного разрешения.
- [ ] Production JAR и серверный deploy не выполнять без отдельного разрешения.

**Запрещено:** менять `main`; переводить PR #112/#110 в Ready без отдельного разрешения; сливать PR; создавать тег, GitHub Release или публиковать production JAR. RaskolNPC не трогать.
