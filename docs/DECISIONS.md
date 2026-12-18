# Журнал архитектурных решений

**Актуальность:** 2026-12-05

Здесь фиксируются решения, подтверждённые владельцем проекта или существующей документацией. Предложения и планируемая реализация не считаются реализованными функциями. Статусы: Proposed / Accepted / Implemented / Superseded.

## Существующие ADR

### ADR-001 — Целевая платформа
**Статус: принято.** Paper 26.2 + Java 25.

### ADR-002 — Собственная прогрессия персонажа
**Статус: принято, базовая реализация присутствует.** Уровень 1–60 — собственная шкала. AuraSkills не является источником уровня/опыта. PvE XP выдаётся по разрешённым правилам; убийства игроков RPG XP не дают.

### ADR-003 — Class Lock
**Статус: принято; базовая реализация присутствует, live-validation остаётся.** Класс определяется через единственную подтверждённую primary-группу LuckPerms `class_<NAME>`. При неоднозначном состоянии класс не выбирается произвольно.

### ADR-004 — Spec 2.0
**Статус: принято; реализация частичная.** Специализация `v160`, выбор с 15 уровня, три специализации на класс, бюджет 46 очков.

### ADR-005 — Storage 1.16.x
**Статус: базовая реализация присутствует; требуется release evidence.** `characters.yml` — единое активное хранилище прогрессии, specialization state и quest reward ledger (schema v3). `Spec2Storage` остаётся совместимым фасадом. Миграция должна сохранять источники и backup до подтверждённой записи.

### ADR-006 — Soul Tome
**Статус: принято; базовая замена группы реализована.** Политика — `replace` через LuckPerms API с обработкой неуспеха и откатом. Окончательная релизная валидация относится к 1.16.4.

### ADR-007 — RIPS integrity
**Статус: принято и реализовано.** Проверки при старте и периодически в runtime; интервал — 1800 секунд. Подпись официального артефакта и trusted public key не обходятся и не подменяются.

### ADR-008 — Combat event context
**Статус: интегрировано ранее.** Вложенный контекст источника способности восстанавливается стеково (LIFO), привязан к потоку-владельцу и безопасно отвергает повторное/чужое закрытие scope.

### ADR-009 — Burst reservation settlement
**Статус: требует повторной сверки.** Ранее описывался как отдельный PR #81. Перед изменением статуса сверить текущую историю PR и production-код; не считать старую запись подтверждением текущего состояния.

### ADR-010 — RASKOL Arena ownership
**Статус: Arena-01 controlled port интегрирован в main через PR #93; полноценный production-backed runner и approved baseline не готовы.** Arena отвечает за combat diff audit, report/schema validation, будущие deterministic scenarios и statistical comparison. Не дублирует Forge Build/Quality и Watchtower Paper runtime. Arena не становится required check без отдельного решения. Pending baseline не может дать statistical PASS.

### ADR-011 — PR dependency safety
**Статус: принято.** Не выполнять merge, rebase, смену base или force-update зависимых веток без явного разрешения. Перед интеграцией проверять diff, ancestry, checks и runtime evidence.

### ADR-012 — План выпусков 1.16.x
**Статус: обновлено настоящим документом.** Весь согласованный scope проекта остаётся в серии 1.16.x. Актуальная декомпозиция 1.16.0–1.16.9 находится в [ROADMAP.md](ROADMAP.md). Это план, не заявление о готовности.

## ADR-013 — Сообщество билдов и личная библиотека

**Статус: принято как продуктовая/архитектурная спецификация; реализация не подтверждена.**  
**Дата:** 2026-12-05

