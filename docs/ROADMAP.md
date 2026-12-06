# Дорожная карта RaskolClasses 1.16.x

**Срез:** 2026-12-05 · **Платформа:** Paper 26.2 + Java 25  
**Основная ветка:** `main` · **Проверенный HEAD на момент аудита:** `21d713793adbbd15e6e223ba000542c4c339def2`  
**Релизная ветка:** `release/1.16.0` · **HEAD:** `8e687e4a4ebf7feabcc9460591ed990b5666d78b`

Этот документ описывает весь согласованный объём серии **1.16.x**. Ни одно из требований, перечисленных здесь, не переносится на 1.17 только из-за размера работ. Разбиение по патчам — план реализации и проверки, а не утверждение, что функции уже готовы.

## Правила релизного поезда

1. Все перечисленные ниже игровые, интерфейсные, боевые, Plus- и community-функции относятся к 1.16.x.
2. Каждый патч — отдельный законченный scope с отдельными PR, тестами, документацией, changelog и CI-доказательствами.
3. Открытый PR, Draft, ветка или CI run не считаются интегрированной реализацией.
4. Не менять формулы, коэффициенты, caps, passive-эффекты и баланс без отдельного явного разрешения. Исключение — конкретно утверждённая новая механика Black Mass в 1.16.4; она заменяет старую механику, а не суммируется с ней.
5. Не сливать PR, не менять ancestry/base зависимых веток, не создавать публичный тег/release и не развёртывать на production без отдельного разрешения.
6. Не работать с репозиторием RaskolNPC.
7. Поддерживаемая платформа — Paper 26.2 + Java 25. Не вводить обязательную клиентскую модификацию без отдельного решения.
8. Источники истины: production-код для фактического поведения; `DECISIONS.md` для принятых решений; архитектурные документы для контрактов; эта карта — для релизной последовательности.

## Текущая точка

### 1.16.0 — RPG Foundation

**Статус: verification candidate подготовлен; публичный релиз не опубликован.**

В текущей реализации уже присутствуют:
- собственная прогрессия персонажа 1–60 и PvE XP;
- квестовый reward ledger с идемпотентной выдачей;
- XP placeholders;
- отказ от AuraSkills как источника уровня/опыта;
- unified character profile storage, `characters.yml`, schema v3;
- базовый Class Lock через подтверждённую primary-группу LuckPerms;
- базовая Spec 2.0;
- боевые исправления и базовые Paper TextDisplay Damage Indicators.

PR #112 объединён **в `release/1.16.0`**, а не в `main`. Merge commit: `8e687e4a4ebf7feabcc9460591ed990b5666d78b`. На этой ревизии Forge run #4744, attempt 2, прошёл Build & Test, Quality Gate, Watchtower и RIPS Official Signing Check. Подписанный verification artifact проверен: `build.type=OFFICIAL`, Ed25519 signature valid, 639 manifest entries verified. Публичный GitHub Release, тег и deployment не выполнялись. Перед публичным выпуском повторно сверить состояние ветки, required checks, artifact и release approval.

### План патчей 1.16.x

