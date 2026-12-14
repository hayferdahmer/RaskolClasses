# Warrior 1.17.1 — полный проект класса и групповой основы

**Статус:** концепция класса Воин утверждена владельцем проекта как основа дизайна 1.17.1; конкретные числовые параметры и реализация требуют отдельной проверки и не считаются утверждёнными.  
**Платформа:** обычный Minecraft 26.2, Paper 26.2, Java 25; клиентские моды не требуются.  
**Связанные документы:** общая дорожная карта 1.17.x; архитектурные решения 1.17.0.

Документ представляет цельный вариант дизайна. Все новые названия, способности, таланты и поведенческие правила ниже являются предложением до ревью. Уже принятые пользователем решения явно помечены как принятые и не переоткрываются.

---

## 1. Ключевые проектные выводы

1. Warrior остаётся классом физического боя с тремя самостоятельными специализациями: Guard, Berserker, Weaponmaster.
2. Все три специализации используют общий ресурс Warrior Rage через общий Resource Core и отдельные Resource Policy.
3. Guard — тактический защитник, а не просто персонаж с большим HP и постоянным taunt.
4. Berserker — специализация устойчивого нарастания давления и рискованных атакующих решений.
5. Weaponmaster — технический боец, который читает действия противника, адаптирует приёмы и наказывает за открывшиеся ошибки.
6. Для понимания союзников нужен собственный Group Domain RaskolClasses. Party/Group, Clan и Faction — разные отношения, а не одна сущность.
7. Для стандартного определения социальной принадлежности предлагается приоритет **Clan → Group → Faction**. Боевые и юридические исключения (дуэль, война, преступление, safe zone) должны обрабатываться отдельными policy overlays, а не скрытой перестановкой этого приоритета.
8. Group Core должен появиться до Warrior, чтобы Guard не строился на временных заглушках. Распределение лута и полная encounter/threat интеграция идут отдельным этапом после основных классов.
9. Никаких точных чисел урона, лечения, HP, Rage, cooldown, длительности, дистанции или коэффициентов этот проект не утверждает.

## 2. Что подтверждено аудитом текущего репозитория

Исследование выполнено по main на известной базе 24d4f1470e402c7007f82852c85b2f3db818890b; перед реализацией требуется повторный аудит актуального HEAD.

### 2.1 Текущий Warrior

- WarriorTrees содержит три текущих дерева arms, fury, guard.
- SpecRoles назначает guard роль TANK; arms и fury пока относятся к FIGHTER.
- В WarriorAbilities присутствуют, среди прочего, shield_bash, taunt, last_stand, whirlwind_slash, mortal_strike, bloodthirst, rampage, concussive_blow, bladestorm.
- Текущий taunt непосредственно вызывает Mob#setTarget и управляет glow через отложенную задачу. Это не готовый Threat Domain и не полноценная encounter-aware taunt-семантика.
- last_stand использует Absorption; shield_bash применяет stun через CC service. Это отправные точки аудита, а не обязательства сохранить прежнее поведение.
- Текущие деревья содержат старые пассивы, proc-узлы и unlock-узлы. Каждый узел нужно сопоставить с реальным consumer, конфигом, тестом и отображением в Class Book. Нельзя переносить их механически в новую систему.

### 2.2 Текущие отношения игроков

- FactionHook уже получает faction из паспорта RaskolCoreAPI; текущие известные значения — rassvet, valradis или пустое значение.
- FactionCache использует TTL-кэш и имеет отдельную инвалидацию.
- Найденного Clan adapter или собственного Party/Group runtime в исследованных исходниках не обнаружено.
- В репозитории есть документ RASKOL_HUD_TARGET_INTERACTION_SPIKE.md, но он прямо отмечает, что target-selection runtime ещё не реализован и не подключён. В нём выбран Paper event path PlayerInteractAtEntityEvent для будущего адаптера. Поэтому нельзя считать, что постоянная MMORPG-цель уже существует в production.
- Spike описывает событие выбора цели, но не готовую систему назначения союзника. Target owner, application command, target store, UX, lifecycle и Paper runtime integration ещё предстоит реализовать и протестировать.

### 2.3 Следствия

- Не заменять существующий FactionHook самодельной копией фракций.
- Не читать напрямую базу данных Clans и не менять сторонний Clans plugin.
- До выбора конкретного Clans provider нужно установить точное название, автора, версию и публичный API установленного плагина. Интеграция должна быть через adapter/port и оставаться optional.
- Не объявлять Group Core, target selection или loot distribution существующими возможностями до их фактической реализации.