### A. Публичное сообщество
- Публичный каталог билдов внутри Minecraft; внешний сайт не обязателен.
- Просмотр, поиск и применение опубликованных билдов бесплатны.
- Активный RaskolClasses Plus требуется для создания/подачи и управления собственными публикациями. Уже одобренные публикации остаются доступны после истечения Plus; изменения требуют повторной модерации.
- Модерация гибридная: назначенные модераторы обрабатывают обычную очередь, администраторы имеют override; действия аудируются. Права модератора отделены от Plus и игровых привилегий.
- Lifecycle публикации: Draft → Pending review → Published / Changes requested / Rejected. Ревизии сохраняются; предыдущая публичная версия остаётся активной до одобрения новой.
- Один голос на игрока/билд, изменение голоса; likes/dislikes и net score. Комментарии плоские, с редактированием/удалением, жалобами и модерацией.
- Каталог: поиск по названию/автору; фильтры по классу, специализации, PvP/PvE, версии и совместимости; сортировка и пагинация.
- Карточка публикации включает описание, класс/spec, PvP/PvE, роль/стиль игры, экипировку, сильные/слабые стороны, советы и теги; игровые данные проверяются сервером.
- UUID — авторская идентичность, nickname — display-only.
- Профили авторов, избранное, личные коллекции, уведомления, жалобы, статистика, сезонные архивы, редакционные подборки и неигровые достижения.
- Защита от злоупотреблений: rate limits, один голос, risk signals, объединение дубликатов жалоб, tiered sanctions и audit trail. Санкции сообщества не меняют игровые права или Plus.
- Удаление публикации очищает связанные ревизии, комментарии, голоса, жалобы, saves и статистические/редакционные связи; остаётся минимальный audit fact.
- Удаление community profile требует многоэтапного подтверждения владельцем UUID/session; удаляет community content/notifications/subscription links, но не Minecraft account и не in-game Plus.
- Импорт JSON создаёт Draft; authorship, votes, comments и Plus не переносятся. Versioned schema строгая; неизвестные critical fields, превышение лимитов и нарушения целостности отклоняются.
- Несовместимые билды не мигрируются автоматически: UI показывает причины, пользователь исправляет их вручную и проходит повторную server validation.

### B. Хранилище и модерация
- Community store — локальная SQLite база: `plugins/RaskolClasses/community/community.db`; YAML используется для конфигурации, не для всего каталога.
- DB access асинхронный; транзакции, индексы, миграции, backup/restore и repository layer обязательны.
- Личные community collections и публичный каталог используют разные authorization/lifecycle boundaries.
- Все модераторские override и санкции записываются в immutable audit log.

### C. Личная библиотека билдов
- Поддерживаются snapshots текущего персонажа и создание/редактирование в отдельном редакторе; server validation едина.
- Полная preview/comparison перед применением; сервер повторно валидирует и применяет атомарно с rollback.
- История применения хранит metadata, allocation snapshot и outcome; автоматическая история без лимита.
- Именованные снимки: просмотр, rename, restore с preview/comparison, экспорт и передача.
- Account-wide библиотека с привязкой снимка к персонажу; folders одного уровня, общие для аккаунта, без вложенности.
- Account-wide quota применяется только к именованным snapshots, не к automatic history. Полученные snapshots используют ту же квоту; pending offers не занимают её.
- При истечении Plus все существующие snapshots сохраняются и остаются доступными для просмотра, rename/delete/export/restore/transfer; создание сверх free quota блокируется. Повторная активация восстанавливает quota.
- Дубликаты определяются по нормализованному содержимому/hash; повторная передача/импорт не создаёт вторую запись и не расходует quota.
- Provenance сохраняет все источники; полученный snapshot immutable, изменение выполняется через собственную копию.
- Private notes не экспортируются/передаются и не влияют на content hash.
- Favorites, folders, фильтры, сортировка и поиск по имени/папке/личным заметкам — account-wide.
- Полное сравнение снимков включает talents/ranks/points/spec/abilities/talent effects/version/compatibility; для разных классов общие параметры сравниваются рядом, class-specific показываются отдельно без искусственной общей шкалы.
- Transfer privacy: all/friends-only/disabled; rate limits, block, accept/reject. Передача не переносит авторство, рейтинги, комментарии или Plus.

