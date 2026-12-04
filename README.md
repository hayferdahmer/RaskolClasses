<!--
  Если ты читаешь исходник этого файла — значит, ты из своих.
  Пирог на столе, чай ещё горячий. Присаживайся.
-->

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="banner-dark.svg"/>
    <source media="(prefers-color-scheme: light)" srcset="banner-light.svg"/>
    <img src="banner.svg" alt="RASKOL CLASSES — боевой слой сервера «РАСКОЛ | ДВЕ КОРОНЫ»" width="100%"/>
  </picture>
</p>

<p align="center">
  <a href="https://github.com/hayferdahmer/RaskolClasses/actions/workflows/build.yml"><img src="https://img.shields.io/github/actions/workflow/status/hayferdahmer/RaskolClasses/build.yml?branch=main&style=flat-square&label=forge&labelColor=2d1b45" alt="RASKOL Forge"/></a>
  <a href="CHANGELOG.md"><img src="https://img.shields.io/endpoint?style=flat-square&url=https%3A%2F%2Fraw.githubusercontent.com%2Fhayferdahmer%2FRaskolClasses%2Fmain%2F.github%2Fbadges%2Frelease.json" alt="build version"/></a>
  <a href="#install"><img src="https://img.shields.io/endpoint?style=flat-square&url=https%3A%2F%2Fraw.githubusercontent.com%2Fhayferdahmer%2FRaskolClasses%2Fmain%2F.github%2Fbadges%2Fselftest.json" alt="selftest"/></a>
  <img src="https://img.shields.io/endpoint?style=flat-square&url=https%3A%2F%2Fraw.githubusercontent.com%2Fhayferdahmer%2FRaskolClasses%2Fmain%2F.github%2Fbadges%2Ftests.json" alt="unit-тесты"/>
  <br/>
  <img src="https://img.shields.io/endpoint?style=flat-square&url=https%3A%2F%2Fraw.githubusercontent.com%2Fhayferdahmer%2FRaskolClasses%2Fmain%2F.github%2Fbadges%2Fpaper.json" alt="paper"/>
  <img src="https://img.shields.io/endpoint?style=flat-square&url=https%3A%2F%2Fraw.githubusercontent.com%2Fhayferdahmer%2FRaskolClasses%2Fmain%2F.github%2Fbadges%2Fjava.json" alt="java"/>
  <a href="https://github.com/hayferdahmer/RaskolClasses/commits/main"><img src="https://img.shields.io/github/last-commit/hayferdahmer/RaskolClasses?style=flat-square&label=%D0%BF%D0%BE%D1%81%D0%BB%D0%B5%D0%B4%D0%BD%D0%B8%D0%B9%20%D0%BA%D0%BE%D1%81%D1%82%D1%91%D1%80&labelColor=2d1b45&color=b08d3e" alt="last commit"/></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/proprietary-8b0000?style=flat-square&label=license&labelColor=2d1b45" alt="license"/></a>
</p>