---

## 3. Group Domain — собственная система групп RaskolClasses

### 3.1 Назначение и границы

Group Domain отвечает за временную игровую группу: создание, приглашения, вступление, выход, лидерство, состав, group chat/context и стабильный Group ID.

Он не владеет:
- кланами и клановой иерархией — источник истины внешний Clans plugin;
- фракциями и паспортом — источник истины RaskolCore;
- боевыми формулами, damage/heal и Combat Core;
- генерацией мобов и drop tables другого плагина;
- юридическими решениями о преступлениях — отдельная будущая Faction/Crime Policy.

Group Domain публикует типизированные запросы и события через принятые архитектурные контракты. Другие домены не читают его внутренние хранилища.

### 3.2 Предлагаемая модель Party

Рабочая модель первой версии:

- игрок может состоять не более чем в одной активной группе одновременно;
- группа имеет стабильный UUID, лидера и список участников;
- лидер может приглашать игроков, передавать лидерство, исключать участника и распускать группу;
- приглашённый игрок явно принимает или отклоняет приглашение;
- игрок может самостоятельно покинуть группу;
- выход, исключение, передача лидерства и disband — отдельные операции с понятными результатами;
- при disconnect участник не удаляется автоматически: reconnect восстанавливает членство, если группа ещё существует;
- временная недоступность участника не должна ломать сохранённый состав;
- приглашения имеют TTL и защищены от повторного принятия/дублирования;
- изменения состава публикуются после подтверждённого commit, а не до него;
- все операции проверяют actor, permissions, membership и текущую версию группы, чтобы исключить гонки и двойное выполнение.

**Размер группы:** предлагаю начать с классической небольшой party (ориентир — пять игроков), но точный лимит утвердить после encounter и server-content audit. Raid/альянсы — отдельная будущая сущность, не расширение Party без правил.

### 3.3 Отношения: Clan → Group → Faction

Предлагается разделить три уровня:

- **Clan:** постоянная организационная принадлежность из установленного Clans plugin.
- **Group:** текущая совместная игровая группа RaskolClasses.
- **Faction:** политическая принадлежность из RaskolCore passport.

Для обычной классификации социальных отношений используется приоритет:

1. **Clan** — наиболее сильная постоянная связь.
2. **Group** — временный, но явный союз для совместного контента.
3. **Faction** — базовая политическая принадлежность, если более сильная связь не определила отношение.

Примеры:
- два игрока одного Clan, но в разных Party, имеют общий клановый контекст;
- участники одной Party могут временно сотрудничать, даже если состоят в разных Clan или Faction;
- игроки одной Faction, не состоящие в одной Party/Clan, получают только базовое фракционное отношение;
- отсутствие общей принадлежности не означает автоматически «враг» — возможны neutral/unknown.

**Критически важно:** этот приоритет — порядок определения affiliation/relationship, а не безусловный запрет или разрешение атак. Он не должен автоматически легализовать преступление внутри фракции или давать иммунитет от PvP.

Для боевых действий поверх affiliation применяются отдельные policy overlays с явным приоритетом:
- safe-zone / protected territory;
- explicit duel;
- declared war / siege rules, если они существуют;
- crime/outlaw state и санкции;
- encounter-specific PvP/PvE rules.

Эти overlays могут ограничить или изменить итоговую возможность атаки, но не переписывают источник членства. Например, два игрока одной Faction остаются faction-mates, даже если один совершил преступление против другого. Факт преступления хранится и проверяется отдельной policy.

### 3.4 Clan adapter

Предлагаемый контракт ClanProvider (название условное):
- AVAILABLE / UNAVAILABLE — отсутствие или сбой плагина нельзя трактовать как «игрок точно не состоит в клане»;
- получение стабильного Clan ID по UUID игрока;
- получение версии/снимка членства;
- подписка на события изменения членства, если API их предоставляет;
- fallback на bounded TTL cache с явной инвалидацией;
- запрет прямого доступа к чужой БД или внутренним классам без публичного API.

Интеграция с Clans — optional adapter, не hard dependency. Сначала аудит конкретного установленного плагина и его версии; только затем выбор официального API/событий. Если провайдер недоступен, Group Domain продолжает работать, но relationship resolver возвращает UNAVAILABLE для clan dimension, а не ложный NONE.

### 3.5 Faction adapter