### D. Сущности и границы
- Curated developer templates, personal snapshots и public community publications — разные доменные сущности.
- Они могут использовать общий versioned build schema и validator, но не общий lifecycle или права доступа.
- Применение опубликованных билдов бесплатно и проходит серверную валидацию.

## ADR-014 — Player-facing descriptions, ability effects and Class Book

**Статус: принято как UX/данная спецификация; реализация не подтверждена.**  
**Дата:** 2026-12-05

### Единый источник и детализация
- Полное описание показывается в Class Book; короткое — на hotbar. Оба формируются из единого источника, чтобы не расходиться.
- Показываются итоговые рассчитанные значения текущего персонажа, а не базовые формулы/коэффициенты.
- Для многократных рангов показываются текущий и следующий ранг; для недоступного следующего ранга — причина.
- Требования талантов показываются полностью, со статусом/прогрессом каждого условия и визуальными связями между зависимыми узлами.
- Перед изменением талантов игрок видит полный preview изменений; сервер повторно валидирует операцию и применяет её атомарно.
- Связи talent↔ability двусторонние; отображается конкретное влияние каждого таланта.
- Для способностей/пассивов показываются trigger conditions, thresholds, restrictions, proc frequency/internal cooldown, duration и termination conditions в player-relevant форме.
- Cooldown и resource cost контекстные: книга показывает актуальные значения/модификаторы, hotbar — готовность/остаток/стоимость и возможность применения.
- Дальность, радиус, цель, форма области, число целей и ограничения показываются, если применимы.
- Длительность эффекта — итоговая после модификаторов; tick internals/remaining ticks не перегружают книгу.
- Школа/тип урона показывается текстом и единым цветовым кодом; цвет не заменяет текст.
- Crowd control: имя/категория/итоговая длительность; общие правила иммунитета/сопротивления — в общей боевой документации.
- Защитные эффекты: тип защиты, итоговое поглощение/снижение, длительность и условия прекращения. Подробный порядок взаимодействия щитов остаётся в технической боевой документации.
- Лечение/ресурсы: итоговое восстановление, тип (мгновенное/периодическое), цель, условия/ограничения и итоговая длительность. Внутренние tick details не нужны в книге.
- Усиления/ослабления характеристик должны показывать затронутую характеристику, итоговое изменение, цель, длительность и условия. Подробный stacking order остаётся в технической документации.

### Class Book navigation
- Раздел специализаций — основной вход к соответствующему дереву талантов.
- Выбор специализации открывает её дерево; вторичные специализации могут быть видимы, даже когда их прокачка закрыта условием.
- Управление выбором/сбросом специализации находится в контексте специализаций.
- Удалить глобальные кнопки полного сброса всех деревьев из GUI; сброс отдельного узла должен быть доступен там, где он допустим.
- Книга включает class/passives и gear/sets; весь GUI и все кнопки проходят функциональный аудит.
- WoW Cataclysm и Dota 2 — только референсы UX/ясности/иерархии. Тексты и игровые данные должны быть оригинальными.

## Ограничения

- Не менять combat formulas, coefficients, caps или баланс, кроме отдельно утверждённого scope Black Mass.
- Не раскрывать игрокам внутренние формулы/коэффициенты.
- Не делать описания техническим дампом; подробные stacking/ordering правила хранятся в инженерной документации.
- Не считать запись в DECISIONS подтверждением реализации. Реализация подтверждается кодом, тестами и CI.

## Формат будущих решений

Новая запись должна включать ID, статус, дату, контекст, принятое решение, последствия/ограничения и ссылки на PR/тесты/документы. Superseded решения сохранять с ссылкой на замену.


## ADR-015 — RaskolClasses 1.17.x: полный реворк классов

**Статус: Proposed — направление программы одобрено к проработке; конкретные игровые механики и баланс не утверждены.**  
**Дата:** 2026-12-07

### Контекст
Владелец инициировал отдельную программу 1.17.x для полного реворка Warrior, Mage, Hunter, Rogue и Priest; полный Warlock rework рассматривается как optional. Цель — оригинальные gameplay loops, различимые специализации, справедливый survivability budget, полноценные групповые роли и оригинальная lore/FX/audio identity.

