> **Исторический журнал кандидата 1.16.0.** Записи ниже сохраняют состояние на момент соответствующих проверок и намеренно не переписываются задним числом. Формулировки «не опубликован», «PR #110 Draft», старые SHA и candidate artifact IDs относятся к историческим срезам, а не к текущему состоянию проекта.
>
> **Фактический итог:** 1.16.0 выпущена 2026-12-06. PR #110 объединён в `main`; tag `v1.16.0` указывает на `a6e309d3e77c64968d83f16b8213e95525edb32f`; [GitHub Release опубликован](https://github.com/hayferdahmer/RaskolClasses/releases/tag/v1.16.0). Финальный JAR SHA-256: `47139e55bbe452225351ad65e0f29a001c78c91b706a2ecc55b672d156c014ad`. Signed Release Publication — PASS; Ed25519 signature и 639/639 RIPS manifest entries проверены. Итоговые сведения см. в [релизном checklist](RELEASE_1.16.0_CHECKLIST.md) и [DEVELOPMENT_STATUS](DEVELOPMENT_STATUS.md).
>
> ---
>
# Исправления дефектов live-проверки кандидата 1.16.0

## Актуальный статус — 2026-12-06

- Исправления специализаций и Damage Indicators объединены в `release/1.16.0` через PR #112, merge commit `8e687e4a4ebf7feabcc9460591ed990b5666d78b`.
- Forge #4744, attempt 2, прошёл Build & Test, Quality Gate, Paper 26.2 Watchtower и RIPS Official Signing Check. Verification artifact ID `15880832667`: Ed25519 signature valid, 639 manifest entries verified.
- PR #114 объединён в `main`; release branch синхронизирован с main merge commit `76d49881b300b9c628c497dd4cfb11fa3934d561`. PR #110 больше не конфликтует и имеет `mergeable=true`, но остаётся Draft.
- На PR #110 head SHA `76d49881` Forge Build/Test, Quality Gate, Watchtower, Arena, Sentinel и Archivist прошли. RIPS signing job на pull_request event был SKIPPED штатно.
- Новый verification artifact для SHA `76d49881` ещё не создан. Предыдущий artifact относится к SHA `8e687e4`; повторный live smoke test владельца на новом artifact остаётся обязательным.
- Публичный тег, GitHub Release, production JAR publication и deployment не выполнялись.

> Все последующие записи с датами 2026-12-03 и 2026-12-04 ниже — историческая хронология диагностики и промежуточных состояний. Их упоминания Draft/open для PR #112 и ожидания CI не описывают текущее состояние.


## Контекст

Основание: пользовательский live smoke test подписанного кандидата 1.16.0 на Paper 26.2 + Java 25.

Обнаружены три дефекта:
1. Не отображаются числа урона; необходимо цветовое различение школ.
2. После выбора основной специализации разрешена прокачка другого дерева.
3. Периодически кратковременно исчезает стандартный HUD; речь не о клиентском моде RaskolHUD.

Исходная точка ветки: `216e91ee07bcf1913a9177605e861b6ef99b3ab2` (`release/1.16.0`).

## Актуализация после live smoke test 2026-12-03

Владелец проверил verification JAR, созданный Forge #4723 из кодового SHA `ae52c59297f755d045c6e3b768c65857b8d01153`. Результат:

| Область | Результат | Наблюдение |
|---|---|---|
| GUI вторичных специализаций | FAIL | Вторичные деревья нельзя нормально просматривать; скрывать их было неверно |
| Полный сброс специализаций | FAIL | Сброс очищает только текущее дерево, оставляя вложенные очки в других деревьях |
| Damage Indicators | FAIL | Урон способностью убивает моба, но число не появляется; урон с руки отображается |
| Standard HUD | PASS | HUD стабилен и не исчезает |

Уточнённый контракт специализаций: все три дерева остаются видимыми; вторичное дерево доступно для просмотра, но покупка рангов закрыта до изучения ульты основной специализации. Полный сброс обязан очищать ранги всех деревьев класса одной операцией и сохранять выбор основной специализации.

Первое исправление, которое скрывало вторичные деревья и блокировало сбросы вне main tree, не соответствовало этому контракту. Оно заменяется реализацией, описанной в ADR-013 и `docs/architecture/V160_SPECIALIZATION_AND_DAMAGE_INDICATORS.md`.

Damage Indicators требуют проверки lethal-hit lifecycle: Path B уже вызывает presentation после атрибуции, но прежняя привязка TextDisplay к жизненному циклу цели не гарантирует отображение после убийства моба. Новый путь использует сохранённую точку попадания и независимый TextDisplay.