- Использовать существующий FactionHook/RaskolCore passport как текущую точку интеграции.
- Для Group Domain предоставить типизированный FactionView, не раздавая доменам сырые reflection details.
- Изменение паспорта должно немедленно инвалидировать faction snapshot.
- TTL cache не должен создавать окно, в котором уже сменивший фракцию игрок считается прежним союзником.
- Если RaskolCore недоступен, faction dimension — UNAVAILABLE, не пустая фракция, если запрос требует достоверности.

### 3.6 Target selection и Guard

Пользователь выбрал гибридный подход:
- основного защищаемого союзника назначаем удобным действием в интерфейсе RaskolClasses;
- в экстренной ситуации выбираем другого союзника через общий target-selection механизм;
- отдельную сложную систему выбора цели не создаём.

Но target-selection runtime сейчас не готов. Предлагаемый порядок реализации:
1. создать Targeting application owner и immutable TargetView;
2. реализовать Paper 26.2 adapter на основе уже исследованного PlayerInteractAtEntityEvent path;
3. добавить серверную проверку eligibility, world/range, PvP/PvE, NPC и safe-zone policy;
4. добавить UX назначения основного союзника через Class Book/GUI/команду — без клиентских модов;
5. хранить в Guard state только stable UUID/Group ID, а не Bukkit Entity/Player references;
6. каждый защитный cast повторно проверяет eligibility и membership;
7. при временной недоступности основной союзник остаётся назначенным; при постоянном выходе из группы действует явное invalidation rule;
8. экстренный target не заменяет primary designation.

Для первой версии Guard предлагаю ограничить штатную защиту участниками собственной Party. Clan/Faction affiliation может влиять на общий relationship resolver, но само по себе не даёт доступ к групповым защитным действиям или loot eligibility. Расширение защиты на клан/фракцию — отдельное продуктовое решение, чтобы не превратить Guard в массовый источник неограниченного ally targeting.

### 3.7 Persistence и lifecycle

- Group ID и состав сохраняются между рестартами.
- Membership changes выполняются как атомарные domain operations.
- При выходе/удалении участника обновляются group version, roster snapshot и связанные target references.
- При disband очищаются приглашения, временные назначения и runtime subscriptions.
- Временный disconnect не удаляет membership.
- Смерть сама по себе не удаляет участника из группы.
- Group Domain не хранит бессрочные Bukkit objects.
- Все scheduled work принадлежит утверждённому lifecycle/scheduling owner.
- Storage failure не должен показывать неподтверждённое вступление/выход как успешное действие.

---

## 4. Group Loot — отдельный этап, не часть базового Group Core

### 4.1 Принцип

Group membership и loot eligibility — разные решения. Наличие в клане или фракции не делает игрока автоматически получателем party loot. Лут группы принадлежит участникам соответствующей группы, прошедшим encounter eligibility policy.

### 4.2 Предлагаемые режимы распределения

1. **Personal Loot (рекомендованный default):** каждому eligible участнику выдаётся его собственная награда; нет споров за один общий предмет.
2. **Round Robin:** уникальные предметы/пулы распределяются по очереди между eligible участниками.
3. **Need / Greed:** участники выбирают Need, Greed или Pass; итог выбирается по прозрачному правилу.
4. **Leader Allocation:** лидер распределяет предметы между eligible участниками. Все операции журналируются.

Точные режимы и правила выбора можно сократить после анализа drop economy и server progression. Master Loot не должен позволять лидеру присваивать награды игрокам, не прошедшим eligibility.

### 4.3 Eligibility snapshot

На момент подтверждённого завершения encounter фиксируется snapshot:
- Group ID и версия состава;
- участники, которые имели право участвовать в encounter;
- encounter/loot source ID;
- время и причина eligibility;
- выбранный режим распределения.

Eligibility не должна сводиться только к нанесённому урону: учитываются tank/protection/healing/support contributions, участие в encounter и серверные правила дистанции/зоны. AFK и позднее присоединение должны обрабатываться отдельными правилами.

Смена группы после убийства не меняет уже зафиксированный loot snapshot. Offline/reconnect и disband не должны терять уже заработанную награду.

### 4.4 Целостность

- Каждая награда имеет уникальный operation/loot ID.
- Выдача, claim и распределение идемпотентны.
- Нельзя одновременно выдать предмет в inventory и оставить его доступным в loot session.
- Нужны escrow/claim state, recovery после рестарта и журнал confirmed outcomes.
- Переполненный инвентарь не должен приводить к потере или дублированию предмета.
- Loot Domain интегрируется только с явно поддержанными источниками наград. Не перехватывать все vanilla drops без отдельного решения.
- Интеграция с RaskolMobs/другими генераторами лута оформляется отдельным adapter contract; этот документ не разрешает менять другие репозитории.