### Направление
- 1.17.x проектируется как цельная программа классов, а не набор несвязанных балансных патчей.
- Согласованный scope 1.16.x сохраняется; 1.17.x — отдельный будущий поезд.
- Старое предложение по Warrior и Mage — исходный концепт для аудита/адаптации, не техническое ТЗ и не утверждение цифр.
- Threat/Aggro проектируется как общая система, а не отдельные хаки классов.
- Beastmaster и Demonology — кандидаты на tank-role, требующие отдельного дизайн-решения.
- Точные механики, роли, коэффициенты, HP targets, resource pack policy и migration strategy остаются Proposed.

### Предварительная декомпозиция
См. [дорожную карту 1.17.x](roadmap/1.17x-class-rework.md). 1.17.6 предлагается выделить под интеграцию Threat/Group Roles/Encounter, поскольку эта сквозная система не помещается безопасно внутрь одного класса.

### Ограничения
- Не начинать игровые изменения до source audit и class dossiers.
- Не переносить старые WoW-подобные механики и названия один к одному.
- Не менять production combat formulas/caps/balance без отдельного согласования.
- Не считать Warrior/Mage концепты, стартовые проценты и пороги принятыми значениями.
- Не считать запись в ADR подтверждением реализации.

## 1.17.1 Warrior — class identity and specialization roster

**Status: Accepted**

- Class identity: classical martial foundation combined with deep tactical gameplay.
- Specializations retained: Guard (Tank), Berserker (Melee DPS), Weaponmaster (technical Melee DPS).
- This decision approves class fantasy direction and specialization roster only. Detailed mechanics, resources, abilities, talents, values and balance remain open for subsequent design and approval.

## 1.17.1 Warrior — Guard specialization direction

**Status: Accepted**

- Guard's gameplay direction is **C — Tactical Defender**: active defense combined with deliberate aggression.
- Its four pillars are active defense, protection/interception for allies, battlefield positioning/control, and threat generation through confirmed tactical/defensive actions.
- Guard uses the shared Threat Domain; it does not own a parallel threat table and is not defined by a permanent arbitrary threat multiplier.
- Tank is its primary group role, while solo viability remains a design requirement.
- Combat Core remains authoritative for damage, healing, mitigation, HpPool, DamageCaps, DoT, CC and attribution.
- Interception, redirect, bodyguard, taunt, forced target and threat transfer must receive distinct explicit semantics; none is implicitly approved by this direction decision.
- Ability kit, resource loop, talents, exact mechanics, names, values, coefficients, cooldowns and balance remain open. No production implementation or balance change is authorized by this decision.

### Guard — reactive defense

**Status: Accepted**

- Guard's primary defensive gameplay loop is reactive defense: observe a threat, choose an intervention, execute it at a meaningful moment, and create a tactical advantage.
- Possible intervention families include interception, ally protection, interrupt/control where legal, and positional response.
- Not every attack is interceptable; legality depends on attack type/stage, range, visibility, direction and encounter rules.
- Defense is player-directed rather than an automatic response to every incoming event; opponents retain counterplay.
- Confirmed outcomes integrate through Combat Core and the shared Threat Domain.
- No exact triggers, reaction windows, resources, cooldowns, ranges, coefficients or balance values are approved.

### Guard — hybrid resource generation

**Status: Accepted**

- Guard generates its primary resource through confirmed defensive and tactical actions: successful block/parry, ally protection/interception, interrupts/tactical interventions, and follow-up counterattacks.
- Simply receiving damage is not a primary resource source or an intended optimal strategy.
- Resource generation uses the shared Resource Core and Guard-owned Resource Policy.
- Only confirmed Combat Core outcomes count; canceled/rejected/failed actions do not.
- Logical results must be deduplicated and preserve causal attribution.
- Resource name, generation weights/formulas, caps, decay, costs and thresholds remain undecided.

