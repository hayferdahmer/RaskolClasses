# Текущий статус разработки

**Актуальный срез:** 2026-12-03, после live smoke test владельца.  
**Основная ветка:** `main` · SHA `21d713793adbbd15e6e223ba000542c4c339def2`.  
**Релизная ветка:** `release/1.16.0` · HEAD `988ec408203336cece7a67bbb1b886942c5820f0`.  
**PR #111:** слит в release branch; merge commit `ae52c59297f755d045c6e3b768c65857b8d01153`.  
**PR #110:** открыт, Draft, не слит; base `main`, head совпадает с release HEAD.  
**Платформа:** Paper 26.2 + Java 25.

## Release candidate 1.16.0 — подтверждённые CI

| Контур | Run / Job | SHA | Результат |
|---|---|---|---|
| Forge Build & Test + Quality Gate | Run #4723 · ID `47131769743` · attempt 2 | `ae52c592...` | PASS |
| Paper 26.2 Watchtower | Job `144346289611` в run #4723 | `ae52c592...` | PASS |
| Arena Combat CI Guard | Run #300 · ID `47131903079` | `ae52c592...` | PASS |
| RIPS Official Signing Check | Job `144347570700` | `ae52c592...` | PASS; verification artifact создан |
| Sentinel — RIPS Security | Run ID `47150206335` | `988ec408...` | PASS: 23 PASS, 0 WARN, 0 FAIL; 164 Java tests |
| Archivist — Storage Integrity | Run ID `47150253257` | `988ec408...` | PASS: 63 Java tests, 0 failures/errors/skipped |

Forge, Watchtower и Arena прошли на кодовом merge SHA PR #111. Между `ae52c592...` и актуальным release HEAD `988ec408...` были только документационные коммиты. Sentinel и Archivist выполнены на актуальном release HEAD.