---

## 5. Warrior — общая классовая идентичность

### 5.1 Fantasy

Warrior — мастер физического боя, который управляет пространством, темпом и риском через оружие, броню, стойкость, дисциплину и решения в ближнем бою. Это не просто «класс с большим уроном» и не обязательная копия классического MMO Warrior.

Рабочая художественная рамка — «Сага о трёх путях». Мотивы Tyr / Fenrir / Baldr могут служить направлением для трёх специализаций, но финальный lore canon, названия и символы ещё не утверждены.

### 5.2 Общий Rage

Принято пользователем:
- все три специализации используют один общий Warrior Rage;
- отдельных полос ресурса на каждую специализацию и на каждую Guard stance нет;
- различия задаются specialization-specific Resource Policy;
- Guard использует подтверждённую гибридную генерацию от защиты/тактических действий;
- пассивное получение урона не является оптимальным основным источником Rage.

Предлагаемая специализационная политика:
- **Guard:** успешные block/parry, ally protection/interception, eligible interrupt/control и подтверждённые counterattacks.
- **Berserker:** подтверждённые атакующие попадания, завершённые последовательности и открытие/продолжение давления.
- **Weaponmaster:** успешные разнообразные техники, точные ответы на действия врага и подтверждённые tactical counters; повторение одного простого действия не должно бесконечно фармить ресурс.

Для всех: только подтверждённые Combat Core outcomes; cancelled/rejected/zero-applied действия не начисляют ресурс без отдельного контрактного основания; deduplication, attribution, caps, decay, persistence и anti-exploit правила принадлежат Resource Core/Policy. Числа не утверждены.

### 5.3 Общие ограничения

- Один Warrior не должен получать все преимущества Guard, Berserker и Weaponmaster одновременно.
- Общие базовые способности допустимы только там, где они поддерживают идентичность класса и не стирают специализационные роли.
- Три спеки должны иметь разный decision loop, а не просто разные коэффициенты.
- Соло-прохождение возможно для всех трёх.
- Group role указывается в SpecRoles и подтверждается реальным gameplay, а не только меткой.
- Любая способность проходит Combat Core, DamageCaps, HpPool, CC, attribution, lifecycle и Paper 26.2 runtime tests.
- Все способности должны работать без клиентского мода; resource pack — необязательный визуально-звуковой слой с vanilla fallback.

---

## 6. Guard — Tank / Tactical Defender

### 6.1 Принятые решения

- **C — Tactical Defender:** активная защита плюс осознанная агрессия.
- Четыре равных столпа: reactive defense/interception, team protection, battlefield control/positioning, counterattacks.
- Основная роль — TANK; соло-жизнеспособность обязательна.
- Оружие — щит + любой поддерживаемый одноручный тип.
- Общий Warrior Rage; гибридная генерация только от подтверждённых действий.
- Сильный tactical CC с shared DR/CC contracts.
- Умеренный урон и устойчивое давление.
- Высокий потолок мастерства за счёт оценки угрозы, приоритизации и позиционирования, не за счёт экстремальных input windows.
- Три вручную переключаемые stance: Bastion, Onslaught, Dominance — пока рабочие названия.
- Переключение stance возможно в бою, но должно иметь осмысленное ограничение.
- Общий ability kit; stance меняет только отдельные свойства/применения способностей.
- Rage общий; stance задаёт разные варианты расходования.
- Два разных режима защиты: full interception и partial protection.
- Основной ally назначается заранее; emergency target выбирается отдельно; временная недоступность не стирает primary.
- Interception активируется через соответствующую защитную способность, не через отдельную универсальную кнопку.

### 6.2 Core loop

**Оценить угрозу → выбрать законный ответ → защитить союзника или изменить позицию → подтвердить результат → превратить открытие в контратаку → потратить Rage под текущую stance.**

Это decision loop, а не обязательная ротация.

### 6.3 Предлагаемый kit

Названия ниже рабочие, не утверждённые. Финальные IDs появятся после аудита существующих IDs/consumers и согласования UX.