### Guard — shield and one-handed weapon

**Status: Accepted**

- Guard may use a shield with any supported one-handed weapon type, rather than being locked to sword-and-shield.
- The shield remains the defining defensive instrument; weapon choice may shape attack/counterattack style without fragmenting Guard into separate specializations.
- Supported weapon families and weapon-specific effects require a source/registry compatibility audit; no balance values are approved.

### Warrior — shared Rage resource; Guard application

**Status: Accepted**

- All Warrior specializations share the Rage resource; Guard does not receive a separate resource bar or parallel resource.
- Resource generation/spending remains specialization-specific through each specialization's Resource Policy over the shared Resource Core.
- Guard's accepted hybrid generation model is retained: confirmed defensive and tactical outcomes contribute; passive damage intake is not an optimal primary source.
- Berserker and Weaponmaster will have distinct generation/spending loops, to be designed separately.
- No Rage formula, coefficient, cap, decay, cost or threshold is approved by this decision.

### Guard — tactical combat loop

**Status: Accepted**

Guard's combat identity combines reactive defense, battlefield control and counterattacks as equal pillars. The intended loop is: read the threat; choose a legal defensive/tactical response; shape positioning and protect group formation; exploit a confirmed opening with a counterattack; continue through the shared Warrior Rage resource using Guard's own policy.

This is a player-directed, situation-dependent decision loop, not an automatic response to every attack or a fixed rotation. Actions must respect Combat Core state and encounter constraints. Specific abilities, timings, costs, cooldowns and numeric balance remain undecided.

### Guard — hybrid threat control

**Status: Accepted**

- Guard builds and maintains threat through confirmed actions integrated with the shared Threat Domain.
- Dedicated taunt/forced-target abilities may temporarily force an eligible enemy to target Guard, subject to encounter and target rules.
- Taunt is an emergency/group-protection tool, not a substitute for sustained threat management.
- Threat generation, threat transfer/redirect, target-priority modification and forced targeting are distinct contracts and must not be conflated.
- Forced targeting requires explicit duration, eligibility, override/priority, expiry and counterplay semantics.
- Numeric values and balance remain undecided.

### Guard — team protector identity

**Status: Accepted**

Guard protects both individual allies and the group as a whole. Its design may include ally interception/bodyguard actions, group-protection zones or formations, tactical repositioning and responses to group-wide threats.

Protection is conditional and encounter-aware, not blanket immunity or unconditional damage sharing. Interception, redirect/transfer, mitigation, prevention, positioning and forced targeting must remain distinct mechanics with explicit contracts. Exact abilities, target counts, ranges, durations, resource/cooldown costs and numeric balance remain undecided.

### Guard — tactical mobility

**Status: Accepted**

Guard uses purposeful, tactical mobility to protect allies and control positioning, not high sustained pursuit mobility. Its toolkit may include short movement toward endangered allies, controlled engagement/repositioning toward enemies, rapid occupation of defensive positions and limited disengage/return tools. Mobility does not guarantee interception of attacks that are otherwise ineligible. Exact abilities and numeric balance remain undecided.

### Guard — strong tactical crowd control

**Status: Accepted**

Guard receives a strong tactical CC toolkit (eligible stuns/knockdowns, interrupts, knockback/displacement, short immobilization and movement restriction) primarily to protect allies, hold enemies and control positioning. This is defensive/positional control, not a Mage-like dedicated lockdown role.

All CC uses shared contracts and respects diminishing returns, boss/target immunities, encounter and PvP rules. No indefinite hard control or guaranteed stun chains. Exact abilities and numeric balance remain undecided.

### Guard — tactical crowd control

**Status: Accepted**

Guard has a strong tactical CC toolkit, used to protect allies, hold enemies, interrupt dangerous actions and shape battlefield positioning. Potential control categories include stun/knockdown, eligible interrupts, knockback/displacement, short immobilization and movement restriction. This is defensive/positional control, not a dedicated Mage-like lockdown role.