Работа ведётся в [Draft PR #112](https://github.com/hayferdahmer/RaskolClasses/pull/112), ветка `fix/1.16.0-live-smoke-regressions`, созданная от release HEAD `988ec408203336cece7a67bbb1b886942c5820f0`. Кодовый коммит до этого документационного обновления — `dcccf65926b3223731e9ba829c63926985a8c9e9`; CI на PR ещё не запускался, новый verification JAR не создавался.

## Результаты аудита и реализации

### Специализация — повторное исправление по уточнённому контракту

- Все три дерева класса остаются видимыми. Выбор дерева в GUI — только просмотр и не меняет `mainSpec`.
- Основное дерево прокачивается по обычным правилам. Покупка талантов и применение билдов во вторичных деревьях разрешены только после полного изучения доступного узла типа `ultimate` в основном дереве; один факт открытия ряда недостаточен.
- Сохранённые ранги вторичных деревьев остаются видимыми даже при закрытой прокачке. Они не удаляются автоматически.
- Сброс ранга и отдельного дерева разрешён для любого дерева текущего класса.
- Добавлен полный сброс всех деревьев: стоимость считается по `spentGlobal`, ранги очищаются одной synchronized batch-операцией, `mainSpec` сохраняется.
- Общий бюджет 46 очков и формулы талантов не меняются.
- Unit/storage tests покрывают gate, disabled ultimate и атомарную очистку рангов.

### Damage Indicators — lethal-hit lifecycle и numeric-only presentation

- Path A сохраняет UUID и координаты цели до применения урона; на MONITOR использует финальный ненулевой урон.
- Path B и DoT сохраняют координаты/UUID до нанесения урона и передают фактически применённый defensive-pool delta после `DamageAttribution`.
- Индикатор создаётся как независимый Paper `TextDisplay` в точке попадания; он не добавляется в passengers моба и поэтому не зависит от того, пережила ли цель lethal-hit.
- Текст содержит только число; цвет выбирается по школе. Критические маркеры, значки и суффиксы убраны.
- Положительные значения, округляющиеся к нулю при одном десятичном знаке, отображаются как `0.1`, чтобы не добавлять математические символы к числу.
- Плавное движение вверх запускается через Paper teleport interpolation на следующем тике. Используется одна общая lifecycle-задача, без per-hit scheduler tasks; caps — 256 глобально / 6 на цель.
- Watchtower получает отдельный lethal-ability probe с маркером `LETHAL_ABILITY_DAMAGE_INDICATOR_PASS`.
- Боевые формулы, caps, passive percentages и баланс не меняются.

### Стандартный HUD — PASS на live smoke test

- Первопричина предыдущего исчезновения была в том, что coordinator не переотправлял неизменившийся persistent frame и клиентский ActionBar истекал.
- Keepalive неизменившегося кадра раз в 1000 мс остаётся в коде.
- Владелец подтвердил на сервере: HUD не исчезает. Статус smoke test — PASS.
- В рамках текущего исправления HUD не меняется.

## План и критерии

1. Добавить регрессионные тесты на запрет мутаций чужого дерева специализации.
2. Добавить безопасные Damage Indicators: только итоговый ненулевой урон, цвет по School, критический удар отдельным оформлением, без повторов и внутренних carrier events.
3. Найти и устранить подтверждённую причину мигания стандартного HUD; тестировать lifecycle и channel ownership.
4. Обновить русскоязычные документы, changelog и release checklist.
5. Прогнать все CI-контуры на одном SHA: Forge Build & Test, Quality Gate, Paper 26.2 Watchtower, Arena, Sentinel, Archivist.

## Ограничения

- Не менять damage formulas, caps, coefficients, balance, XP curve или storage schema.
- Не удалять сохранённые ранги других специализаций автоматически.
- Не добавлять обязательную зависимость от стороннего Hologram-плагина без доказанной необходимости и согласованной архитектуры.
- Не изменять `main`, не переводить PR #110 в Ready и не выполнять merge, tag или публикацию релиза.
- Не трогать RaskolCore, RaskolVault, RaskolNPC или другие репозитории.

## Дополнительный аудит Path A / Path B и массовой нагрузки

| Источник | Фактический маршрут | Правило индикатора |
|---|---|---|
| Обычный ближний/дальний урон, моб, снаряд, питомец | Paper `EntityDamageEvent` → Path A → `VanillaDamageListener.onDamageMonitor` | Один индикатор финального ненулевого `getFinalDamage()`; питомец остаётся источником события как сущность, отдельная owner-attribution не подменяется |
| Способности и атаки, маршрутизированные через `CombatService.dealDamage` | Path B → физический/магический carrier events под suppression → defensive-pool attribution → единая публикация после обоих каналов | Один индикатор по сумме фактически применённых каналов; внутренние carrier events не публикуются |
| DoT (`DotService.tick`) | Отдельный подавленный Paper carrier event | Ранее пропускался Path A; теперь `CombatService.applyDotDamage` измеряет собственный defensive-pool delta и публикует один индикатор по исходной школе |
| Отражение Path A | Исходное попадание остаётся Path A; отражённый ответ выполняется отдельным Path B вызовом | Два индикатора только если фактически применены оба разных удара; это не дубль одного события |
| Проки и возвратный урон (`fromProc`) | Path B через `dealDamage` | Каждый самостоятельный фактически применённый proc-hit отображается один раз; внутренние carrier events подавлены |
| Второй удар / повтор удара | Отдельный Path B вызов после первого результата | Отдельное число для отдельного применённого удара |
| Отменённые / нулевые / suppressed carrier events | Path A MONITOR eligibility gate | Не отображаются |

### Ограничения и границы доказательства

- PetService отвечает за ownership/friendly-fire/retargeting, но не реализует универсальную подмену pet damager на владельца. Для индикатора это не требуется: Paper damage event от живой сущности проходит Path A. Owner attribution остаётся отдельной задачей и здесь не меняется.
- Системы, наносящие урон напрямую через Bukkit/Paper и не создающие `EntityDamageEvent` или не использующие `CombatService`, не могут быть гарантированно охвачены этим плагином; это зависит от стороннего API/реализации.
- Лимиты индикаторов ограничивают одновременно живые сущности: максимум 256 глобально и 6 на одну цель по умолчанию. При перегрузке удаляются самые старые индикаторы. Очистка и старт scroll interpolation обслуживаются одной общей задачей каждый тик, пока есть активные отображения; отдельная задача на каждый hit не создаётся.
- Использование Paper 26.2 Display/TextDisplay API сверено с официальным Javadoc; lethal-hit runtime probe добавлен в Watchtower. Реальная видимость и TPS на массовом live staging всё ещё требуют отдельной проверки.

## Изменения после исходного HEAD

- `HudChannelCoordinator`: периодический ActionBar keepalive для неизменившихся persistent frames.
- `HudChannelCoordinatorTest`: тесты idle keepalive и восстановления после notification TTL.
- `CombatService` + `DotService`: отдельная атрибутированная публикация фактического DoT урона.
- `DamageIndicatorService`: общий cleanup task, общий/per-target лимиты, ограничение времени жизни.
- `VanillaDamageListener` + `DamageIndicatorServiceTest`: общий eligibility gate для отменённого, suppressed, нулевого и нечислового урона.
- `config.yml`: явные параметры `damage-indicators.max-active-displays` и `damage-indicators.max-per-target`.


## Исправление ошибок CI запуска PR #111

Первый ручной прогон на `9deb22f58009ae2c36f202060e7150987da454a3` выявил две независимые причины:

1. Forge/Sentinel/Archivist: компиляция останавливалась на неверном импорте `org.bukkit.Display`. Импорт заменён на `org.bukkit.entity.Display`.
2. Arena workflow_dispatch: событие не предоставляет `pull_request.base.sha` или `before`, поэтому diff-аудитор получал пустую/неподходящую базу. Workflow теперь требует базовую ветку (по умолчанию `release/1.16.0`), получает её и вычисляет merge-base с HEAD. Для PR и push остаются event-specific SHA.

Добавлены unit-тесты разрешения базы diff-аудитора. Итоговый код PR #111 подтверждён Forge #4723 (Build/Test, Quality Gate, Watchtower PASS на `ae52c592...`) и Arena #300 на том же кодовом SHA.

## Arena #294 — содержательные регрессионные тесты

После запуска Arena #294 на SHA `2348db2e4df6b722cbae5593418cac30a1769847` были подтверждены два отсутствующих тестовых контракта: `DotService.java` и `src/main/resources/config.yml`.

- `DotService.tick()` теперь передаёт рассчитанный тик через отдельную production-границу `DotTickDamage.dispatch`, которая сохраняет cap factor, секунды тика, runtime scale и исходную школу, затем вызывает переданный attributed-damage adapter. В production adapter — `combat::applyDotDamage`.
- `DotServiceTest` проверяет точные аргументы dispatch и вычисление carrier damage, single dispatch, fail-closed поведение для нулевых/невалидных значений, а также стекование, refresh, expiry и extinguish DoT.
- `DotTickDamageTest` отдельно проверяет fail-closed поведение при переполнении carrier damage; таким образом, новый helper также имеет собственный соответствующий тест, а не полагается на тест соседнего сервиса.
- `DamageIndicatorConfigTest` читает реальный упакованный `config.yml`, а не fixture/копию, и проверяет `enabled=true`, `duration-ticks=24`, `height-offset=1.8`, `max-active-displays=256`, `max-per-target=6` и соответствие runtime clamp диапазонам.
- Проверка dispatch не является Paper integration test: фактический defensive-pool delta и появление TextDisplay ещё требуют отдельной runtime-проверки. Это ограничение не скрывается.

Это был статус до интеграции PR #111. Сейчас PR #111 слит в `release/1.16.0`; live smoke test выявил дополнительные дефекты. Новая ветка `fix/1.16.0-live-smoke-regressions` ожидает CI. Forge/Watchtower не запускать без отдельного согласования, поскольку signing job автоматически создаёт verification artifact.



## Дополнительные регрессионные проверки после Arena #295

На следующем этапе аудита пользователь разрешил усилить тесты и исправить только визуальное форматирование, без изменения боевых формул и баланса.

- Контракт тестов обновлён: `purchase` и `applyBuild` требуют полностью прокачанной доступной ульты основной специализации; `resetNode` и `resetTree` проверяют принадлежность дерева текущему классу, но не запрещают сброс вторичных деревьев.
- Этот тест специально не называется интеграционным: он проверяет структуру production-исходника, но не запускает Bukkit-сервис с настоящими или mock-объектами. Полная интеграционная проверка остаётся отдельным требованием.
- В `DamageIndicatorService.formatDamage` десятичное форматирование выполняется через `BigDecimal` с `HALF_UP`. Положительный урон, который при выводе с одним десятичным знаком дал бы `0.0`, отображается как `0.1`, чтобы весь текст индикатора оставался числовым.
- Добавлены тесты значений 0.04, 0.049, `Double.MIN_VALUE`, 0.05, 0.14 и 0.15. Это только presentation-layer изменение: damage pipeline, расчёт итогового урона, caps, coefficients и balance не изменены.
- Arena #295 прошла на предыдущем SHA `5e93b2cf871bef19bd88db1ced5223c9dd52ce3e`; она не покрывает эти новые коммиты. Все проверки на актуальном HEAD должны быть выполнены заново и привязаны к одному SHA.
- На момент этого исторического среза PR #111 ещё ожидал интеграции. Сейчас он слит в `release/1.16.0`; текущие ограничения относятся к PR #110 и новой follow-up ветке. Никакого merge PR #110, тега, релиза, публикации JAR или серверного деплоя без отдельного разрешения.


Исторический кодовый SHA PR #111 перед интеграцией: `8569b0f2ec8b3500e45c4c15cde188f326dc8713`. PR #111 впоследствии слит; текущие исправления ведутся в отдельной ветке `fix/1.16.0-live-smoke-regressions`.


## Текущий контроль после smoke test

- База исправлений: `release/1.16.0` HEAD `988ec408203336cece7a67bbb1b886942c5820f0`.
- Feature PR: [#112](https://github.com/hayferdahmer/RaskolClasses/pull/112), Draft; branch `fix/1.16.0-live-smoke-regressions`.
- Новые unit/storage и Paper Watchtower проверки добавлены; результат CI на feature branch ожидается.
- PR #110 остаётся Draft. `main`, тег `v1.16.0`, GitHub Release и production publication не затрагиваются.
- Новый verification artifact не создавался. Запуск Forge, который автоматически создаёт verification artifact, требует отдельного согласования.

## Актуальный статус PR #112 — 2026-12-04

- PR #112 остаётся Draft/open, base `release/1.16.0`; актуальная ветка — `fix/1.16.0-live-smoke-regressions`.
- Forge #4738 на PR head SHA `bdb1bd8051a81e6387db9f5de02a738ca9447192`: Build & Test PASS, Quality Gate PASS, Paper 26.2 Watchtower PASS.
- Watchtower подтвердил lethal Path B, vanilla Path A и DoT Damage Indicators; общий marker: `DAMAGE_INDICATOR_MATRIX_PASS pathA=true pathB=true dot=true`.
- Path B settlement: 7/7; Path A settlement: 4/4; Black Mass main integration/nested-context probe PASS.
- Characterization warnings по Black Mass nested/cancelled/multi-component, DoT suppression и Path A MONITOR-before-health-application сохранены как открытые наблюдения, а не устранённые дефекты.
- Дополнительный storage regression test независимости сброса одного дерева добавлен коммитом `f8f1f145e2ff0126a417c5f8d33474645d22add7`; ожидает CI на новом SHA.
- RIPS signing/publication jobs в Forge #4738 SKIPPED; новый verification artifact не создавался.
- Следующие gates: повторный Forge на окончательном SHA, финальное ревью diff и повторный live smoke test владельца после отдельного решения по verification artifact.

PR #112 не переводить в Ready и не сливать без отдельного разрешения. `main`, тег `v1.16.0`, GitHub Release, production JAR и серверный deploy не затрагивать.