Ссылки:
- [Forge #4723](https://github.com/hayferdahmer/RaskolClasses/actions/runs/47131769743)
- [Arena #300](https://github.com/hayferdahmer/RaskolClasses/actions/runs/47131903079)
- [Sentinel](https://github.com/hayferdahmer/RaskolClasses/actions/runs/47150206335)
- [Archivist](https://github.com/hayferdahmer/RaskolClasses/actions/runs/47150253257)

## RIPS verification artifact

В повторном Forge #4723 автоматически выполнился RIPS Official Signing Check и создал artifact. Пользователь отдельно разрешил использовать именно этот уже созданный artifact для live smoke test.

- Artifact: `raskol-classes-1.16.0-official-verification`.
- ID: `15739915738`; размер 1,469,741 bytes.
- SHA-256: `0c7a942dc89bb9ee2a3b278fe03a54444b6ad5038f8a4179bc9363dd30e679ba`.
- [Artifact URL](https://github.com/hayferdahmer/RaskolClasses/actions/runs/47131769743/artifacts/15739915738).

GitHub Release не создавался, tag-triggered publication был пропущен. Новый verification artifact не создавался.

## Результат live smoke test владельца — 2026-12-03

| Область | Результат |
|---|---|
| GUI вторичных специализаций | FAIL — деревья скрыты вместо режима просмотра |
| Полный сброс специализаций | FAIL — сбрасывается только текущее дерево, очки других деревьев остаются |
| Damage Indicators от способностей | FAIL — lethal ability hit убивает моба, но число не появляется; урон с руки отображается |
| Standard HUD | PASS — стабилен и не исчезает |

Пользователь подтвердил, что HUD исправлен. В рамках текущей работы HUD не меняется.

## Feature branch — исправления live smoke test

**PR #112:** [Draft](https://github.com/hayferdahmer/RaskolClasses/pull/112), base `release/1.16.0`; branch `fix/1.16.0-live-smoke-regressions`  
**База:** release HEAD `988ec408203336cece7a67bbb1b886942c5820f0`.  
**Состояние:** кодовый коммит до этого документационного обновления — `dcccf65926b3223731e9ba829c63926985a8c9e9`; текущий SHA фиксируется в PR и последующих CI runs.  
**CI на feature branch:** ещё не запускался; PASS не заявляется.

Реализовано в ветке:
- GUI снова показывает все три дерева; просмотр не меняет основную специализацию.
- Покупка/применение билдов во вторичных деревьях закрыты до покупки доступного `ultimate` в основном дереве.
- Существующие вторичные ранги остаются видимыми; сброс отдельного дерева/узла разрешён.
- Добавлен полный атомарный сброс всех деревьев класса с сохранением `mainSpec` и существующей формулы стоимости.
- Path A, Path B и DoT используют snapshot точки попадания и UUID; TextDisplay независим от entity-passenger lifecycle.
- Текст урона — только число и цвет школы; критические символы/значки убраны; числа плавно перемещаются вверх.
- Paper Watchtower получил lethal ability damage indicator probe с marker `LETHAL_ABILITY_DAMAGE_INDICATOR_PASS`.
- Русскоязычные ADR, архитектурные контракты, storage и release docs обновлены.

**Проверки:** unit/storage/Paper QA изменения добавлены, но CI на feature branch ещё не подтверждён. Forge включает автоматический RIPS Official Signing Check, который ранее создавал verification artifact. Не запускать Forge/Signing и не создавать новый artifact без отдельного согласования владельца. Arena, Sentinel и Archivist должны быть запущены на одном точном feature SHA; Paper Watchtower требует Forge и отдельного согласования из-за signing side effect.

## Оставшиеся gates и ограничения

- [ ] Провести финальное ревью feature branch.
- [ ] Подтвердить Forge Build & Test, Spotless, SpotBugs и Paper 26.2 Watchtower на одном SHA после согласования artifact side effect.
- [ ] Подтвердить Arena, Sentinel и Archivist на точном feature SHA.
- [ ] Получить CI PASS, затем создать новый verification artifact только после отдельного разрешения.
- [ ] Повторить live smoke test на Paper 26.2 + Java 25; все сценарии должны быть PASS.
- [ ] После этого — отдельные разрешения на Ready, merge, tag и публикацию.

**Запреты сохраняются:** PR #110 остаётся Draft; `main` не изменять; PR #110 не переводить в Ready и не сливать; тег `v1.16.0`, GitHub Release и production publication не создавать; серверный deploy не выполнять.

## Правило доказательств

Для каждого контура фиксировать точный SHA, run ID, job ID, attempt и conclusion. Не смешивать PR synthetic merge SHA, feature branch SHA и release merge SHA. Успешный signing check и Actions artifact не равны опубликованному релизу и не заменяют live smoke test.


## Архив предыдущих срезов

Ниже сохранены записи предыдущих этапов разработки. Их статусы и SHA относятся к датам соответствующих записей и не описывают текущее состояние release candidate.

---

**Срез:** 2026-12-03  
**Основная ветка:** `main` · **HEAD:** `21d713793adbbd15e6e223ba000542c4c339def2`  
**Релизная ветка:** `release/1.16.0` · **PR:** [#110](https://github.com/hayferdahmer/RaskolClasses/pull/110) (Draft, open, не слит)  
**Кандидат HEAD:** `b1141411a8ab0bf0511f1cdc12844a06dfd62650`  
**Версия main:** `1.16.0-SNAPSHOT` · **Версия кандидата:** `1.16.0`  
**Последний официальный релиз:** `v1.15.8`

## Mainline — подтверждённое состояние

Интегрированы:
- PR #97 — `bd6ea3ef1f7373a77298591a7c0a15df7137e5a4`.
- PR #105 — `85685f27f134a1b5d39ab683f7491bf1cd52236b`.
- PR #108 — `21d713793adbbd15e6e223ba000542c4c339def2`.

Все пять post-merge workflows прошли на одном SHA `21d713793adbbd15e6e223ba000542c4c339def2`:

| Контур | Run ID | Результат |
|---|---:|---|
| RASKOL Forge — Build & Release | 47057878296 | success |
| RASKOL Arena — Combat CI Guard | 47057878186 | success |
| RASKOL Chronicle — Live Badges | 47057878189 | success |
| RASKOL Sentinel — RIPS Security | 47057878198 | success |
| RASKOL Archivist — Storage Integrity CI | 47057878149 | success |

## Release candidate 1.16.0 — проверенное состояние

Все результаты ниже относятся к release candidate HEAD `b1141411a8ab0bf0511f1cdc12844a06dfd62650`, а не к main:

| Контур | Run ID | Результат |
|---|---:|---|
| RASKOL Forge — Build & Test, Quality Gate, Paper 26.2 Watchtower | 47060018470 | PASS |
| RASKOL Arena — Combat CI Guard | 47060018537 | PASS |
| RASKOL Sentinel — RIPS Security | 47060018382 | PASS |
| RASKOL Archivist — Storage Integrity | 47060018427 | PASS |
| RIPS Official Signing Check | 47060595081 · job 144101040884 | PASS |

Forge подтвердил Maven verify, packaged `plugin.yml: version: 1.16.0`, release artifact metadata и загрузку build/coverage artifacts. Maven: 877 тестов, 0 failures, 0 errors, 0 skipped. Quality Gate: Spotless и SpotBugs без находок. Paper 26.2 Watchtower прошёл в изолированной среде CI.

RIPS signing-verification сформировал подписанный OFFICIAL verification JAR. Actions artifact: `raskol-classes-1.16.0-official-verification`, ID `15698525535`. SHA-256 JAR:

```text
376bf659401c7bfc3c7a6da884f7fd4b3806a9ddb5bbd5e569c9643a3e253d95
```

Это временный verification artifact, а не опубликованный GitHub Release asset.

## Фактическое состояние RPG Foundation

| Направление | Состояние | Релизный контроль |
|---|---|---|
| Character progression | Уровни 1–60, PvE XP, квестовый reward ledger, admin-команды | Включено в кандидата; CI PASS |
| Unified storage | `characters.yml` schema v3: прогрессия, Spec 2.0 и reward ledger | Migration/storage CI PASS |
| Spec 2.0 storage | `Spec2Storage` — совместимый фасад; legacy migration интегрирована | Storage Integrity PASS |
| XP placeholders | `%raskolclasses_xp%`, `%raskolclasses_xp_to_next%` | Packaged metadata и build проверены |
| Class Lock | Базовая реализация интегрирована | Live-validation относится к 1.16.1 |
| Soul Tome & Equipment | Следующий функциональный этап | Release train относит завершение к 1.16.4 |

## Оставшийся gate 1.16.0

- [ ] Провести live smoke test подписанного OFFICIAL verification JAR на реальном Paper 26.2 + Java 25 сервере владельца.
- [ ] Подтвердить стартовый RIPS `VERIFIED` и runtime-переход `RUNNING → VERIFIED`; сохранить лог и сверить SHA-256.
- [ ] После smoke test выполнить финальное ревью и отдельно получить разрешения на перевод PR в Ready, merge, создание тега и публикацию.

**Запрет до отдельных подтверждений:** PR #110 остаётся Draft; не переводить его в Ready и не сливать. Не создавать тег `v1.16.0`, GitHub Release и не публиковать production JAR. `main` не изменять.

## Правило обновления

После каждого значимого изменения фиксировать точный HEAD SHA, PR state, run ID и conclusion каждого CI-контура. Не смешивать доказательства разных SHA; не объявлять DEVELOPMENT artifact официальным.

## PR #111 — исправления live smoke test (Draft)

**База:** `release/1.16.0`. **Main не менялся.** PR #111 остаётся Draft; CI на текущем HEAD ещё не запускался.

### Уже внесено в ветку

- Damage Indicators: Path A и Path B используют общий eligibility gate; внутренние suppressed carrier events не дублируются.
- DoT ранее не отображался, потому что его Paper carrier event подавлялся. Добавлен отдельный атрибутированный путь `CombatService.applyDotDamage`, который публикует только фактически снятый defensive pool с учётом absorption и вложенного урона.
- Pet hit остаётся обычным Paper damage event и проходит Path A; owner attribution не подменяется.
- Отражение и самостоятельные proc/повторные удары получают отдельные индикаторы только как отдельные реально применённые hit.
- Damage Indicator lifecycle ограничен budget: 256 глобально / 6 на цель, одна общая cleanup-задача каждые 5 тиков, без отдельной отложенной задачи на каждый hit.
- Spec2 mutation policy теперь сверяет дерево не только с сохранённой основной специализацией, но и с текущим классом; проверяются покупка, build, сброс дерева и сброс узла.
- Найдена причина пропажи ActionBar в простое: одинаковый persistent payload не переотправлялся, и клиентский ActionBar истекал. Добавлен keepalive раз в 1000 мс.

### Тесты и оставшиеся доказательства

- Добавлены тесты для idle ActionBar keepalive и восстановления после transient notification.
- Добавлены тесты eligibility gate и ограниченного budget (per-target eviction, global burst cap, removal, invalid limits).
- Существующие тесты `DamageAttribution` покрывают nested scopes и absorption; полный integration/runtime путь DoT ещё требует CI и Paper QA.
- Forge, Quality Gate, Arena, Sentinel, Archivist и Paper 26.2 Watchtower ещё не подтверждены на одном SHA PR #111. Текущий кодовый SHA перед документационным обновлением: `3457a79b97a2b1901aeabb2ca48f88d1c52c277f`.
- GitHub Actions connector не предоставляет запуск `workflow_dispatch`; ручной запуск нужен через Actions UI: Forge (включает Quality Gate и Watchtower), Arena, Sentinel и Archivist — все на ветке `fix/1.16.0-release-candidate-live-defects`.
- RIPS Official Signing Check намеренно разрешён только на `main` и `release/1.16.0`; на feature branch PR #111 он будет skipped. Новый подписанный кандидат можно сформировать только после отдельного разрешения и интеграции PR #111 в `release/1.16.0`, затем ручного Forge run на этой release-ветке.
- Нагрузка реального сервера и повторный live smoke test не выполнены; это отдельный обязательный gate.

**Статус:** реализация продолжается; не считать три live-дефекта закрытыми до PASS CI и повторного серверного smoke test. Не менять main, не переводить PR #110/#111 в Ready, не выполнять merge/tag/release/publication.


## Повторный CI после исправления блокирующих ошибок PR #111

- Первые ручные запуски на SHA `9deb22f58009ae2c36f202060e7150987da454a3` завершились failure: Forge, Sentinel и Archivist остановились на неверном импорте Bukkit Display; Arena получил некорректную базу diff для workflow_dispatch и сравнил несвязанный диапазон.
- Исправлен импорт: `org.bukkit.entity.Display`.
- Arena workflow теперь принимает явный `base_ref` (по умолчанию `release/1.16.0`) и вычисляет `git merge-base HEAD origin/<base_ref>` для ручного запуска; для pull_request и push использует соответствующие event SHA. При отсутствии валидной базы workflow завершается с понятной ошибкой, не выполняя аудит по пустой/несвязанной базе.
- В `check_combat_diff.py` добавлено fail-closed разрешение базы для workflow_dispatch; добавлены unit-тесты на вычисление merge-base, приоритет явного SHA и отсутствие base_ref.
- Новые проверки ещё не запускались на итоговом HEAD. До их запуска все четыре контура считаются PENDING; Paper Watchtower также PENDING.
- Для повторного запуска использовать один и тот же актуальный SHA ветки `fix/1.16.0-release-candidate-live-defects`: Forge, Arena (base_ref=`release/1.16.0`), Sentinel, Archivist. Не запускать signing/publication.
- PR #111 остаётся Draft; merge, перевод в Ready, изменение main, tag/release и публикация запрещены без отдельного разрешения.

## Arena #294 — устранение реальных пробелов тестового покрытия

- На SHA `2348db2e4df6b722cbae5593418cac30a1769847` ручной запуск Arena #294 корректно сравнил ветку с merge-base `216e91ee07bcf1913a9177605e861b6ef99b3ab2`; проверки схем, Python-тесты аудитора и подготовка diff прошли.
- Оставшиеся ошибки были содержательными: изменённый `DotService.java` не имел сопровождающего `DotServiceTest`, а `config.yml` — теста конфигурационного контракта.
- Выделена package-private граница `DotTickDamage.dispatch`, которой теперь пользуется production `DotService.tick()`. Она рассчитывает carrier damage из formula damage, cap factor, длительности тика и entity scale, проверяет конечность/положительность значений и ровно один раз передаёт цель, владельца, сумму и исходную школу callback-у `CombatService.applyDotDamage`.
- `DotServiceTest` проверяет реальную production-точку dispatch: точные target/owner/school, вычисленную сумму carrier damage, отсутствие вызова для нулевых/нечисловых/невалидных значений; дополнительно проверяются refresh/stack cap/expiry DoT и правила extinguish.
- `DotTickDamageTest` отдельно проверяет fail-closed поведение при арифметическом переполнении carrier damage. Так обе изменённые combat-исходника (`DotService.java` и `DotTickDamage.java`) имеют соответствующие тесты по правилам Arena.
- `DamageIndicatorConfigTest` загружает ресурс `config.yml` из classpath через Bukkit `YamlConfiguration`, проверяет включение и реальные значения duration/height/global cap/per-target cap, а также диапазоны, соответствующие runtime clamp в `DamageIndicatorService`.
- Эти unit-тесты проверяют границу передачи и конфигурационный контракт, но не заменяют Paper integration test фактического изменения health/absorption и создания TextDisplay. Такой runtime-доказательный статус остаётся PENDING.
- Следующий разрешённый CI шаг после статической проверки файлов и diff — только Arena на актуальном SHA. Forge, Sentinel и Archivist не запускать по этому поручению.

**Ограничения сохраняются:** PR #111 остаётся Draft; `main` не меняется; merge, Ready, tag, release, signing/publication и серверный deploy не выполняются.



## PR #111 — дополнительное усиление тестов и точности Damage Indicators

**Последний кодовый SHA до документальных коммитов:** `8569b0f2ec8b3500e45c4c15cde188f326dc8713`.  
**PR #111:** Draft, open, base `release/1.16.0`; `main` не менялся.

- `Spec2ServiceTest`: сохранён тест общей политики текущего класса/main specialization и добавлен source-contract тест для всех четырёх mutation entry points: `purchase`, `resetTree`, `resetNode`, `applyBuild`. Проверяется наличие отказа `WRONG_SPECIALIZATION` и расположение проверки до первой операции изменения рангов/хранилища.
- Важно о границе доказательства: это структурный регрессионный тест исходника, а не Bukkit/Paper integration test и не вызов сервиса с реальными Player/Storage объектами. Для полного runtime доказательства всё ещё нужны отдельные интеграционные проверки.
- `DamageIndicatorService.formatDamage`: форматирование переведено на десятичное округление HALF_UP. Положительное значение, которое при точности 0.1 округлилось бы к `0.0`, теперь отображается как `<0.1`; значения от порога округления сохраняют обычный формат с одним десятичным знаком.
- `DamageIndicatorServiceTest`: добавлены проверки 0.04, 0.049, минимального положительного double, порогового 0.05 и округления 0.14/0.15. Изменяется только текст отображения; боевые значения, формулы, коэффициенты и баланс не затрагиваются.
- Эти изменения пока не проходили Forge/Maven, Quality Gate, Sentinel или Archivist на новом SHA. Arena #295 на прежнем SHA `5e93b2cf871bef19bd88db1ced5223c9dd52ce3e` не считается проверкой новых коммитов.
- Следующий контроль — статическая проверка итогового diff и запуск необходимых CI на едином актуальном SHA. PR остаётся Draft; merge, Ready, tag, release, signing/publication и серверный deploy не выполняются.