All control must use shared CC contracts and respect diminishing returns, target/boss immunities, encounter rules, PvP policy and Combat Core phase/cancellation semantics. No indefinite hard control or guaranteed stun chains. Exact abilities, durations, DR categories, cooldowns and numeric values remain undecided.

### Guard — damage identity

**Status: Accepted**

Guard's damage profile is **moderate damage with sustained pressure**. It has meaningful counterattacks and attack sequences, and must remain independently viable for solo content. In group play, its primary contribution remains tanking: protecting allies, controlling threats and positioning, rather than competing with Berserker or Weaponmaster for the main damage role.

Damage should emerge coherently from Guard's defensive/tactical decisions and confirmed openings. Exact abilities, damage values, coefficients, rotations, cooldowns and balance targets remain undecided.

### Guard — tactical mastery and complexity

**Status: Accepted**

Guard is designed as a tactically demanding specialization with a high mastery ceiling, but not an execution test built around unrealistically short reaction windows.

- Skill expression comes from threat assessment, choosing whom/what to protect, selecting a legal response, positioning, control and converting successful defense into counter-pressure.
- Defensive actions and Rage spending should create meaningful situational choices and coherent combinations rather than a rigid fixed rotation.
- Mistakes have understandable consequences and reduce efficiency or expose tactical openings; a single missed reaction should not automatically doom the group.
- The specialization should reward encounter knowledge, anticipation and prioritization more than raw button speed or simultaneous management of excessive unrelated timers.
- Exact ability complexity, input windows, costs, cooldowns and numeric tuning remain undecided.

### Guard — tactical battle stances

**Status: Accepted**

Decision: **B — multiple manually selected tactical stances**.

Guard's stance is a deliberate tactical choice, not an automatically changing state. Different stances should represent distinct approaches (illustratively: defense, aggressive counter-pressure, and control/positioning) and change meaningful combat decisions or tactical responses rather than functioning as simple passive-stat presets. Switching stance is part of adapting to threats, ally danger and battlefield position.

The examples do not lock final stance names or count. Exact stance effects, switching rules/costs, cooldowns and numeric values remain undecided. All stance behavior must respect shared domain contracts and Combat Core authority.

### Guard — stance switching model

**Status: Accepted**

Decision: **B — tactical stance switching**. Guard can change stances during combat, but switching must carry deliberate constraints so the player retains adaptability without freely cherry-picking stance effects for every individual action. The switch is player-directed and should respond to changing threats, ally danger and battlefield position.

The exact mechanism (for example, a transition lockout, action commitment, or resource/cooldown cost) is not yet chosen. No exact switching window, cost, cooldown or numeric value is approved.

### Guard — stance interaction with abilities

**Status: Accepted**

Decision: **B — stances modify selected properties of shared abilities**. Guard keeps a coherent core ability kit across stances. A stance can change an ability's effect, secondary action, tactical emphasis or interaction while preserving its recognizable identity. Not every ability needs a stance-dependent variant; only changes that create meaningful tactical decisions should be used.

This avoids three mostly independent ability bars and avoids turning every skill into a completely different ability in each stance. The exact affected abilities, modifications, exceptions and numerical values remain undecided.

### Guard — stance interaction with shared Rage

**Status: Accepted**

Decision: **C — shared Rage with stance-specific spending options**. Guard retains one shared Warrior Rage resource rather than separate bars per stance. Stances provide different tactical ways to spend accumulated Rage: conceptually, defensive actions, counter-pressure, or control/positioning. These are illustrative directions only, not final ability names or locked effects.

The shared Warrior Resource Core and Guard's accepted hybrid generation policy remain authoritative. Exact spenders, costs, thresholds, generation weights, caps, decay and numeric tuning remain undecided.

### Guard — approved combat arsenal foundation

**Status: Accepted as the design foundation for 1.17.1**

The user approved the overall Guard combat-arsenal model as the basis for detailed design. This approves the direction, not a final ability specification or balance changes.