| Рабочая способность | Назначение | Основные ограничения |
|---|---|---|
| **Challenge / Вызов** | Управление угрозой выбранной encounter-цели; dedicated taunt/forced-target там, где это разрешено | Не подменяет sustained threat; явные duration, eligibility, priority и counterplay |
| **Shield Impact / Удар щитом** | Физический удар с eligible interrupt или коротким контролем | CC DR, boss immunity, phase/cancellation rules |
| **Interpose / Перехват** | Full interception: Guard становится новым recipient подходящей атаки | Только заранее определённые attack classes и допустимые execution stages |
| **Cover / Прикрытие** | Partial protection: союзник остаётся recipient, Guard принимает или снижает определённую часть последствий | Отдельная способность/операция с точным damage attribution contract |
| **Rally Step / Шаг к союзнику** | Тактическое перемещение к primary/emergency ally или занятие позиции | Не телепорт, не invulnerability и не гарантия перехвата |
| **Hold the Line / Удержать строй** | Локальная групповая защитная зона/формация | Ограниченный scope; без blanket immunity и бесконечного stacking |
| **Riposte / Ответный удар** | Контратака после подтверждённого defensive opening | Не срабатывает от отменённых/неприменённых атак; exactly-once |
| **Last Bastion / Последний бастион** | Ключевой личный defensive cooldown | Не копировать старый Absorption-пул без survivability audit; явные ограничения и cleanup |

Не обязательно все восемь станут отдельными слотами. Часть может быть одной способностью с различными stance applications. Цель — компактный kit без трёх отдельных панелей.

### 6.4 Stance applications

- **Bastion:** приоритет личной/групповой защиты, full/partial protection и удержания позиции.
- **Onslaught:** контратаки и превращение подтверждённого защитного успеха в sustained pressure.
- **Dominance:** контроль пространства, eligible interrupts, displacement и управление угрозой.

Stance не должны превращать каждую способность в совершенно новый навык. Для каждой stance variant нужен понятный выбор, а не пассивный набор процентов.

### 6.5 Таланты

Три смысловые линии:
- **Bastion / Защита:** улучшение выбора между собой и союзником, качества перехвата, устойчивости формации и защитного cooldown.
- **Counterforce / Ответ:** новые решения для riposte, конверсии успешной защиты в давление и поддержания угрозы.
- **Command / Контроль:** позиционирование, displacement, interrupt, удержание проходов и управление несколькими угрозами.

Таланты не должны давать пассивные проценты без нового решения по умолчанию. Каждый node получает реального consumer, тест, конфиг/миграцию и Class Book description.

### 6.6 Guard failure states и counterplay

- Guard неверно оценил угрозу — союзник может получить удар; один промах не должен автоматически уничтожать группу.
- Неподходящий тип атаки нельзя перехватить.
- Потеря позиции/дистанции может закрыть окно защиты.
- Forced target может иметь иммунитет/override по encounter rules.
- Stance switching ограничен и не позволяет бесплатно выбрать лучший вариант на каждый отдельный hit.
- Guard не должен быть одновременно лучшим танком, лучшим контроллером и конкурентным главным DPS.

---

## 7. Berserker — Melee DPS / Pressure Fighter

### 7.1 Fantasy и роль

Berserker — воин, который создаёт непрерывное наступательное давление, наращивает темп и сознательно принимает риск ради завершения атаки. Его сила — в сохранении инициативы и выборе момента для усиления, а не в автоматическом бесконечном rage-spam.

**Основная роль:** DAMAGE.  
**Групповая ценность:** sustained pressure, короткие окна усиления, наказание за открывшиеся слабости.  
**Соло:** высокая самостоятельность, но не танковая защита Guard.

### 7.2 Core loop

**Войти в бой → создать серию подтверждённых попаданий → нарастить давление → выбрать продолжение или усиление за Rage → завершить окно сильным ударом → восстановить темп.**

Rage Berserker растёт от реальных атакующих результатов и разнообразных завершённых последовательностей, не от нанесения урона союзникам/миру и не от бесконечного повторения бесплатного действия.

### 7.3 Предлагаемый kit

| Рабочая способность | Назначение |
|---|---|
| **Driving Assault / Натиск** | Надёжный удар, запускающий offensive sequence |
| **Rending Arc / Рваная дуга** | Устойчивое давление по одной цели или ограниченной группе |
| **Fenrir's Pursuit / Погоня Фенрира** | Короткое сближение и продолжение атаки, без роли полноценного chase-класса |
| **Crimson Veil / Багряная пелена** | Временный режим усиленного давления с явной защитной/позиционной ценой |
| **Unbroken Chain / Неразрывная серия** | Последовательность атак, где правильное продолжение усиливает следующий шаг |
| **Breakthrough / Пролом** | Сильный удар по защищённой цели/защитной позиции с контригрой |
| **War Cry / Боевой клич** | Ограниченная групповая offensive utility, не постоянная аура процентов |
| **Fenrir Unbound / Освобождение Фенрира** | Ultimate: короткое окно высокого давления с понятным завершением и downtime |