| Патч | Назначение | Основной объём |
|---|---|---|
| **1.16.0** | RPG Foundation | Уже реализованная основа прогрессии, XP, storage и первичной Spec 2.0; финальная release-проверка и выпуск отдельным разрешением |
| **1.16.1** | Class System & Class Book | Live validation Class Lock; специализации как основной раздел книги; открытие дерева выбранной специализации; перенос управления специализацией и сбросами; аудит всех GUI-действий; класс и пассивы |
| **1.16.2** | Specialization & Talent Completion | Полный lifecycle специализаций; все 20 отключённых узлов — только после полной реализации эффектов и тестов; требования, зависимости, покупка, сброс и secondary-tree gates |
| **1.16.3** | Ability & Talent Presentation | Единый источник описаний; полные тексты в книге и короткие на хотбаре; итоговые значения персонажа; связи способностей/талантов; требования, ранги, cooldown, стоимость, дальность, область, длительность, школа, контроль, защита, лечение и модификаторы |
| **1.16.4** | Class Mechanics & Soul Tome | Новая Black Mass для Warlock; замена старого эффекта; Path A/Path B/DoT/reflect/absorb regression; Soul Tome replace и его release validation |
| **1.16.5** | Damage Indicators & Combat Statistics | MSBT-подобная кастомизация; отображение расчётного и применённого урона; 60-минутная статистика; Plus gating; optional DecentHolograms adapter для статистических holograms |
| **1.16.6** | Equipment & Specialization Sets | Полный аудит экипировки, требований, атрибутов и порогов комплектов; 18 специализационных комплектов; отображение комплектов и их активных бонусов в книге |
| **1.16.7** | RaskolClasses Plus & Personal Build Library | Публичное имя RaskolClasses Plus; единый entitlement service; личная история, снимки, папки, избранное, сравнение, экспорт/импорт и передача снимков |
| **1.16.8** | Public Build Community | SQLite-каталог внутри Minecraft; публикации, версии, модерация, комментарии, голоса, жалобы, профили, коллекции, уведомления, сезоны и статистика |
| **1.16.9** | Arena, Integration & Stabilization | Production-backed Arena runner и baseline; сквозные PvE/PvP регрессии; миграции, производительность, lifecycle, runtime QA, документация и финальная стабилизация 1.16.x |

### Критерии закрытия патчей

**1.16.1 — Class System & Class Book**
- Class Lock проверен на реальной конфигурации LuckPerms, включая неоднозначные группы, смену класса и отказоустойчивость.
- Все специализации видны; ограничения прокачки вторичной специализации объяснены, но не скрывают её.
- Выбор специализации открывает соответствующее дерево талантов.
- Сброс специализации и узлов расположен в соответствующих контекстах; глобальные кнопки полного сброса удалены из GUI.
- Проверены все кнопки, навигация, состояния пустых/заблокированных экранов и обработчики.

**1.16.2 — Specialization & Talent Completion**
- Каждый из 20 отключённых узлов получил конкретный эффект, server-side handler, требования и тесты; неиспользуемые/неполные узлы остаются disabled.
- Валидация покупки выполняется сервером; UI не является источником истины.
- Проверены очки, ранги, зависимости, ultimate requirements, primary/secondary spec, reset и atomic apply/rollback.
- Проверены реальные service integration paths, не только isolated policy/storage tests.

**1.16.3 — Ability & Talent Presentation**
- Единая модель данных/эффектов обслуживает книгу классов и хотбар, исключая расхождение описаний.
- Игрок видит итоговые значения текущего персонажа, а не базовые коэффициенты/формулы.
- Для многократных рангов показаны текущий и следующий ранг.
- Требования талантов и связи между узлами визуально понятны.
- Ability↔talent связи двусторонние; отображаются только реально влияющие эффекты.
- Отображаются релевантные игроку cooldown, стоимость, цель/дальность/область, финальная длительность, школа урона, контроль, защитные эффекты, лечение/ресурсы и усиления/ослабления.
- Технический порядок взаимодействий и формулы остаются в документации боевой системы, а не перегружают книгу классов.

**1.16.4 — Class Mechanics & Soul Tome**
- Black Mass: при HP Warlock ≤50% увеличивает урон всех способностей на 20% и уменьшает весь входящий урон на 20%.
- Старые 6,66% ability lifesteal и 6,66% damage reflection Black Mass удалены/заменены; не допускается двойное применение.
- Проверены граница 50%, изменение HP в момент события, Path A, Path B, DoT, reflect, absorption, cancellation, nested events и attribution.
- Soul Tome replace проходит тесты отказа LuckPerms, rollback и повторного применения.

**1.16.5 — Damage Indicators & Combat Statistics**
- Событие урона имеет различимые calculated amount и actual applied amount; UI не выдаёт capped lethal damage за полный расчёт способности.
- Presentation-only слой не меняет combat result.
- Кастомизация стиля не создаёт независимый рендерер или второй damage pipeline.
- 60-minute statistics имеют ограниченное хранение, корректную агрегацию, очистку и защиту от double attribution.
- Plus проверяется централизованным entitlement service.
- DecentHolograms — optional integration; отсутствие плагина не ломает combat text или RaskolClasses.