Guard is a tactical defender with three manually selected tactical stances (working concepts: Bastion — defense/protection; Onslaught — counterattacks/pressure; Dominance — control/positioning). Stance switching is available in combat but carries deliberate constraints; exact switching rules remain open. The specialization keeps a shared core ability kit whose selected properties or tactical applications may change by stance, rather than three independent ability bars.

Guard uses the shared Warrior Rage resource with stance-specific spending options and the previously accepted hybrid generation model. Its equal combat pillars are reactive defense and eligible interception, team protection, battlefield control/positioning, and counterattacks. Its primary role is TANK, while solo viability and meaningful sustained pressure remain requirements. Weapon identity remains shield plus any supported one-handed weapon.

The proposed arsenal direction includes threat/taunt management, shield strike/interruption, ally interception, group protection, tactical mobility, positional control, counterattack and a major defensive cooldown. Talent development should offer meaningful choices across protection, counter-pressure and control/positioning. Existing `shield_bash`, `taunt`, `last_stand` and talent nodes are audit inputs, not requirements to preserve unchanged.

All implementation must use shared Combat Core, Resource, Threat, CC, attribution and lifecycle contracts and preserve encounter/PvP counterplay.

**Still undecided:** final ability list and names, detailed effects and stance variants, talent layout, resource numbers, cooldowns, ranges, durations, target limits, coefficients and all balance values. No implementation or balance change is authorized by this approval alone.

### Guard — interception model

**Status: Accepted**

Decision: **C — Guard has two distinct protection modes**:

1. **Full interception:** for eligible attacks, Guard becomes the new recipient and accepts the attack's consequences under explicit ability rules.
2. **Partial protection:** the ally remains a recipient while Guard reduces or assumes a defined portion of the consequences. This is a separate defensive action, not an implicit partial redirect.

Eligibility depends on attack type and context, including direction, range, visibility, execution stage, encounter rules and PvP rules. Area/global encounter mechanics, already-applied effects and other ineligible attack classes are not interceptable by default.

Both modes require explicit damage and attribution semantics through Combat Core; no bypass of settlement, DamageCaps, HpPool, cancellation/commit boundaries or exactly-once processing. Rage/Threat contribution is based only on confirmed, deduplicated outcomes.

The exact ability split, eligible attack classes, transfer/reduction amounts, costs, cooldowns, range, duration and numerical tuning remain undecided.

### Guard — selecting an ally for interception

**Status: Accepted**

Decision: **C — both preassigned protection and reactive ally selection**.

Guard can designate an ally in advance for planned protection and can also manually react to a specific dangerous attack against any eligible ally, including one not previously designated. Preassignment is not passive interception: it does not automatically redirect attacks or grant immunity. A valid defensive ability/action must still be activated and all eligibility conditions must pass.

Both selection methods use the accepted full-interception and partial-protection modes and obey the same attack-type, direction, range, visibility, execution-stage, encounter and PvP constraints. They do not alter Combat Core damage settlement or attribution requirements.

The targeting interface, designation lifecycle/expiry, target restrictions, input windows, costs, cooldowns and numeric tuning remain undecided.

### Guard — lifecycle of the designated ally

**Status: Accepted**

Decision: **C — persistent primary protection target plus temporary emergency override**.

Guard can keep one ally designated as the primary protection priority until the designation is changed or cleared, while manually selecting another eligible ally for an immediate emergency response. Ending the emergency response returns the primary designation as the default priority; it does not automatically trigger another defensive action.

The designation is targeting context only: it does not passively redirect damage, intercept attacks, grant mitigation/immunity, or generate Rage/Threat. Both paths use the accepted full-interception and partial-protection modes and remain subject to the same eligibility, Combat Core, encounter and PvP contracts.

Invalidation conditions (including death, logout, group changes, world/distance changes), UI, override duration/clearing behavior and input restrictions remain undecided.

### Guard — temporarily unavailable primary protection target

**Status: Accepted**