### 7.4 Таланты

- **Hunt:** сближение, выбор цели, поддержание контакта.
- **Blood:** последовательности, sustained pressure, работа с ранами/DoT.
- **Frenzy:** расход Rage, короткие окна усиления и управление риском.

Риск не должен означать случайное самоубийство или обязательный self-damage. Цена может быть в commitment, уязвимости к позиционному ответу, расходе ресурса или downtime.

### 7.5 Counterplay

Berserker опасен, когда удерживает темп, но уязвим к контролю, разрыву дистанции и неверно выбранному окну усиления. Его burst не должен обходить общие burst caps и DamageCaps.

---

## 8. Weaponmaster — Melee DPS / Technical Duelist

### 8.1 Fantasy и роль

Weaponmaster — технический мастер оружия. Он побеждает не яростью и не тяжёлой бронёй, а выбором правильного приёма против конкретного поведения противника.

**Основная роль:** DAMAGE.  
**Групповая ценность:** точечное давление, counter windows, ограниченный контроль и эффективное наказание за ошибки противника.

### 8.2 Core loop

**Прочитать действие врага → выбрать подходящий приём → создать opening → исполнить технику → сменить тактический ответ.**

Это не отдельная шкала combo points. Состояние чтения боя — ограниченный domain state с TTL и ясной очисткой, а общий Rage остаётся единственным ресурсом Warrior.

### 8.3 Предлагаемый kit

| Рабочая способность | Назначение |
|---|---|
| **Measured Strike / Выверенный удар** | Точный базовый удар с понятным условием усиления |
| **Guard Break / Слом защиты** | Наказание за удерживаемую защиту или неудачный defensive action |
| **Reversal / Переворот** | Контратака на распознанное и допустимое действие противника |
| **Crosscut / Перекрёстный удар** | Атака с выбором направления/варианта в рамках поддерживаемого weapon model |
| **Pinning Thrust / Прижимающий выпад** | Короткое позиционное ограничение, подчинённое CC/DR |
| **Changing Grip / Смена хвата** | Тактическая смена применения поддерживаемого оружия, не новый инвентарь и не клиентская механика |
| **Master's Answer / Ответ мастера** | Сильный ответ, если игрок правильно подготовил opening |
| **Perfect Form / Совершенная форма** | Ultimate: временно расширяет окно для точной серии, а не просто умножает весь урон |

### 8.4 Weapon identity

Сначала проводится аудит реально поддерживаемых weapon families, attribute modifiers, attack cadence и offhand semantics. Нельзя обещать уникальные свойства оружия, которые Paper 26.2 или текущий Combat Core не предоставляет.

Оружейные семейства могут менять тактическое применение отдельных техник, но не должны создавать скрытые специализации или обязательные редкие предметы для полноценной игры.

### 8.5 Таланты

- **Forms:** выбор оружейного подхода и модификации техник.
- **Counters:** чтение атак, ответы и наказание за ошибки.
- **Flow:** переходы между техниками, openings и эффективный расход Rage.

### 8.6 Counterplay

Weaponmaster должен иметь высокий потолок мастерства, но не требовать угадывать случайные скрытые состояния. Противник сохраняет контригру через смену темпа, дистанцию, feints/непредсказуемые действия там, где их реально поддерживает сервер, и контроль.

---

## 9. Общая матрица ролей и специализаций

| Специализация | Роль | Главная ценность | Не должна становиться |
|---|---|---|---|
| Guard | TANK | защита группы, удержание угрозы, контроль позиции | главным DPS или безусловным иммунным щитом |
| Berserker | DAMAGE | sustained pressure, offensive tempo, риск/награда | танком через пассивный self-heal |
| Weaponmaster | DAMAGE | точные техники, counters, openings | второй Rogue с combo-point копией |

На этапе реализации роль сверяется с SpecRoles, threat/role contracts и реальным тестовым поведением. Текущая метка FIGHTER для Arms/Fury должна быть мигрирована/переименована только в рамках согласованного role model, не отдельным несвязанным рефакторингом.

---

## 10. Patch map 1.17.x с зависимостями

Предлагаю распределить работу так, чтобы классы не зависели от несуществующей группы, а loot/crime не тормозили старт Warrior.

### 1.17.0 — Architecture, Group Core & Class Foundation