> **Статус разработки:** `main` остаётся на **1.16.0-SNAPSHOT**. В отдельной ветке `release/1.16.0` подготовлен кандидат **1.16.0** (`b1141411`). Его release CI и RIPS signing-verification прошли; подписанный OFFICIAL verification JAR сформирован. Кандидат ещё не опубликован: live smoke test на Paper 26.2 + Java 25 и отдельное разрешение на публикацию остаются обязательными. Последний официальный GitHub Release — **[v1.15.8](https://github.com/hayferdahmer/RaskolClasses/releases/tag/v1.15.8)**. Не устанавливайте SNAPSHOT или обычный CI build artifact на production.

<p align="center">
  <i>«Присядь к огню, путник. За окном — две короны и одна война,<br/>
  а здесь — шесть дорог, три тропы на каждую и тёплый свет из окон.»</i>
</p>

<p align="center">
  <b>⚜ &nbsp;Боевой слой сервера «РАСКОЛ | ДВЕ КОРОНЫ»&nbsp; ⚜</b><br/>
  <sub>шесть путей · две короны · одна война</sub>
</p>

<br/>

<p align="center">
  <b>🕯 Оглавление свитка 🕯</b><br/>
  <a href="#crowns">I · Две короны</a> ·
  <a href="#paths">II · Шесть путей</a> ·
  <a href="#trees">III · Деревья путей</a> ·
  <a href="#combat">IV · Боевые системы</a><br/>
  <a href="#plus">V · raskolspec+</a> ·
  <a href="#architecture">VI · Устройство замка</a> ·
  <a href="#commands">VII · Заклинания</a> ·
  <a href="#placeholders">VIII · Руны</a><br/>
  <a href="#items">IX · Кузница</a> ·
  <a href="#install">X · Очаг</a> ·
  <a href="#docs">XI · Библиотека</a>
</p>

<br/>

<table align="center">
  <tr>
    <td align="center"><b>6</b><br/><sub>классов</sub></td>
    <td align="center"><b>18</b><br/><sub>специализаций</sub></td>
    <td align="center"><b>8</b><br/><sub>школ урона</sub></td>
    <td align="center"><b>9</b><br/><sub>типов контроля</sub></td>
    <td align="center"><b>5</b><br/><sub>видов DoT</sub></td>
    <td align="center"><b>167</b><br/><sub>headless-чеков</sub></td>
  </tr>
</table>

<br/>

> **RaskolClasses** — боевой слой Paper-сервера: шесть классов с собственными ресурсами, три специализации на класс с деревьями Спек 2.0, восемь школ урона с пятиступенчатой митигацией, контроль с убывающей отдачей, DoT-ядро, проки, петы и каталог из 342 предметов с сетами.
>
> Ниже — правила боя, конфигурация и операторские команды; сборка и проверка — в главе X «Очаг».

<p align="center"><img src="docs/assets/divider.svg" width="640" alt="⚜"/></p>

<a id="crowns"></a>

<details>
<summary><b>⚜ Глава I · Две короны</b></summary>

<sub><i>Золото и порядок против багрянца и пепла. Короны задают тон серверу.</i></sub>

<table align="center">
  <tr>
    <td align="center" width="260"><img src="docs/assets/emblems/dawn.svg" width="190" alt="Рассвет"/><br/><b>Рассвет</b><br/><sub>золото · свет · клятва</sub></td>
    <td align="center" width="260"><img src="docs/assets/emblems/valradis.svg" width="190" alt="Вальрадис"/><br/><b>Вальрадис</b><br/><sub>багрянец · пепел · долг</sub></td>
  </tr>
</table>

| Корона | Цвет | Аура | Природа |
| --- | --- | :-: | --- |
| ☀️ **Рассвет** | золото | `END_ROD` | Свет, порядок, клятва |
| 🐉 **Вальрадис** | багрянец | `SOUL_FIRE_FLAME` | Дракон, пепел, долг |

</details>

<a id="paths"></a>

<details>
<summary><b>⚜ Глава II · Шесть путей</b></summary>

<sub><i>У каждого пути — своя традиция, свой ресурс и свой главный атрибут.</i></sub>

<table align="center">
  <tr>
    <td align="center" width="150"><img src="docs/assets/emblems/warrior.svg" width="120" alt="Воин"/><br/><b>Воин</b><br/><sub>Нордика</sub></td>
    <td align="center" width="150"><img src="docs/assets/emblems/hunter.svg" width="120" alt="Охотник"/><br/><b>Охотник</b><br/><sub>Путь ведьмака</sub></td>
    <td align="center" width="150"><img src="docs/assets/emblems/priest.svg" width="120" alt="Жрец"/><br/><b>Жрец</b><br/><sub>Католика</sub></td>
  </tr>
  <tr>
    <td align="center" width="150"><img src="docs/assets/emblems/mage.svg" width="120" alt="Маг"/><br/><b>Маг</b><br/><sub>Эллада</sub></td>
    <td align="center" width="150"><img src="docs/assets/emblems/rogue.svg" width="120" alt="Разбойник"/><br/><b>Разбойник</b><br/><sub>Ночные гильдии</sub></td>
    <td align="center" width="150"><img src="docs/assets/emblems/warlock.svg" width="120" alt="Чернокнижник"/><br/><b>Чернокнижник</b><br/><sub>Фолиант Душ · скрытый</sub></td>
  </tr>
</table>

| Класс | Традиция | Ресурс | Атрибут | Роль |
| --- | --- | --- | :-: | --- |
| ⚔️ **Воин** | Нордика | Ярость · −5/с вне боя | `STR` | Передовая линия, execute-финишеры |
| 🏹 **Охотник** | Путь ведьмака | Концентрация · +5/с вне боя | `AGI` | Дистанция, метки, ловушки |
| 🕯️ **Жрец** | Католика | Свет · +2/с всегда | `INT` | Лечение, щиты, кары, очищение |
| 🔮 **Маг** | Эллада | Мана · тиры по порогам | `INT` | Бурст, зоны, горение и охлаждение |
| 🗡️ **Разбойник** | Ночные гильдии | Энергия · +10/с | `AGI` | Скрытность, яды, спина |
| 📕 **Чернокнижник** | Фолиант Душ · скрытый | Скверна · событийная | `INT` | Дрейн, диспел, анти-хил, DoT |

</details>

<a id="trees"></a>

<details>
<summary><b>⚜ Глава III · Деревья путей</b></summary>

<sub><i>С 15 уровня каждая дорога расходится на три тропы. Выбирай внимательно: все сразу не пройти.</i></sub>

С 15 уровня каждый класс открывает **три специализации** с деревом прогрессии (Спек 2.0): 20–21 узел, шесть рядов. Бюджет очков за карьеру — **46** (15 → 60, +1 за уровень). Старт, бюджет и гейты читаются из `spec2.start-level`, `spec2.max-points` и `spec2.row-gates`.

Ёмкость дерева не меньше бюджета, поэтому закрыть дерево целиком нельзя: выбор ветки остаётся осознанным билдом. Нижнюю границу контролируют `spec2.tree-capacity-min` и чек 93 в `/rc selftest`.

**Гейты рядов** считаются по очкам, вложенным внутрь самого дерева.

| Ряд | 1 | 2 | 3 | 4 | 5 | 6 · ульт |
| --- | :-: | :-: | :-: | :-: | :-: | :-: |
| Очков в дереве | 0 | 5 | 10 | 15 | 20 | 30 |

**Специализации** — по три на класс. Буква справа — роль тропы.

```text
┌─ Воин
│   ├─ Оружие············· F
│   ├─ Неистовство········ F
│   └─ Защита············· T
├─ Охотник
│   ├─ Стрельба··········· F
│   ├─ Выживание·········· F
│   └─ Повелитель зверей·· F
├─ Жрец
│   ├─ Послушание········· H
│   ├─ Свет··············· H
│   └─ Тьма··············· F
├─ Маг
│   ├─ Тайная магия······· F
│   ├─ Огонь·············· F
│   └─ Лёд················ F
├─ Разбойник
│   ├─ Ликвидация········· F
│   ├─ Головорез·········· F
│   └─ Скрытность········· F
└─ Чернокнижник
    ├─ Колдовство········· F
    ├─ Разрушение········· F
    └─ Демонология········ F
```

**Роли** дают пассивный вклад в группу.

| Роль | Эффект |
| --- | --- |
| `F` FIGHTER | +2% урона |
| `T` TANK | +5% ccResist · +5% получаемого лечения |
| `H` HEALER | +5% исходящего лечения |

**Типы узлов:** `passive_stat` · `passive_proc` · `unlock_ability` · `enhance_ability` · `ultimate` (ряд 6, 1/1). Ранги 1–5, стоимость ранга — 1 очко в любом из трёх деревьев класса, пререквизиты ранговые. Узлы `resist` принимают таргет-школу (`nature`, `fire`, …) и дают стихийный резист.

<details>
<summary><b>🧭 Как ходить по тропам</b></summary>

1. `/rc menu` → **Специализации**: выбор основной спеки — один раз, бесплатно, с 15 уровня.
2. **Деревья путей**: ЛКМ по узлу даёт +1 ранг.
3. ПКМ по купленному узлу — респец одного ранга: взвод 30 с, затем подтверждение. Цена: `spec2.node-respec-base` + `spec2.node-respec-per-rank` × ранг.
4. Кристалл — платный сброс **всего** дерева с возвратом очков в общий пул.

Вкладка листает ряды ◀ ▶ и переключает спеки класса: основная и две вторичные.

</details>

</details>

<a id="progression"></a>

<details>
<summary><b>⚜ Прогрессия персонажа · кандидат 1.16.0</b></summary>

**Уровень персонажа:** 1–60. Источник истины — профиль игрока в `plugins/RaskolClasses/characters.yml`. Уровень больше не вычисляется из AuraSkills, ванильного опыта Minecraft или среднего навыков. AuraSkills полностью удалён из интеграций плагина.

- Порог перехода: `120 + 18 × уровень + round(0.9 × уровень²)`.
- Полный путь с 1-го до 60-го уровня: **102 132 RPG XP**.
- Опыт начисляется за разрешённые естественные PvE-появления мобов согласно `experience.mob-rewards`; убийства игроков XP не дают.
- Игрок без профиля начинает с уровня 1 и 0 XP. Старый уровень AuraSkills не переносится.
- Квитанции квестовых наград хранятся в `processed-quest-rewards` того же файла; повторная доставка одного completion UUID не выдаёт XP повторно.
- Команды администратора: `/rc xp view`, `/rc xp add`, `/rc xp set` (право `raskolclasses.admin.progression`).

**Граница текущей реализации:** `characters.yml` — единое активное хранилище прогрессии, XP, основной специализации, рангов всех деревьев и квестового reward ledger (storage schema v3; schema профиля v1). `Spec2Storage` — совместимый фасад над `CharacterProfileStorage`; отдельная запись `spec2-storage.yml` больше не используется. При старте `Spec2StorageMigration` переносит данные из `spec2-storage.yml` и legacy `spec2.yml` с приоритетами, backup и архивацией только после подтверждённой записи. Class Lock определяет класс через единственную подтверждённую primary-группу `class_<NAME>`; при конфликте сохранённые ранги не удаляются. Live-проверка Class Lock на фактической конфигурации LuckPerms сервера относится к 1.16.1. Soul Tome `replace` — к 1.16.4. Кандидат 1.16.0 прошёл release-branch CI и RIPS signing-verification; подписанный OFFICIAL verification JAR сформирован. Live smoke test на реальном Paper 26.2 + Java 25 ещё не проведён. Релиз не опубликован, тег `v1.16.0` не создан.

Подробности: [Class Lock](docs/architecture/V160_CLASS_LOCK.md) · [схема профиля](docs/architecture/V160_CHARACTER_PROFILE_STORAGE.md) · [кривая и награды](docs/architecture/V160_EXPERIENCE_PROGRESSION.md) · [операционный runbook](docs/RUNBOOK.md).

</details>

<a id="combat"></a>

<details>
<summary><b>⚜ Глава IV · Боевые системы</b></summary>

<sub><i>Подсистемы ниже складываются в один язык боя. Открывай свитки по одному.</i></sub>

<details>
<summary>🫀 <b>Здоровье</b></summary>

<br/>

HP считается от базы, атрибута и уровня; процентные узлы `hp_pct` применяются последними.

```text
HP = base-hp + STR × per-str + level × per-level
   + (STR-main ? level × main-str-bonus : 0)
   + gear-hp
   × (1 + hp_pct / 100)
```

| Механика | Описание |
| --- | --- |
| **План B** | carrier ≤ 1024 (ванильный `max_health`), formula без потолка, scale = carrier / formula |
| **HpPool** | Единые точки входа `healFormula`, `currentFormulaHp`, `targetCarrier` |
| **Защита от бурста** | Окно 3 с ≤ 18%, анти-ваншот ≤ 35%, LOS для площадей, летальность среды |
| **Восстановление на входе** | `pendingRestore`: ratio из `health.yml` применяется после загрузки класса LuckPerms; релог в первые секунды не портит сохранённое HP |
| **Отложенная запись** · 1.14.7 | `saveHealth()` пишет в память, на диск данные сбрасываются периодически (`storage.health-flush-seconds`, по умолчанию 60 с): один проход вместо N записей файла |

**Ориентиры максимального HP.**

| Класс | L40 | L60 |
| --- | --: | --: |
| Воин | ≈ 1780 | ≈ 2560 |
| Маг / Жрец / Чернокнижник | ≈ 700 | ≈ 840 |

</details>

<details>
<summary>🌌 <b>Школы урона</b> · 1.12.x</summary>

<br/>

8 школ (`PHYSICAL`, `FIRE`, `FROST`, `NATURE`, `SHADOW`, `HOLY`, `ARCANE`, `TRUE`) сворачиваются в 3 канала защиты.

**Порядок митигации.**

| Шаг | Этап | Предел |
| :-: | --- | --- |
| 1 | Канал защиты (3 канала) | — |
| 2 | Резист канала | — |
| 3 | Пробитие, flat → pct | кап 40% |
| 4 | Стихийный резист | кап 60% |
| 5 | Поглощение | кап 90% |

Иммунитеты и уязвимости мобов, множители школ, маппинг ванильных причин урона на школы.

</details>

<details>
<summary>🗡️ <b>Владение оружием</b> · 1.15.2</summary>

<br/>

Матрица 8 типов оружия × 6 классов: `×1.00` — родное оружие класса, `×0.75` — знакомое, `×0.50` — чужое. Множитель применяется к PHYSICAL-урону в `applyOutgoingOffense` (после base+add, до stealth/amplifier/crit); MAGIC-канал он не затрагивает.

| Класс | Родное · ×1.00 | Знакомое · ×0.75 | Чужое · ×0.50 |
| --- | --- | --- | --- |
| **Воин** | SWORD · AXE · MACE | DAGGER | BOW · CROSSBOW · STAFF · WAND |
| **Охотник** | BOW · CROSSBOW | DAGGER · AXE | MACE · SWORD · STAFF · WAND |
| **Разбойник** | DAGGER | SWORD | AXE · MACE · BOW · CROSSBOW · STAFF · WAND |
| **Маг** | STAFF · WAND | — | DAGGER · SWORD · AXE · MACE · BOW · CROSSBOW |
| **Жрец** | MACE | STAFF · WAND | DAGGER · SWORD · AXE · BOW · CROSSBOW |
| **Чернокнижник** | WAND | STAFF | DAGGER · SWORD · AXE · MACE · BOW · CROSSBOW |

`/rc debug <ник>` печатает разбор: «Владение оружием: SWORD → NATIVE (×100.0% урона)». Selftest 131–133 проверяют 48 ячеек матрицы, конкретные пары WARRIOR/HUNTER и null-защиту.

</details>

<details>
<summary>🔥 <b>DoT-ядро</b> · 1.12.4–1.14.0</summary>

<br/>

**Реестр `dots.*`.**

| DoT | Школа |
| --- | --- |
| `burning` | FIRE |
| `poison` | NATURE |
| `bleed` | PHYSICAL |
| `chilled` | FROST |
| `wither` | SHADOW |

Стеки, атрибуция владельца, кап суммарного DoT-DPS — 6% formula-maxHP. Средовые триггеры: вода и пушистый снег гасят огонь, огонь и лава плавят лёд. Очищение жреца снимает NATURE + SHADOW. В HUD — отдельная DoT-строка.

</details>

<details>
<summary>⛓️ <b>Контроль и убывающая отдача</b> · 1.13.0</summary>

<br/>

9 типов CC, 6 категорий DR. Окно 15 с, множители `[1.0, 0.5, 0.25, 0.0]`: четвёртый CC в окне даёт иммунитет.

- `ccResist` / `ccPower` / `ccReduction`: класс + Скверна + узлы деревьев + роль TANK.
- Гейт каста, прерывание каналов (`CastChannels`), обёртка ванильных зелий через DR, `breaksOnDamage` для ROOT/FEAR.
- Визуал: голограмма `TextDisplay` над целью.

</details>

<details>
<summary>🎲 <b>Проки</b> · 1.14.3–1.14.6</summary>

<br/>

`combat/ProcService` — единый фасад proc-узлов.

**Контракт единиц.** Значение узла — доля шанса за ранг (0.15 = 15%), бросок выполняется при событии. Сила эффекта берётся из `spec2.procs.<id>.amp`: riposte +50%, revenge +10%, headshot ×2, second_wind 8% HP, reflect_magic 20% и т. д.

Amplifier следующего удара ставится на защищавшегося: parry, dodge, block.

</details>

<details>
<summary>🐺 <b>Пет-система</b> · 1.14.6</summary>

<br/>

`pet/PetService` + `PetDef` + `PetMath`.

| Пет | Владелец | Время жизни | Масштаб |
| --- | --- | --- | --- |
| `wolf` | Охотник | постоянный | STR / WP |
| `demon` | Чернокнижник | 12 с | INT / SP |
| `shadowfiend` | Жрец | 8 с | INT / SP |

| Правило | Описание |
| --- | --- |
| **Масштаб** | hp = base + attr × 2, dmg = base + power × 0.3, далее × узлы `pet_hp_pct` / `pet_dmg_pct` |
| **Жизненный цикл** | 1 пет на владельца, следование 12 блоков, дезспавн на смерть и выход |
| **Бой** | Гейты `canHit`, ретаргет на цель владельца |
| **Баффы** | `beast_ferocity`, `bestial_wrath`; ульт-поглощение `demon_soul` |

</details>

<details>
<summary>💚 <b>Лечение и роли</b> · 1.14.7</summary>

<br/>

Единый путь лечения идёт через `CustomHealEvent`; статический маркер `healerMark` удалён — атрибуция целителя живёт в `CustomHealEvent.getHealer()`.

| Множитель | Источник |
| --- | --- |
| `heal_out_pct` | Узлы деревьев (исходящее лечение) |
| HEALER | Роль, +5% исходящего лечения (`Spec2RoleListener`) |
| `heal_received_pct` | Узлы деревьев (получаемое лечение) |
| TANK | Роль, +5% получаемого лечения (`Spec2RoleListener`) |

</details>

<details>
<summary>📊 <b>Шкала ресурса</b> · 1.14.7</summary>

<br/>

Шкала ресурса в unified-actionbar нормируется на `ResourceState.getEffectiveMax()`, а не на константу 100. Узлы `resource_max` и `setCeiling` из spec2 растягивают бар для потолка выше 100; текст рядом показывает `res/effectiveMax`.

</details>

</details>

<a id="plus"></a>

<details>
<summary><b>⚜ Глава V · Свиток мастера — raskolspec+</b></summary>

<sub><i>Курируемые билды по подписке: совет бывалых, запечатанный в один клик.</i></sub>

Мета-слой: команда куратора держит по два эталонных билда на каждую спеку (PvP и PvE), обновляет их в каждый баланс-патч, а игрок применяет билд в один клик.

| Компонент | Описание |
| --- | --- |
| **36 шаблонов** | 18 спек × 2 архетипа (`pvp`, `pve`); хранятся в `builds.yml` (извлекается из jar, правится админом) |
| **Валидация** | prereq-замкнутость, ранги ≤ maxRank, сумма ≤ 46 очков; битый шаблон отключается точечно |
| **Stale-маркер** | Шаблон с узлом из `spec2.disabled-nodes` помечается «⚠ обновляется после баланс-патча» |
| **Подписка** | 100 ⚜ империалов за 30 дней (PlayerPoints); продление суммирует дни |
| **Подарок** | `/rc plus gift <ник> <периоды>` — списание и грант онлайн- или известному оффлайн-игроку; оффлайн-нота на вход |
| **GUI** | `/rc plus`: каталог (статус, 2 карточки, покупка/продление) → confirm-экран (двойной клик, взвод 30 с) |
| **Тизер-модель** | Без подписки видны имя, tagline и счётчики узлов; содержимое и применение — платные |
| **Покупка** | `/rc plus buy [периоды]` или кнопка в GUI списывает PlayerPoints и продлевает срок; неудачная запись откатывает списание |
| **Бейдж** | `%raskolclasses_plus%` — дни до истечения или `expired`; LP-нода `raskolclasses.plus.active` |

> [!NOTE]
> Применение шаблона сбрасывает выбранное дерево, списывает внутриигровую цену респека и применяет ранги шаблона. Перед применением сервер повторно проверяет доступ: окончание или отзыв подписки во время открытого окна подтверждения не даёт обойти ограничение. Для бесплатного публичного режима установи `plus.enabled: false`.

</details>

<a id="architecture"></a>

<details>
<summary><b>⚜ Глава VI · Устройство замка</b></summary>

<sub><i>Карта залов: боевые подсистемы, RPG Core 1.16.0 и инфраструктура плагина.</i></sub>

| Слой | Структура |
| --- | --- |
| Способности | `ability/*Abilities` (6 китов) + `WarlockMath` / `WarlockFx` (pure и визуал) |
| Пассивки | `ability/passive/ClassPassive` + 6 файлов по классам; `PassiveListener` — диспетчер |
| Инсталляции | `install/InstallationHandler` + 6 обработчиков; `InstallationService` — реестр |
| Бой | `CombatService` (фасад) + `VanillaDamageListener` + `DamageCaps` + `CombatMath` (pure) |
| Владение оружием | `combat/WeaponMastery` (pure): матрица 8 × 6, множители PHYSICAL-урона |
| Школы | `combat/school/*`: `School`, `SchoolProfile`, `SchoolConfig`, `SchoolMitigation`, `SchoolImmunity` |
| Пробитие и резисты | `PenTraitsService`, `ElementalResistService` |
| DoT | `combat/dot/*`: `DotDef`, `DotInstance`, `DotMath` (pure), `DotService` |
| Контроль: ядро | `cc/*`: `CCType`, `DRCategory`, `DRState`, `CCInstance`, `CCService` |
| Контроль: защита и каналы | `CCGuard`, `CastGuard`, `CastChannels`, `CCFeedback`, `VanillaCCWrapper` |
| Контроль: команды и проверки | `CcSub`, `CcSanity` |
| Проки | `combat/ProcService`: amplifier, expose, undodgeable, stealth-состояния, crit-mult, dot-extend, vendetta refresh |
| Лечение | `event/CustomHealEvent` + `Spec2RoleListener` (композиция heal_out, HEALER, heal_received, TANK) |
| Петы | `pet/*`: `PetDef`, `PetMath` (pure), `PetService` (жизненный цикл, баффы, гейты) |
| Предметы | `item/*`: определения, шаблоны, PDC v1, снапшоты, аффиксы, сеты; `api/items` и `api/combat` |
| Спек 2.0: модель | `spec/*`: `Spec` (18), `SpecRole`, `SpecRoles`; `spec/model/*` |
| Спек 2.0: реестр | `spec/registry/trees/*Trees` (18 деревьев) |
| Спек 2.0: хранилище | `spec/storage/Spec2Storage` — совместимый фасад над `CharacterProfileStorage`; миграция старых файлов в `characters.yml` |
| Спек 2.0: сервис | `spec/service/Spec2Service` + `Spec2EffectsApplier`; `spec/listen/Spec2RoleListener` |
| Прогрессия персонажа | `character/progression/*`: кривая 1–60, начисление PvE XP, cap, квестовые награды и административное управление |
| Профили персонажей | `characters.yml`: единый versioned profile, XP, specialization state и ledger квестовых наград; storage schema v3 |
| Атрибуты | `AttributeService` (фасад) + `HpPool` (план B) + `AttributeModifiers` |
| HUD | `HpBarService` (HP и ресурс, отложенная запись `health.yml`) + `HudService` (DoT-строка, dirty-rendering) |
| Книга | `ClassBook` (фасад) + `gui/book/*Tab` (5 вкладок, включая «Снаряжение») |
| Команды | `RaskolCommand` (роутер) + `command/sub/*Sub` (debug, item, set, gear alias, foliant, health, cc) |
| Конфиг | `config.yml` (avoidance и hp-display в корне с 1.14.6-fix) + per-class `kits/<class>.yml` |
| Тесты | `/rc selftest` — **167 headless-чеков** (включая 3 зарезервированных skip-чека); unit-тесты — число в живом бейдже |

Pure-модули (`*Math`, `WeaponMastery`) не касаются Bukkit — на них и держатся headless-чеки.

</details>

<a id="commands"></a>

<details>
<summary><b>⚜ Глава VII · Заклинания оператора</b></summary>

<sub><i>Всё колдовство идёт через один роутер — `/rc`. Права перечислены в `plugin.yml`.</i></sub>

| Команда | Права | Описание |
| --- | --- | --- |
| `/rc` | — | Сводка игрока |
| `/rc menu` | `raskolclasses.menu` | Книга класса: 5 вкладок, включая экипировку |
| `/rc item list \| info \| give \| roll \| browse \| stats \| sets \| salvage \| craft` | `raskolclasses.admin.item` · `.give` · `.salvage` · `.craft` | Реестр, статистика, разбор и крафт предметов |
| `/rc set list \| info \| active` | `raskolclasses.admin.item` | Сеты и активные пороги |
| `/rc gear [ник]` | `raskolclasses.debug` | Псевдоним статистики экипировки |
| `/rc debug [ник]` | `raskolclasses.debug` | Атрибуты, резисты, pen, стихии, CC/DR, очки путей, владение оружием |
| `/rc debug profile` | `raskolclasses.debug` | Боевой профиль моба в прицеле |
| `/rc debug simulate …` | `raskolclasses.debug` | Дуэль и матрица TTK 6×6 |
| `/rc health` | `raskolclasses.debug` | MSPT/TPS, purge, аптайм, per-class конфиги |
| `/rc selftest` | `raskolclasses.debug` | 167 headless-чеков (3 зарезервированы и могут быть skipped) |
| `/rc cc list \| status \| clear \| test \| reset` | `raskolclasses.admin.cc` | Админка контроля с DR |
| `/rc foliant give <ник>` | `raskolclasses.admin` | Выдать Фолиант Душ |
| `/rc reload` | `raskolclasses.admin` | Перезагрузка `config.yml` + `kits/*.yml` |
| `/rc xp view <ник>` | `raskolclasses.admin.progression` | Просмотр уровня и XP персонажа онлайн-игрока |
| `/rc xp add <ник> <XP>` | `raskolclasses.admin.progression` | Начисление XP с аудитом действия |
| `/rc xp set <ник> <уровень> <XP-в-уровне>` | `raskolclasses.admin.progression` | Установка прогресса с проверкой порога уровня и аудитом |
| `/rc plus` | `raskolclasses.plus.use` | GUI raskolspec+: каталог шаблонов текущей спеки |
| `/rc plus status [ник]` | `raskolclasses.plus.use` | Статус подписки: дни до истечения или «истёк» |
| `/rc plus buy <периоды>` | `raskolclasses.plus.use` | Купить или продлить подписку за PlayerPoints |
| `/rc plus gift <ник> <n>` | `raskolclasses.plus.use` | Подарить n периодов (списание империалов) |
| `/rc plus grant <ник> <n>` | `raskolclasses.admin.plus` | Выдать подписку онлайн- или известному оффлайн-игроку |
| `/rc plus revoke <ник>` | `raskolclasses.admin.plus` | Отозвать подписку |

</details>

<a id="placeholders"></a>

<details>
<summary><b>⚜ Глава VIII · Руны-подстановки</b></summary>

<sub><i>Выбей руну на табличке, табло или в чате — PlaceholderAPI подставит значение.</i></sub>

```text
%raskolclasses_class%          %raskolclasses_level%       %raskolclasses_xp%
%raskolclasses_xp_to_next%     %raskolclasses_hp%         %raskolclasses_hp_max%
%raskolclasses_resource%      %raskolclasses_phys_resist% %raskolclasses_magic_resist%
%raskolclasses_dodge%         %raskolclasses_parry%
%raskolclasses_crit_melee%     %raskolclasses_crit_spell%  %raskolclasses_spec%
%raskolclasses_talent_points%  %raskolclasses_talents%     %raskolcrown_*%
```

`spec`, `talent_points` и `talents` читают spec2-слой: основная спека, доступные очки, потрачено и заработано.

</details>

<a id="items"></a>

<details>
<summary><b>⚜ Глава IX · Кузница</b></summary>

<sub><i>Здесь куют мечи, посохи и сетовые доспехи. Горн не остывает.</i></sub>

**⚒️ Каталог.** `items.yml` содержит настройки генерации, шаблоны, определения и сеты; при первом старте файл копируется из JAR. Штатный каталог — 342 предмета: 38 именных шаблонов оружия и брони × уровни 20/40/60 × редкости COMMON/RARE/EPIC. Доступны мечи, топоры, булавы, кинжалы, луки, арбалеты, копья, посохи и жезлы; каждому классу назначен тематический пятичастный комплект с бонусами за 2/4/5 надетых частей.

**📜 Команды.** `/rc item list`, `/rc item info <id>`, `/rc item give <ник> <id> [кол-во]`, `/rc item roll <ник> <id> [seed]`, `/rc item browse [запрос]`, `/rc item stats [ник]`, `/rc item sets [ник]`, `/rc item salvage`, `/rc item craft [id]`; браузер принимает поисковый запрос и фильтры класс/редкость, `stats` показывает hover-превью экипировки и прогресс сетов, `sets` выводит активные и потенциальные бонусы, `salvage` разбирает предмет в руке на фрагменты, `craft` создаёт предмет из фрагментов и монет. Сеты: `/rc set list|info <id>|active <ник>`. `/rc gear [ник]` остаётся алиасом для `/rc item stats`.

**🤝 Совместимость.** Предметы должны быть выданы через ItemsApi или админ-команду. Они хранят PDC формата v1; старые предметы RaskolGear не поддерживаются и не мигрируют. Удалите RaskolGear после обновления на 1.15.0.

**🔌 API.** Для RaskolMobs: `dev.raskol.classes.api.items.ItemsApi`, `dev.raskol.classes.api.combat.CombatProfileRegistry`, `CombatProfile`, `EntityLevelProvider`. RaskolClasses не создаёт мобов и не управляет их дропом.

</details>

<a id="install"></a>

<details>
<summary><b>⚜ Глава X · Очаг</b></summary>

<sub><i>Как собрать плагин, развести огонь и убедиться, что пламя горит ровно.</i></sub>

**Требования для целевой платформы проекта:** Paper 26.2, Java 25 (JDK 25 для сборки), Maven. `plugin.yml` задаёт `api-version: 26.2`; поддержка Paper 1.21.x не заявляется.

```bash
mvn -B clean verify
cp target/raskol-classes-*.jar plugins/
# перезапуск сервера
/rc selftest   # ожидается 167 чеков; три зарезервированных чека могут быть SKIP
```

```text
пламя:  ████████████████████████████████  167 checks (до 3 reserved SKIP)
```

Профиль `-Pdev` добавляет `-Xlint:all` и SpotBugs: `mvn -Pdev -B verify`.

> [!NOTE]
> При первом старте 1.14.4+ выполняется миграция хранилища: `spec2.yml` → `spec2-storage.yml` (rename, содержимое не меняется). В логе появится строка `spec2: migrated …`.

**Softdepend:** `LuckPerms` · `PlaceholderAPI` · `RaskolCore` · `Towny` · `Vault` · `AuthMe` · `Essentials` · `packetevents` · `PlayerPoints`. Каждый опционален, деградация graceful.

<details>
<summary>🧪 <b>Регресс-матрица selftest</b> · 167 чеков</summary>

<br/>

| Область | Чеки |
| --- | :-: |
| Атрибуты и бой | 1–21 |
| spec2-экономика | 22–24 |
| Ресурсы, план B | 29–36 |
| Чернокнижник, `WarlockMath`, sanity | 37–48 |
| Школы | 49–65 |
| DoT, баланс | 66–75 |
| CC / DR | 76–90 |
| spec2-модель | 91–94 |
| Переносимые slots 4–5 | 95–98 |
| unlock-покрытие | 99 |
| heal, паверы, ресурс, проки, боевые pct | 100–104 |
| resist-школа, `resetNode`, конфиг-точки | 105–107 |
| Пет-ядро | 108–112 |
| spec2.procs (полная) | 113 |
| kit_dur, attack_speed, контракт C | 114–116 |
| HAS_DEPENDENTS, антиспам-метка | 117–118 |
| Стоп-лист и достижимость spec2 | 121–122 |
| raskolspec+: шаблоны/подписка/stale | 123–125 |
| Предметы 1.15.0: реестр, инварианты, удаление Gear | 128–130 |
| Владение оружием: матрица, пары, null | 131–133 |
| Локализация сообщений предметного слоя | 134 |
| Крафт и фрагменты 1.15.4: реестр, pure-математика, рецепты | 135–137 |
| UI/UX 1.15.5: hover-превью, pure-фильтр браузера | 138–139 |
| Рецепты, LuckPerms, SafeStorage, Foliant и крафт-гейты | 140–146 |
| DoT, combat listener, burst rollback, row-gates и экономика | 147–154 |
| Конкурентность атрибутов, purge чужих деревьев, FX ownership | 155–158 |
| Контракт unlock ability, FactionHook, affix/PDC/config guards, DAG prereq | 159, 161, 163–166 |
| Зарезервированные проверки (могут быть SKIP) | 160, 162, 167 |

Всего в реестре 167 чеков; три позиции зарезервированы под проверки, требующие специальной синтетической среды, и могут отображаться как SKIP. Полный прогон — перед любым хотфиксом и релизом.

</details>

</details>

<a id="docs"></a>

<details>
<summary><b>⚜ Глава XI · Библиотека</b></summary>

<sub><i>Свитки для тех, кто хочет знать больше.</i></sub>

| Файл | Содержание |
| --- | --- |
| 🧭 [Дорожная карта](docs/ROADMAP.md) | Этапы разработки, статусы, зависимости и релизные блокеры |
| 🏛️ [Architecture Overview](docs/ARCHITECTURE.md) | Целевая архитектура, границы модулей и инварианты |
| 📜 [Decision Log](docs/DECISIONS.md) | Принятые архитектурные решения и их статус |
| 📍 [Development Status](docs/DEVELOPMENT_STATUS.md) | Срез main, PR, CI и следующие контрольные точки |
| 📘 [`docs/RUNBOOK.md`](docs/RUNBOOK.md) | Поддерживаемая платформа, установка, RIPS, миграции и troubleshooting |
| 📗 [`docs/architecture/V160_CHARACTER_PROFILE_STORAGE.md`](docs/architecture/V160_CHARACTER_PROFILE_STORAGE.md) | Схема профиля персонажа и миграция storage schema |
| 📗 [`docs/architecture/V160_EXPERIENCE_PROGRESSION.md`](docs/architecture/V160_EXPERIENCE_PROGRESSION.md) | XP-кривая, PvE-награды, анти-фарм и квестовые квитанции |
| 🔐 [`docs/RIPS-OPERATIONS.md`](docs/RIPS-OPERATIONS.md) | Подпись официальных артефактов и эксплуатация RIPS |
| ⚙️ [`docs/CI_CD_AUTOMATION.md`](docs/CI_CD_AUTOMATION.md) | Архитектура RASKOL Forge, Sentinel, Steward, Chronicle, Combat Lab и Watchtower |
| 📖 [`CHANGELOG.md`](CHANGELOG.md) | История версий (не переписывается задним числом) |
| ⚖️ [`LICENSE`](LICENSE) | RASKOL Proprietary License v2.0 |

</details>

<br/>

<p align="center"><img src="docs/assets/divider.svg" width="640" alt="⚜"/></p>

<p align="center">
  <i>Пусть огонь не гаснет, а короны не сходятся.</i><br/><br/>
  <sub>© 2026 hayferdahmer · RASKOL Proprietary License v2.0<br/>использование только на сервере «РАСКОЛ | ДВЕ КОРОНЫ»</sub>
</p>