Decision: **C — preserve the primary designation through temporary unavailability**. Temporary conditions such as death with possible return, disconnect/logout, temporary world separation or being outside valid range do not immediately erase the designation. While the target is unavailable or ineligible, Guard cannot perform an invalid defensive action and the system must not silently substitute another primary target. Guard may still reactively protect another eligible ally. If the original ally becomes eligible again, the designation resumes as the default priority without automatically activating protection.

Every actual defensive action must revalidate target eligibility and attack conditions. Permanent invalidation (for example, explicit removal from the relevant group) must be distinguished from temporary unavailability and is not yet fully specified. Exact retention/expiry rules, group scope, permanent invalidation and UI feedback remain undecided.
### Guard — interception activation

**Status: Accepted**

Decision: **B — activate interception through the relevant defensive ability**. Guard selects the ally to protect (the persistent primary designation or a temporary emergency target), then uses the defensive ability whose defined effect is full interception or partial protection. There is no separate universal interception button and no mandatory global reaction interface.

Target selection alone does not activate protection. At execution, the ability must validate the selected ally, incoming attack/effect, timing, range, direction, visibility and encounter/PvP eligibility. Invalid or unavailable targets fail safely with clear feedback; the system does not silently substitute another ally. Exact controls, ability mapping, input timing, costs and cooldowns remain undecided.

## 1.17.1 Warrior — ally selection model

**Status: Accepted**

- Decision: **C — hybrid ally selection**.
- The player designates a primary protected ally through a convenient RaskolClasses interface/action.
- For an emergency response, the player can select another eligible ally through the shared target-selection mechanism.
- No separate complex group-targeting subsystem is created solely for Guard.
- The selected ally remains targeting context only; the relevant defensive ability must still be activated.
- This decision assumes ordinary Minecraft 26.2 clients and Paper 26.2. No client-side mod or custom keybind is required.
- The current repository contains a target-interaction API spike, not a production target-selection runtime. Implementation must therefore include the target owner, application command, state lifecycle, Paper 26.2 adapter, validation and UI; it must not claim to reuse a finished production target system.

## 1.17.x — internal Group Domain and social relationship requirements

**Status: Accepted as a product requirement; detailed implementation proposal remains under review**

The owner requires RaskolClasses to have its own group system so the plugin can reliably determine party membership and ally relationships. Players must be able to create groups, invite and accept members, leave groups, and use group membership for class abilities and future group gameplay. Group loot distribution is required as part of the 1.17.x program.

The system must also account for the installed Clans plugin and the faction source already provided through RaskolCore. The proposed ordinary social affiliation precedence is **Clan → Group → Faction**.

These are separate sources of truth:
- Group/Party membership is owned by RaskolClasses.
- Clan membership remains owned by the external Clans plugin and is read through an optional public-API adapter after exact plugin/version audit.
- Faction membership remains owned by RaskolCore passport integration.
- Loot eligibility is a separate domain decision; clan or faction membership alone does not grant party loot.

The precedence defines ordinary affiliation resolution only. It does not automatically legalize attacks or grant immunity. Duel, declared war, safe-zone, crime/outlaw and encounter-specific PvP rules must be explicit policy overlays. In particular, future crimes within one faction must be representable without corrupting faction membership or silently changing the Clan → Group → Faction precedence.

Patch placement proposal:
- 1.17.0: minimum Group Core, persistence/reconnect, relationship resolver, provider adapters and target-selection foundation.
- 1.17.1: Warrior/Guard consumes Group Core for ally protection.
- 1.17.2–1.17.5: all other classes consume the same contracts.
- 1.17.6: group loot, eligibility snapshots, escrow/recovery, threat and encounter integration.
- 1.17.7: faction crime/legal policy overlays; Warlock remains optional.
- 1.17.8: integration and stabilization.

The full Warrior and Group Domain proposal is in docs/class-design/warrior-1.17.1-design.md. Exact party size, loot modes, Clans provider, group UX, crime rules, abilities, talent layouts and all balance values remain subject to owner review. No production code, balance change, merge, tag, release or deployment is authorized by this requirement alone.