**P0 — до Warrior:**
- зафиксировать Group Domain contracts и ownership;
- реализовать базовую Party: create/invite/accept/leave/kick/leader/disband;
- persistence и reconnect semantics;
- relationship resolver с измерениями Clan/Group/Faction и AVAILABLE/UNAVAILABLE;
- Faction adapter поверх существующего RaskolCore passport hook;
- Clan adapter contract и source/API audit конкретного установленного Clans plugin;
- target-selection application owner и immutable TargetView; Paper 26.2 interaction adapter;
- базовые tests и диагностика.

**P1 — параллельно:**
- class dossiers и аудит всех текущих 18 специализаций;
- weapon family/attack cadence audit;
- Warrior ability/talent consumer inventory;
- baseline survivability/TTK methodology.

**Не включать:** Group Loot, crime system, полноценные raid groups, массовый faction warfare.

### 1.17.1 — Warrior Rework

- реализовать Guard, Berserker и Weaponmaster по отдельным dossiers;
- общий Warrior Rage и три specialization-specific Resource Policy;
- Guard stance/target/interception model;
- Group Domain integration для Guard;
- обновлённые talent trees, Class Book, HUD/hotbar, FX/audio identity;
- миграция старых IDs и билдов после consumer/storage audit;
- Paper 26.2 tests, Combat Core integration, PvP/PvE matchup matrix.

### 1.17.2 — Mage Rework

- три школы/пути и общий spell/resource architecture;
- новые school states, взаимодействия и anti-recursion;
- FX/audio identity и resource-pack fallback;
- group context для поддержки, контроля и encounter roles.

### 1.17.3 — Hunter Rework

- три пути и полноценная pet domain integration;
- Beastmaster tank viability decision;
- threat ownership pet/owner и lifecycle;
- group/encounter pet contribution.

### 1.17.4 — Rogue Rework

- stealth, tempo, positioning и counterplay;
- PvP legality и crime-policy integration points;
- state lifecycle и target rules.

### 1.17.5 — Priest Rework

- три пути лечения/поддержки/урона;
- threat от healing/support;
- group eligibility и healing attribution.

### 1.17.6 — Group Loot, Threat, Roles & Encounter Integration

- Group Loot modes, eligibility snapshot, escrow/recovery;
- shared Threat Domain и role validation;
- encounter groups, raid/large-party decision only after content audit;
- cross-class group synergy and threat matrix;
- integration tests с фактическим mob/drop provider.

### 1.17.7 — Faction Policy, Crime & Optional Warlock

- явная policy для преступлений внутри Faction;
- duel/war/outlaw/territory overrides и последствия;
- auditability и anti-abuse;
- Warlock full rework — optional; Demonology tank proposal evaluated separately, not assumed.

### 1.17.8 — Integration & Stabilization

- сквозной PvP/PvE/group test matrix;
- loot integrity, threat stability, role composition;
- survivability, burst, TTK and resource economy;
- migration/rollback, Paper 26.2 runtime, performance budgets;
- documentation and release gate.

---

## 11. Технические контракты и safety rails

- Один Modular Monolith, отдельные домены по принятым ADR; не отдельный плагин для каждой подсистемы.
- Group/Clan/Faction/Targeting/Threat/Loot — разные владельцы состояния.
- Clans и RaskolCore — внешние provider adapters, не источники внутренних mutable objects.
- Group/loot operations используют typed results, operation IDs, idempotency и commit boundary.
- Combat effects — только через существующий Combat Core; не прямые setHealth, raw nested damage или side effects из MONITOR.
- CC — только через shared CC service, DR и encounter immunity.
- Rage — только через Resource Core/Resource Policy.
- Threat — только через shared Threat Domain; текущий Mob#setTarget не является достаточной реализацией threat.
- Group/loot persistence — domain-owned; кэш не является источником истины.
- Все Bukkit/Paper entity/player references краткоживущие и используются только в разрешённом server thread context.
- Временные состояния имеют TTL, owner, cleanup при death/logout/world change/group change/reload/disable.
- Никаких обязательных клиентских модов. UI через команды, inventory GUI, Adventure components, стандартные interaction events и доступные Paper 26.2 API.
- Resource pack необязателен; без него остаются vanilla sound/particle/item fallbacks.
- Никаких изменений RaskolNPC, Clans plugin, RaskolCore, RaskolMobs или live server в рамках этого документа.

---

## 12. Обязательные проверки до реализации

### Group/Relationship
- concurrent invite/accept, duplicate requests, stale group version;
- leave/kick/disband/leader transfer;
- reconnect, death, world change, offline members;
- Clan provider unavailable vs no clan;
- faction passport change and immediate cache invalidation;
- Clan > Group > Faction precedence and unknown/unavailable dimensions;
- crime/duel/war overlays do not corrupt membership.

