# Релизный контрольный список — RaskolClasses 1.16.0

**Актуальный статус:** live smoke test выполнен; найдено три дефекта, один пункт подтверждён PASS. Исправления находятся в отдельной ветке; релиз заблокирован до CI и повторного smoke test.  
**Основная ветка:** `main` · SHA `21d713793adbbd15e6e223ba000542c4c339def2`.  
**Релизная ветка:** `release/1.16.0` · HEAD `988ec408203336cece7a67bbb1b886942c5820f0`.  
**PR #111:** слит в release branch; merge commit `ae52c59297f755d045c6e3b768c65857b8d01153`.  
**PR #110:** Draft, open, не слит; base `main`, head — release SHA.  
**Feature PR:** [#112](https://github.com/hayferdahmer/RaskolClasses/pull/112), Draft; branch `fix/1.16.0-live-smoke-regressions`, создана от release HEAD.  
**Платформа:** Paper 26.2 + Java 25.

## 1. Кодовая база и CI-доказательства

- [x] Кандидат использует стабильную версию `1.16.0`, без `-SNAPSHOT`.
- [x] Forge Build & Test + Quality Gate — run #4723, ID `47131769743`, attempt 2, на кодовом SHA `ae52c59297f755d045c6e3b768c65857b8d01153`.
- [x] Paper 26.2 Watchtower — job `144346289611` в run #4723, PASS на том же кодовом SHA.
- [x] Arena Combat CI Guard — run #300, ID `47131903079`, PASS на SHA `ae52c592...`; база сравнения — main SHA `21d713793adbbd15e6e223ba000542c4c339def2`.
- [x] Sentinel — RIPS Security — run ID `47150206335`, PASS на release SHA `988ec408...`: 23 PASS, 0 WARN, 0 FAIL; Java 25 — 164 теста, 0 failures/errors/skipped.
- [x] Archivist — Storage Integrity — run ID `47150253257`, PASS на release SHA `988ec408...`: Java 25 — 63 теста, 0 failures/errors/skipped.

Forge, Watchtower и Arena подтверждены на кодовом SHA PR #111. Между ним и release HEAD `988ec408...` были только документационные коммиты. Sentinel и Archivist выполнены уже на актуальном release HEAD.

## 2. Verification artifact, использованный для smoke test

- [x] RIPS Official Signing Check — job `144347570700`, PASS.
- [x] Artifact: `raskol-classes-1.16.0-official-verification`, ID `15739915738`.
- [x] Размер: 1,469,741 bytes.
- [x] SHA-256: `0c7a942dc89bb9ee2a3b278fe03a54444b6ad5038f8a4179bc9363dd30e679ba`.
- [x] [Artifact в GitHub Actions](https://github.com/hayferdahmer/RaskolClasses/actions/runs/47131769743/artifacts/15739915738).
- [x] Пользователь отдельно разрешил использовать именно этот уже созданный artifact для live smoke test.
- [x] Пользователь сообщил результаты проверки.

Этот artifact собран из кода SHA `ae52c592...`, до документационных коммитов release branch. Он не содержит текущих исправлений feature branch. Новый verification JAR не создавался. GitHub Release и tag-triggered publication не выполнялись.

## 3. Результаты live smoke test 2026-12-03

| Проверка | Результат | Фактическое наблюдение |
|---|---|---|
| Просмотр вторичных специализаций | FAIL | Деревья не должны скрываться; игрок должен видеть вложенные таланты |
| Полный сброс специализаций | FAIL | Сбрасывается только текущее дерево; очки в другом дереве остаются в глобальном счётчике |
| Damage Indicators от способностей | FAIL | Моб умирает от способности, но цифры нет; урон с руки отображается |
| Standard HUD | PASS | HUD стабилен, не исчезает |

Стартовый/runtime RIPS лог и SHA установленного JAR пользователь отдельно не описывал; эти пункты не отмечаются как подтверждённые.

## 4. Исправления в работе

Feature branch создана от `988ec408203336cece7a67bbb1b886942c5820f0`. Кодовый коммит до этого документационного обновления — `dcccf65926b3223731e9ba829c63926985a8c9e9`; текущий SHA фиксируется в PR и последующих CI runs.

- [x] Все три дерева видимы; просмотр вторичного дерева отделён от `mainSpec`.
- [x] Покупка/применение билдов во вторичных деревьях требуют покупки доступной ульты в основном дереве.
- [x] Существующие вторичные ранги не удаляются автоматически; сброс дерева/узла доступен.
- [x] Полный сброс очищает все ранги текущего класса одной synchronized batch-операцией и сохраняет `mainSpec`.
- [x] Damage Indicators используют snapshot точки попадания и независимый TextDisplay; текст numeric-only, цвет — по школе.
- [x] Paper Watchtower дополнен lethal-ability probe.
- [ ] Проверить код на feature branch через Forge Build & Test, Spotless/SpotBugs и Paper 26.2 Watchtower.
- [ ] Запустить Arena, Sentinel и Archivist на точном feature branch SHA.
- [ ] Провести повторный live smoke test после получения нового проверенного verification artifact.

**Важно:** Forge workflow автоматически выполняет RIPS Official Signing Check, который ранее создал verification artifact как побочный результат. Не запускать Forge/Signing и не создавать новый artifact без отдельного согласования пользователя. Новые unit/storage/Paper QA изменения пока не имеют CI PASS.

## 5. Публикация и запреты

- [ ] Финальное ревью feature PR и CI на одном SHA.
- [ ] Повторный live smoke test — все сценарии PASS.
- [ ] Отдельное разрешение пользователя на перевод PR #110 в Ready.
- [ ] Отдельное разрешение на merge PR #110.
- [ ] Отдельное разрешение на создание тега `v1.16.0`.
- [ ] Только после закрытия gates и отдельных разрешений — GitHub Release и Signed Release Publication.

**Запрещено до отдельных разрешений:** менять `main`, переводить PR #110 в Ready, сливать PR #110, создавать тег, GitHub Release или публиковать production JAR. Серверный deploy не выполнять.