**1.16.6 — Equipment & Sets**
- Проверены предметные требования, экипированные слоты, атрибуты, set thresholds, снятие/замена предмета и пересчёт.
- Комплекты не дублируют источники характеристик.
- Книга классов объясняет активные и недостающие пороги комплектов.

**1.16.7 — Plus & Personal Build Library**
- Публичное название — RaskolClasses Plus; внутренние идентификаторы/хранилище меняются только при необходимости и с миграцией.
- Plus entitlement проверяется единообразно во всех функциях.
- Личные снимки account-wide; automatic history отделена от quota.
- Сохранены правила квот после истечения Plus, provenance, immutable received snapshots, private notes, folders, favorites, filters, sorting, search, full comparison, transfer privacy и duplicate detection.
- Import/transfer проходят единый versioned JSON schema validator и серверную валидацию.

**1.16.8 — Public Build Community**
- Весь пользовательский workflow находится в Minecraft; внешний сайт не обязателен.
- SQLite: `plugins/RaskolClasses/community/community.db`; асинхронный доступ, транзакции, миграции, индексы, backup/restore.
- UUID — авторская идентичность; ник — только отображение.
- Public catalog, moderated publication lifecycle, revision history, voting, flat comments, reports, profiles, collections, notifications и seasonal stats.
- Применение опубликованного билда бесплатно; Plus требуется для публикации/управления публикациями по принятому решению.
- Санкции сообщества не влияют на игровые права или подписку.
- Удаление профиля/публикаций соблюдает принятые правила подтверждения и минимального audit trail.

**1.16.9 — Final Integration**
- Arena использует production Combat Core; не создаёт копию формул или второй Paper runtime.
- Statistical PASS невозможен без production-generated reports и approved baseline.
- Проверены 18 специализаций, PvE/PvP, миграции, storage recovery, shutdown, async callbacks, memory bounds и Paper 26.2 runtime.
- Для release candidate есть один SHA, на котором зафиксированы все применимые CI checks и artifact provenance.

## Архитектурные границы и защита от дублей

- **Descriptions:** один source of truth; full Class Book / short hotbar.
- **Damage:** единый canonical combat result/event используется индикаторами и статистикой; calculated и applied damage — разные поля/понятия.
- **Builds:** curated templates, personal snapshots и public community publications — разные доменные сущности; формат/validator могут быть общими.
- **Plus:** один entitlement service; GUI gating не заменяет server-side authorization.
- **Damage rendering:** Paper TextDisplay остаётся floating combat text; DecentHolograms — отдельный необязательный адаптер для статистических holograms.
- **Class Book:** не создавать параллельный GUI; перестроить существующие вкладки и маршрутизацию.
- **Combat:** не менять формулы/коэффициенты вне явно утверждённого scope.
- **Storage:** миграции versioned; YAML character profile и SQLite community store имеют разные bounded contexts.

## Зависимости и порядок работ

1. Class Book/spec navigation — основа пользовательского доступа к талантам и описаниям.
2. Talent handlers и server-side validation — основа достоверных эффектов.
3. Unified effect/description model — зависит от фактических talent/ability handlers.
4. Black Mass — отдельный combat change с регрессией всех путей.
5. Damage statistics — зависят от canonical damage attribution и разделения calculated/applied damage.
6. Equipment — интегрируется с уже стабильным attribute/effect aggregation.
7. Plus entitlement — общий gate для Damage customization и build publishing/library entitlements.
8. Personal snapshots и public community — используют общие versioned build schemas, но разные lifecycle/storage.
9. Arena finalization — проверяет готовую production-систему; не заменяет unit/integration tests.

## Что не входит в эту дорожную карту

- RaskolNPC.
- Прямые изменения RaskolCore/RaskolVault без отдельного разрешения.
- Публичный релиз, tag, deployment и live-server actions без отдельного разрешения.
- Изменения баланса, не перечисленные в явно утверждённом scope.
- Перенос согласованных функций на 1.17 без отдельного решения владельца.

## Обновление статуса

После каждого значимого PR фиксировать: target patch, фактически вошедшие изменения, commit SHA, PR state, workflow run/conclusion, runtime environment, tests, миграции, известные ограничения и следующий release gate. Не менять статус на Implemented до проверки source + tests + CI evidence.
