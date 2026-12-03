# Исправления дефектов live-проверки кандидата 1.16.0

## Контекст

Основание: пользовательский live smoke test подписанного кандидата 1.16.0 на Paper 26.2 + Java 25.

Обнаружены три дефекта:
1. Не отображаются числа урона; необходимо цветовое различение школ.
2. После выбора основной специализации разрешена прокачка другого дерева.
3. Периодически кратковременно исчезает стандартный HUD; речь не о клиентском моде RaskolHUD.

Исходная точка ветки: `216e91ee07bcf1913a9177605e861b6ef99b3ab2` (`release/1.16.0`).

## Результаты аудита и реализации

### Специализация — исправление внесено

- В `Spec2Service` проверка совпадения дерева с сохранённой основной специализацией добавлена в `purchase`, `applyBuild`, `resetTree` и `resetNode`.
- GUI больше не предлагает переключение на вторичные деревья.
- Существующие сохранённые ранги других деревьев не удаляются и не перезаписываются.
- Добавлены тесты политики выбора main specialization и контрактных отказов. Полный CI ещё ожидается.

### Damage Indicators — аудит расширен, исправления внесены, CI ожидается

- Используется каноническая модель `School`: PHYSICAL, FIRE, FROST, NATURE, SHADOW, HOLY, ARCANE, TRUE.
- Новый `DamageIndicatorService` использует встроенный Paper `TextDisplay`, как уже существующая подсистема CCFeedback. Обязательная зависимость от DecentHolograms не добавляется.
- Path B публикует число один раз после измерения фактически применённого урона; подавленные synthetic carrier events не отображаются.
- Path A публикует число на MONITOR по финальному ненулевому урону; отменённые и suppressed-события пропускаются.
- Обнаружено исключение: DoT наносит подавленный Paper damage event напрямую из `DotService`, поэтому прежний MONITOR намеренно его пропускал. Добавлен отдельный `CombatService.applyDotDamage`: он измеряет defensive-pool delta через `DamageAttribution`, исключает вложенный урон и публикует только фактически прошедший DoT.
- Для массовых боёв удалены отдельные delayed scheduler tasks на каждый hit. Теперь одна общая cleanup-задача обслуживает ограниченный реестр display entities; введены лимиты `max-active-displays=256` и `max-per-target=6`, старейшие индикаторы вытесняются при достижении лимита.
- Path A и сервис отображения используют общий eligibility gate: отменённый, suppressed, нулевой, отрицательный и нечисловой урон не отображается.
- Школы имеют отдельные цвета; критический удар получает маркер `✦` и усиленное оформление.
- Настройки по умолчанию: `damage-indicators.enabled=true`, `duration-ticks=24`, `height-offset=1.8`. Их можно переопределить в корневом разделе config.yml.
- Добавлены тесты цветов, форматирования и выбора школы. Полный CI и live-проверка ещё не выполнены.

### Стандартный HUD — первопричина найдена, исправление внесено

- В режиме `hp-display.mode: actionbar` `HpBarService.sendUnifiedActionbar()` публикует persistent ActionBar с HP и ресурсом.
- `HudChannelCoordinator.sameActionBar()` ранее сравнивал ID и payload и подавлял повторную отправку неизменившегося кадра. При полном простое payload не менялся, поэтому клиентский ActionBar истекал и оставался невидимым.
- Добавлен keepalive неизменившегося активного ActionBar не реже одного раза в 1000 мс. Это повторная публикация того же кадра, а не очистка/пересоздание канала.
- Добавлены тесты: до истечения keepalive лишняя отправка не выполняется; после 1000 мс persistent frame обновляется; после завершения transient notification persistent frame восстанавливается и продолжает keepalive.
- Reload/session cleanup продолжает использовать прежних lifecycle owners и coordinator; отдельный конкурирующий scheduler не добавлен.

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
- Лимиты индикаторов ограничивают одновременно живые сущности: максимум 256 глобально и 6 на одну цель по умолчанию. При перегрузке удаляются самые старые индикаторы. Очистка обслуживается одной общей задачей каждые 5 тиков, а не задачей на каждый hit.
- Ещё требуется подтвердить Paper 26.2 API/поведение на CI и проверить реальный TPS/видимость в staging массовом бою. Само наличие лимитов не заменяет нагрузочный прогон.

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

Добавлены unit-тесты разрешения базы diff-аудитора. Эти изменения внесены в PR #111; их корректность ещё должна быть подтверждена повторным CI. Нельзя считать ни компиляцию, ни Arena исправленными до PASS повторных запусков на одном SHA.

## Arena #294 — содержательные регрессионные тесты

После запуска Arena #294 на SHA `2348db2e4df6b722cbae5593418cac30a1769847` были подтверждены два отсутствующих тестовых контракта: `DotService.java` и `src/main/resources/config.yml`.

- `DotService.tick()` теперь передаёт рассчитанный тик через отдельную production-границу `DotTickDamage.dispatch`, которая сохраняет cap factor, секунды тика, runtime scale и исходную школу, затем вызывает переданный attributed-damage adapter. В production adapter — `combat::applyDotDamage`.
- `DotServiceTest` проверяет точные аргументы dispatch и вычисление carrier damage, single dispatch, fail-closed поведение для нулевых/невалидных значений, а также стекование, refresh, expiry и extinguish DoT.
- `DotTickDamageTest` отдельно проверяет fail-closed поведение при переполнении carrier damage; таким образом, новый helper также имеет собственный соответствующий тест, а не полагается на тест соседнего сервиса.
- `DamageIndicatorConfigTest` читает реальный упакованный `config.yml`, а не fixture/копию, и проверяет `enabled=true`, `duration-ticks=24`, `height-offset=1.8`, `max-active-displays=256`, `max-per-target=6` и соответствие runtime clamp диапазонам.
- Проверка dispatch не является Paper integration test: фактический defensive-pool delta и появление TextDisplay ещё требуют отдельной runtime-проверки. Это ограничение не скрывается.

Повторный запуск пока не выполнялся. Сначала требуется статически проверить новые тесты, production wiring и документацию. Следующий CI шаг — только Arena; Forge, Sentinel и Archivist не запускать. PR #111 остаётся Draft, `main` и release-процесс не затрагиваются.

