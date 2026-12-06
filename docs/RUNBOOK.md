<p align="center">
  <img src="assets/headers/runbook.svg" alt="RUNBOOK — Книга хранителя очага" width="100%"/>
</p>

# Runbook

## 1.16.0. Выпущенная версия и эксплуатационный статус

<badge> </badge>

**Статус:** `1.16.0 RELEASED`. Официальный GitHub Release: [v1.16.0](https://github.com/hayferdahmer/RaskolClasses/releases/tag/v1.16.0). Тег указывает на `main` commit `a6e309d3e77c64968d83f16b8213e95525edb32f`; PR #110 объединён. Платформа — Paper 26.2 + Java 25.

**Официальный production artifact:** [raskol-classes-1.16.0.jar](https://github.com/hayferdahmer/RaskolClasses/releases/download/v1.16.0/raskol-classes-1.16.0.jar). SHA-256: `47139e55bbe452225351ad65e0f29a001c78c91b706a2ecc55b672d156c014ad`. Release pipeline выполнил RIPS signing policy и Ed25519 signing; независимая проверка подписи, build identity и всех 639 manifest entries завершилась PASS. Build type — `OFFICIAL`.

**CI на release commit:** Forge #47688208556 — Build & Test, Quality Gate, Paper 26.2 Watchtower и Signed Release Publication — PASS; Arena #47687170609, Sentinel #47687170635, Archivist #47687170552 и Chronicle #47687170537 — PASS. Первичный Maven Central HTTP 429 был transient dependency-resolution failure; повторный запуск завершился успешно.

**Live validation:** владелец подтвердил smoke test подписанного verification JAR на Paper 26.2 + Java 25. Это подтверждение не следует путать с отдельным независимым запуском финального release asset на production; ассистент не подключается к production-серверу.

**RPG Foundation 1.16.0:** собственная прогрессия персонажа 1–60, `characters.yml` storage schema v3, PvE XP, quest reward ledger, административные команды `/rc xp`, XP placeholders и единое хранилище профиля + Spec 2.0 входят в выпуск. AuraSkills больше не является источником уровня/опыта и удалён из интеграций плагина. Старые `spec2-storage.yml` и `spec2.yml` мигрируются с backup и fail-closed поведением.

**Следующий патч — 1.16.1 Class System & Class Book:** live-валидация Class Lock на фактической конфигурации LuckPerms, развитие книги класса, специализаций и GUI. Soul Tome `replace` и Equipment остаются в 1.16.4. Согласованный scope всей серии остаётся в 1.16.x.

**Production installation:** устанавливайте только официальный OFFICIAL JAR из GitHub Releases. Обычный `mvn verify` создаёт DEVELOPMENT-сборку и не предназначен для production. Не включайте `-Draskol.rips.development=true` на production; после замены JAR выполняйте полный перезапуск, не используйте `/reload` или PlugMan. Не изменяйте подписанный JAR и встроенные RIPS-ресурсы.

**RIPS:** при старте ожидается `VERIFIED`; runtime integrity monitor должен перейти `NOT_STARTED → RUNNING → VERIFIED`. Значение `checkedFiles` зависит от состава конкретного JAR; сверяйте его с manifest соответствующей сборки.

**Class Lock / LuckPerms:** у каждого игрока должна быть ровно одна эффективная группа `class_<NAME>`, и она должна быть primary group. При нескольких class-группах, неизвестной `class_*` или class-группе не в primary плагин не выбирает класс произвольно; нужно исправить членство/веса групп через LuckPerms. Фолиант выполняет смену группы только через API с проверкой итоговой primary-группы и откатом при неуспехе.

**Spec 2.0 при конфликте класса:** сохранённая основная специализация и ранги не удаляются, пока LuckPerms не вернёт однозначный класс. В этот период ролевые пассивки не применяются. Когда класс подтверждён, несовместимая основная спека сбрасывается, а ранги деревьев чужих классов очищаются.
---
---

## Историческая запись 1.15.8. Production-конфигурация и проверка RIPS

**Подтверждённая production-конфигурация:** Paper 26.2 (серверная сборка `26.2-112-c9e894d`) + Java 25. RaskolClasses 1.15.8 успешно включился на сервере. Стартовая проверка RIPS завершилась `VERIFIED`, проверено `checkedFiles=392`.

**Проверка runtime integrity:** через 30 минут после запуска монитор перешёл `NOT_STARTED -> RUNNING -> VERIFIED`. Это подтверждает успешное выполнение повторной проверки целостности на работающем сервере. Это не заменяет отдельное функциональное тестирование каждой игровой механики.

**Целевая сборочная конфигурация:** JDK 25, Java release 25, Paper API `26.2.build.135-stable`, `api-version: '26.2'`. Для проверенного commit CI завершил Build, Analyze и signing-verification успешно; тестовый прогон: 453 теста, 0 failures, 0 errors, 0 skipped. В ручном verification run job публикации Release был пропущен ожидаемо: публикация запускается отдельно по тегу.

### Production installation

- Для production устанавливается только официальный OFFICIAL JAR, сформированный release pipeline. JAR из обычного `mvn verify` является DEVELOPMENT-сборкой и не должен устанавливаться на production.
- Не включайте `-Draskol.rips.development=true` на production-сервере. Это свойство предназначено только для локального тестирования DEVELOPMENT-сборки.
- После замены JAR выполните полный перезапуск сервера. Не используйте `/reload` или PlugMan для проверки целостности.
- Не изменяйте содержимое JAR и встроенные RIPS-ресурсы после подписания.

### Expected RIPS startup and runtime signals

Успешная стартовая проверка:

```text
[RIPS] INFO | VERIFIED | Artifact signature, build identity, protected files and complete JAR archive were verified successfully. | checkedFiles=408
```

Монитор сообщает о запуске с интервалом 30 минут, затем о переходе состояния:

```text
[RIPS] Runtime integrity state changed: NOT_STARTED -> RUNNING
[RIPS] Runtime integrity state changed: RUNNING -> VERIFIED
```

Значение `checkedFiles` зависит от состава конкретного официального JAR; сверяйте его с логом соответствующей сборки, не считайте фиксированной константой.

### Release workflow

Для кандидата 1.16.0 отдельная ветка `release/1.16.0` уже создана, SNAPSHOT снят, release-branch CI пройден и ручной RIPS signing-verification завершён. Эти действия не создают тег и не публикуют GitHub Release.

1. Передайте владельцу сервера подписанный OFFICIAL verification JAR из Forge run `47060595081` (artifact ID `15698525535`) для live smoke test на Paper 26.2 + Java 25.
2. Проверьте стартовый RIPS `VERIFIED`, затем дождитесь runtime-перехода `RUNNING → VERIFIED`. Зафиксируйте серверный лог, точный SHA кандидата и SHA-256 установленного JAR.
3. После успешного smoke test выполните финальную сверку release checklist и получите отдельное разрешение владельца на перевод PR в Ready, merge, создание тега и публикацию. Эти разрешения не подразумевают друг друга.
4. Только после соответствующего разрешения создайте тег `v1.16.0` на согласованном commit. Tag-triggered workflow повторно соберёт и подпишет официальный JAR, выполнит release signing policy и опубликует GitHub Release.
5. После завершения workflow проверьте опубликованный JAR, подпись, SHA-256 и release assets. Не подменяйте опубликованный файл временным verification artifact из ручного workflow.

### При RIPS-ошибке

1. Не пытайтесь обходить проверку и не подменяйте manifest, подпись или trusted public key.
2. Остановите сервер штатно и сохраните полный фрагмент журнала от начала загрузки RaskolClasses до ошибки.
3. Сверьте версию и источник JAR. Для production используйте только официальный артефакт из GitHub Releases.
4. Повторно скачайте официальный JAR и сравните SHA-256 с опубликованным checksum, если он доступен.
5. Если ошибка повторяется, отправьте приватное сообщение через GitHub Security Advisories по инструкции в [SECURITY.md](../SECURITY.md). Не прикладывайте приватные ключи, токены и другие секреты.

**Интерпретация:** `VERIFIED` означает успешную проверку подписи, build identity и целостности; `DEVELOPMENT_MODE_REQUIRED` означает, что обнаружена DEVELOPMENT-сборка; отсутствие manifest/signature, недействительная подпись, несовпадение identity или хеша, а также ошибка архива означают, что артефакт нельзя считать доверенным. При неожиданном статусе сохраняйте полный лог и обращайтесь к RIPS Operations.

**Связанные документы:** [RIPS Operations](RIPS-OPERATIONS.md), [Security Policy](../SECURITY.md), [Changelog](../CHANGELOG.md).

## 1.16.0. Хранилище прогрессии персонажа и квестовые награды

Перед первым запуском сборки с RPG Core progression сохраните резервную копию:

- `plugins/RaskolClasses/characters.yml`;
- `plugins/RaskolClasses/characters.yml.bak`, если файл существует.

На первом старте `characters.yml` схемы хранилища v1 автоматически мигрирует в v2. Схема самих профилей остаётся v1: уровни, XP и временные метки не сбрасываются. Новый раздел `processed-quest-rewards` хранит квитанции о выданных квестовых наградах.

**Не удаляйте и не редактируйте вручную `processed-quest-rewards`.** Удаление квитанции позволяет повторно начислить XP за то же завершение квеста. Повреждённый или осиротевший ledger приводит к отказу загрузки хранилища, а не к тихому сбросу данных.

**Откат на старую версию:** сборки до storage schema v3 не понимают новую версию `characters.yml` и могут отказаться загружать её. Перед откатом остановите сервер и восстановите резервную копию `characters.yml`, сделанную до первого запуска новой версии. Не пытайтесь вручную понижать номер схемы.

При интеграции квестовой системы сохраняйте UUID завершения до вызова `CharacterExperienceService.awardQuestCompletion(...)`. Если сервер выключился до autosave, повторите выдачу с тем же UUID; новый UUID для того же завершения создаст повторную награду. Для нового прохождения повторяемого квеста создавайте новый UUID.


---

## 7. Конфиг-карта 1.14.10 (Sprint 7: тестируемость + декомпозиция)

### 7.1. ConfigReads — единая точка чтения (аудит 1-01)

Все классы-читатели конфига (`CombatService`, `VanillaDamageListener`, `DamageCaps`,
`AbstractKit`, `AttributeService`, `PowerService`, `AvoidanceService`, `SchoolImmunity`,
`InstallationService`, `Spec2RoleListener`) делегируют в `dev.raskol.classes.config.ConfigReads`:
- `finiteDouble(cfg, path, def)` — NaN/Infinity → def
- `finiteInt(cfg, path, def)` — отсутствует → def
- `stringOr(cfg, path, def)` — null → def
- `stringNonEmptyOr(cfg, path, def)` — null/пустая строка → def
- `boolOr(cfg, path, def)` — отсутствует → def

**Поведение:** правка логики чтения (диапазон, логирование) — одна строка в `ConfigReads`,
а не 10 правок в 10 классах.

### 7.2. Reload-поведение стоп-листа (аудит 5-05, волна 12A)

**До 1.14.12:** `spec2.disabled-nodes` читался из конфига на каждый вызов `nodeDisabled()` —
правка в файле применялась мгновенно, но с аллокацией `HashSet` на каждый вызов (hot-путь
отрисовки книги).

**С 1.14.12:** стоп-лист — иммутабельный снапшот (`Set.copyOf`), строится лениво на первом
чтении и пересобирается `refreshDisabledCache()` на старте и `/rc reload`.

**Практика:** после правки `spec2.disabled-nodes` в `config.yml` выполнить `/rc reload` —
книга сразу увидит новый стоп-лист. Без reload узел остаётся серым (ожидаемое поведение,
задокументировано в javadoc `Spec2Service.disabledSet()`).

### 7.3. Rate-limit тяжёлых команд (аудит 7-04, волна 12B)

**Команды с rate-limit 10 с per-sender:**
- `/rc reload` — перезагрузка конфига (тяжёлая операция: пересборка снапшотов, reconcile
  всех онлайн-игроков, валидация VFX)
- `/rc selftest` — запуск 167 headless-чеков (CPU-интенсивно)

**Ключ rate-limit:** UUID игрока или `console:<name>` — разные игроки не блокируют друг
друга, консоль не блокирует игроков. Первое выполнение всегда разрешено.

**Поведение при спам-клике:** повторный вызов в течение 10 с возвращает сообщение
«Команда /rc reload доступна не чаще раза в 10 секунд» (серый текст, не ошибка).

### 7.4. Security: проверка raskolclasses.menu (аудит 7-02, волна 12B)

**До 1.14.12:** ветка `/rc menu` проверяла только `instanceof Player`, нода
`raskolclasses.menu` из `plugin.yml` не проверялась — любой игрок мог открыть книгу.

**С 1.14.12:** ветка `menu` проверяет `raskolclasses.menu` (default: true для группы `citizen`).
Игрок с отозванной нодой получает «Недостаточно прав».

### 7.5. Удаление AuraSkills и единый уровень персонажа (1.16)

Начиная с 1.16 уровень персонажа хранится в `characters.yml` и больше не вычисляется
из набора навыков AuraSkills. Уровневые требования способностей, специализаций,
экипировки и атрибутов читают один профильный уровень.

Фолиант Душ меняет группу LuckPerms на Чернокнижника; выдача отдельного навыка
`sorcery` и конфигурационная fallback-команда удалены. Старые ключи
`foliant.sorcery-grant-command`, если они остались в пользовательском конфиге,
не используются.

## 8. Регресс-матрица 1.14.10

| Аудит | ID | Статус | Волна |
| --- | --- | --- | --- |
| Единая точка чтения конфига | 1-01 | ✔ закрыт | 7.3 |
| Декомпозиция God Object | 4-01 | ✔ закрыт | 7.2 |
| Устранение клона critFeedback | 4-03 | ✔ закрыт | 7.2 |
| Hp.max вместо deprecated getMaxHealth | 3-02 | ✔ закрыт | 12A |
| Стоп-лист как кэш-snapshot | 5-05 | ✔ закрыт | 12A |
| isSafeName перед dispatchCommand | 7-01 | ✔ закрыт | 12B |
| Проверка raskolclasses.menu | 7-02 | ✔ закрыт | 12B |
| Rate-limit reload/selftest | 7-04 | ✔ закрыт | 12B |
| Узкие catch вместо Throwable/ignored | 6-05 | ✔ закрыт | 12B/12C |
| PDC после проверки типа сущности | 5-06 | ✔ закрыт | 12C |
| TTL-кэш плейсхолдеров | 5-07 | ✔ закрыт | 12C |
| Registry.SOUNDS вместо Sound.valueOf | 3-05 | ✔ закрыт | 12C |
| logger.warning с ключом конфига | 6-06 | ✔ закрыт | 12C |

## 9. Troubleshooting 1.14.10

### 9.1. Стоп-лист не обновляется после правки config.yml

**Симптом:** узел в `spec2.disabled-nodes` остаётся серым в книге после правки файла.

**Причина:** стоп-лист — снапшот (аудит 5-05), правка применяется только после reload.

**Решение:** `/rc reload` → книга сразу видит новый стоп-лист.

### 9.2. /rc reload отвечает «доступна не чаще раза в 10 секунд»

**Симптом:** повторный вызов `/rc reload` в течение 10 с возвращает серый текст.

**Причина:** rate-limit per-sender (аудит 7-04) защищает от спам-клика на main-thread.

**Решение:** подождать 10 с или вызвать из консоли (консольный sender не блокирует
игроков и наоборот).

### 9.3. Книга класса не открывается у игрока

**Симптом:** `/rc menu` возвращает «Недостаточно прав» у гражданина.

**Причина:** нода `raskolclasses.menu` отозвана (аудит 7-02).

**Решение:** `/lp user <ник> permission set raskolclasses.menu true` или проверить
parent-группу `citizen` (default: true).

### 9.4. Старые настройки AuraSkills после обновления до 1.16

**Симптом:** в пользовательском `config.yml` остались `character-level.skills`,
`character-level.fallback` или `foliant.sorcery-grant-command`.

**Причина:** конфигурация сервера была создана до перехода на профильную прогрессию.

**Решение:** эти ключи больше не читаются. Источник уровня — `characters.yml`;
для XP-кривой и наград PvE используй раздел `experience` из нового config.yml.

### 9.5. Битые цвета в HUD/actionbar

**Симптом:** в логе `HpBarService: битое значение цвета в ключе '...' = '...'`.

**Причина:** некорректный HEX-код в `hp-display.colors.*` или `hp-display.gradient.*`
(аудит 6-06).

**Решение:** проверить значения в `config.yml` — должны быть валидные HEX (`#RRGGBB`).

---

## 10. Предметы 1.15.0

- `items.yml` копируется из ресурсов JAR при первом запуске. Файл использует `schema-version: 1` и содержит настройки генерации, шаблоны, ручные `items` и `sets`.
- `item.enabled` включает ядро; `item.reconcile-ticks` задаёт период сверки экипировки; `item.starter-kit.enabled` по умолчанию `false`.
- При включённом `item.starter-kit.enabled` первое назначение класса выдаёт комплект COMMON ур. 1; отметка о выдаче хранится на игроке.
- После изменений выполните `/rc reload`. Структурная ошибка оставляет прежний реестр; неверные предметы отключаются с предупреждением.
- Предметы создаются через `ItemsApi.create(itemId, itemLevel, seed)` или `createFromTemplate(...)`. RaskolMobs отвечает за мобов, уровни, зоны и дроп; обратной зависимости нет.
- Снапшоты учитывают броню, основную руку и только предметы, объявленные для `OFF_HAND`. Требования не блокируют надевание, но блокируют бонусы.
- Аффиксы зажимаются в диапазонах текущего определения. Предметы без корректного PDC v1 и неизвестные ID инертны.
- При переходе с RaskolGear удалите его с сервера. Старый PDC не читается и не мигрируется; предметы нужно перевыдать.

### 10.1. Команды для администрирования

`/rc item list [страница]`, `/rc item info <id>`, `/rc item give <игрок> <id> [количество]`, `/rc item roll <игрок> <id> [seed]`, `/rc item browse [класс] [слот] [редкость]`, `/rc item stats [игрок]`; `/rc set list`, `/rc set info <id>`, `/rc set active <игрок>`. Браузер позволяет циклически менять каждый из трёх фильтров.

Для интеграционной диагностики `/rc debug profile` показывает `CombatProfile` живой сущности в прицеле.

**Конец исторических заметок по подсистеме предметов 1.15.0.** Актуальные процедуры официальной сборки и RIPS описаны в разделе 1.15.8 выше. Лицензия: RASKOL Proprietary License v2.0.

## CI/CD и автоматизация RASKOL — актуализация 2026-11-29

Актуальная карта контуров, разделение ответственности и порядок безопасной интеграции описаны в [CI_CD_AUTOMATION.md](CI_CD_AUTOMATION.md).

Ключевые эксплуатационные правила:
- Forge владеет общим Maven Build/Test и Quality Gate; Watchtower — его job для реального Paper 26.2 runtime.
- Arena интегрирована в `main` через PR #93 и работает как отдельный GitHub Actions workflow **RASKOL Arena | Combat CI Guard**, а не job внутри Forge. Watchtower остаётся job внутри Forge.
- Sentinel, Archivist, Chronicle и Steward остаются специализированными workflow.
- Не дублировать проверки, не менять required contexts и не удалять workflow до контролируемого переноса уникальных функций.
- Исходный PR #73 остаётся diverged от `main` (15 commits ahead / 186 behind, merge-base `dbbccdee` по состоянию на 2026-11-28); прямой merge/rebase не выполнялся. Controlled port Arena-01 из 17 файлов создан отдельно и объединён через PR #93; PR #72/#73 оставлены нетронутыми.
- PR #93 добавил отдельный workflow, diff auditor, comparator, schemas, validators и regression tests. JSON Schema Draft 2020-12 validation встроена в probe/equipment validators. Перед merge PR #93 Arena, Forge, Sentinel и Archivist успешно прошли на одном точном PR HEAD; после merge Arena и Forge также успешно прошли на новом `main`.
- Baseline v1.16.0 остаётся `pending`: statistical PASS запрещён до утверждения baseline и получения production-generated report. Production headless execution пока не заявляется готовым.
- Все 20 talent nodes остаются disabled.

### Диагностика CI

1. Зафиксируйте PR number, workflow run ID, head SHA и job ID. Не сравнивайте статусы разных SHA.
2. В Forge проверьте Build & Test и Quality Gate до анализа зависимого Watchtower.
3. В Watchtower отдельно подтвердите Maven build `tools/paper-qa`, проверку SHA-256 Paper 26.2, успешный старт Paper, enablement RaskolClasses и QA markers. Успешная сборка плагина сама по себе не доказывает runtime PASS.
4. Если Maven Central отвечает HTTP 429, отделяйте внешний rate limit от ошибок исходного кода. Если setup-java не находит `pom.xml`, проверьте, что checkout выполнен до Maven cache setup.
5. Для Arena отдельно проверяйте diff auditor, реальную JSON Schema Draft 2020-12 validation, доменные report validators и baseline state. Не объявляйте статистический PASS при baseline со статусом `pending`.
6. Для Sentinel и Archivist проверяйте отдельные run IDs и SHA; успешный Forge не подменяет security/storage проверки.
7. После исправления запускайте проверки на новом HEAD и записывайте результаты именно для него.

### Stage 4 runtime evidence (2026-11-28)

Forge run `46180862428` на QA HEAD `b20cec62c879722ebf32747fb3af8a15360db390` подтвердил Path A MONITOR probe и Paper 26.2 runtime. Forge run `46181438024` на PR #90 updated merge ref `32ebf81edb5a1e92980142e700d728bb347489b0` завершился success: Build & Test, Quality Gate и Watchtower — PASS. Детали characterization находятся в PR #90/#91; это не production deployment и не разрешение на merge.