### Targeting/Guard
- exact Paper 26.2 event behavior on deployed build;
- offhand/cancelled/NPC/decorative entity cases;
- primary target, emergency target, temporary unavailable target;
- target leaves group, changes world, dies, disconnects, reconnects;
- full interception and partial protection attribution;
- rejected/cancelled damage does not grant Rage/Threat;
- no duplicate damage, healing, resource or threat application.

### Warrior
- all ability declarations have consumers;
- every talent has tests and Class Book representation;
- each spec has distinct solo and group loop;
- Rage generation/spending/decay/persistence;
- Guard stance transition and stance-ability interactions;
- weapon-family compatibility and offhand behavior;
- burst/TTK/survivability with actual Combat Core integration;
- Paper 26.2 runtime and plugin lifecycle.

### Loot (1.17.6)
- group composition snapshot at encounter completion;
- late join/leave/disconnect/disband;
- inventory full, offline claim, restart recovery;
- duplicate claim, concurrent claim and item identity;
- mode changes while encounter/loot session is active;
- eligible support roles not excluded by damage-only contribution.

---

## 13. Что остаётся на ревью владельца проекта

Это проектное предложение, не набор автоматически принятых решений. На ревью нужно подтвердить или изменить:
- общий Group Domain и базовую Party-модель;
- смысл приоритета Clan → Group → Faction и отдельность crime/legal overlays;
- стартовый размер Party и необходимость raid groups;
- перечень loot modes и default;
- границы Guard ally protection (Party only в первой версии);
- концепции Berserker и Weaponmaster;
- рабочие названия/лор;
- конкретный ability kit и talent trees;
- точные значения, cooldowns, costs и баланс — только после отдельного исследования и явного approval.

До такого approval ничего из этого документа не является разрешением на production code/balance changes, merge, tag, release или deployment.

## 14. Утверждённое ограничение сложности и удобства Paper

Владелец проекта утвердил концепцию класса Воин и отдельно потребовал не перегружать управление: класс предназначен для обычного Minecraft на Paper 26.2, без обязательных клиентских модов и дополнительных клавиш.

Обязательные UX-ограничения для реализации:

- Глубина класса должна идти от выбора цели, момента и тактического ответа, а не от большого количества активных кнопок, скрытых состояний и коротких таймеров.
- Не превращать каждую способность в отдельную кнопку для каждой стойки. Стойки меняют ограниченное число свойств общего набора; базовая логика способности остаётся узнаваемой.
- Не вводить отдельные шкалы Rage, combo points, charge stacks и параллельные ресурсы для специализаций. Для Воина остаётся один общий Rage; краткоживущие состояния допустимы только при очевидной пользе и автоматической очистке.
- Не требовать точного попадания в микроскопические окна, постоянного отслеживания десятков proc-индикаторов или обязательного чередования длинных последовательностей.
- Любая групповая цель выбирается стандартным серверным UI/interaction flow; никаких модовых клавиш, клиентских макросов или обязательного resource pack.
- Предпочитать контекстные действия и ясные состояния интерфейса. Class Book показывает полное описание, а HUD/hotbar — короткое назначение и только действительно важное состояние.
- До реализации провести UX-прототип на Paper 26.2: все способности должны быть доступны привычным способом, не конфликтовать с обычными действиями Minecraft и оставаться понятными в бою.
- Если механика требует слишком много одновременных ручных операций, её следует объединить, автоматизировать безопасную часть или удалить, а не добавлять ещё один слот.

### Рабочий предел активного управления

Предварительная цель для первого игрового прототипа — компактный набор примерно из 5–6 часто используемых активных действий на специализацию плюс Ultimate и переключение стойки там, где оно есть. Это UX-ориентир для тестирования, а не окончательное число слотов или утверждённый баланс.

Для Guard восемь направлений из раздела 6.3 не означают восемь обязательных отдельных кнопок: на прототипе их следует свести к компактному набору, а некоторые функции объединить в контекстные варианты. Три стойки остаются ручными и переключаемыми в бою, но не должны умножать число кнопок на три.

### Критерий приёмки

Игрок, использующий обычный Paper-клиент, должен суметь понять свою основную роль, выбрать союзника и применить ключевые способности без внешних модов, сложной комбинации клавиш или постоянного чтения нескольких параллельных шкал. При неудаче UX упрощается до добавления новых механик.
