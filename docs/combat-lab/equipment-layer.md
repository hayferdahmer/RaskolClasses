# Combat Lab — Equipment Lab и Weapon Cadence

**Текущий main на момент актуализации:** `d3fa4598fb0bcfba0773f6e0ba62747f721436b1`  
**Кодовый срез реализации:** `c00fc2401e769b5df5fb0d1ec12c6f4024574022` (PR #121 изменил только Markdown; Java-реализация Combat Lab не менялась)  
**Платформа:** Paper 26.2 / Java 25  
**Назначение:** ограниченный headless профиль экипировки и автоатак, не полный production combat simulator и не утверждённый балансный baseline.

## Реализованные компоненты

- `CombatLabEquipmentRunner` загружает production `items.yml` через `ItemConfigLoader.loadHeadless` и строит сценарии по production `ItemRegistry`.
- `CombatLabEquipmentSnapshot` выбирает доступные предметы с учётом класса, специализации, уровня, слота и редкости; использует production eligibility, `AffixRoller`, `ItemStatAggregator` и `SetBonusService`.
- Affix rolls детерминированы seed, включая стабильный seed-компонент от item ID.
- Snapshot агрегирует базовые характеристики и affix rolls; `ATTACK_DAMAGE` учитывается только для MAIN_HAND. Искусственного масштабирования характеристик предметов по уровню персонажа нет.
- `CombatLabDuelEngine.duelEquipped` разрешает автоатаки в собственной детерминированной модели, используя combatant snapshots, `CombatMath`, attack type, критические множители, WeaponMastery, avoidance, resistance, regen и caps.
- `WeaponCadence` задаёт headless cadence profiles; `PaperWeaponCadenceResolver` сверяет выбранные reference materials с Paper 26.2.
- Unit/parity tests проверяют snapshot и отдельные production-derived расчёты. Они не превращают duel engine в реальный Bukkit/Paper event pipeline.

## Матрица Equipment Lab

- 18 специализаций.
- Все направленные пары различных специализаций: 18 × 17 = 306 пар.
- Уровни: 1, 15, 30, 45, 60.
- Итого 1 530 сценариев.
- Минимум 1 200 дуэлей на сценарий.
- Редкость loadout фиксирована: **EPIC**.
- На уровнях 1 и 15 экипировка отсутствует.
- На уровнях 30, 45 и 60 каждый участник получает пять предметных слотов и ожидаемый specialization set; validator проверяет состав предметов, набор и соответствие класса.

Выбор предмета для каждого слота проходит production eligibility-фильтр по классу/специализации/уровню. Среди доступных кандидатов применяется детерминированный порядок: точное совпадение специализации, WeaponMastery для MAIN_HAND, более высокий item level, затем стабильный item ID.

Equipment report schema **1.2** фиксирует source commit, seed, число итераций, время генерации, число загруженных item definitions, 18 специализаций, EPIC rarity, scenario IDs, item IDs, active sets, weapon type, attack type, mastery multiplier, attack interval, cadence model и метрики. Для каждого сценария валидируются отсутствие invariant violations и точный sample count.

## Weapon Cadence

- Для melee используется reference attack speed по материалу и модель бонуса скорости из агрегированных equipment stats.
- В текущем reference map заданы: IRON_SWORD 1.6, IRON_AXE 0.9, MACE 0.6, TRIDENT 1.1 и BLAZE_ROD 4.0 атак/с.
- Bow моделируется как полностью натянутая атака: 20 ticks / 1 секунда. Это статический профиль, а не проверка projectile travel или hit chance.
- Crossbow моделируется как reload без Quick Charge: 25 ticks / 1,25 секунды.
- В Equipment Lab при отсутствии MAIN_HAND используется unarmed cadence 0,25 секунды — 4 атаки/с. Это применяется в сценариях уровней 1 и 15.
- Отдельный `CombatLabRunner` (unarmed probe) использует свой фиксированный attack interval 0,8 секунды. Эти два unarmed профиля намеренно различаются; их результаты нельзя считать одним scenario set.

`PaperWeaponCadenceResolver` проверяет пять reference materials, сравнивая Paper PLAYER base ATTACK_SPEED и HAND attribute modifiers с reference map. Watchtower на Paper 26.2 подтвердил `PAPER_WEAPON_CADENCE_PASS materials=5`. Этот маркер доказывает только совпадение пяти проверенных material contracts; он не проверяет Bow/Crossbow timing и не запускает статистические дуэли.

## Что именно моделирует duel engine

Внутри ограниченной модели учитываются:

- физический и магический тип автоатаки;
- attack damage, weapon/spell power и настроенные базовые коэффициенты;
- melee/spell critical chance и соответствующий critical multiplier;
- WeaponMastery для физического экипированного оружия;
- dodge + parry для физических атак (не для магических в текущем resolver);
- physical/magic resistance и configured PvP resistance cap;
- health regeneration между событиями;
- configured single-hit damage cap;
- детерминированный порядок атак при совпадении cadence и ограничение длительности дуэли 60 секундами.

Это собственная пошаговая модель. Она не вызывает реальные `EntityDamageEvent`/listeners и не воспроизводит все стадии production damage pipeline, сторонние плагины или реальные сущности Paper.

## Ограничения профиля

Не моделируются:

- active abilities и их cooldown/cost/targeting;
- все 20 отключённых talents и proc handlers;
- pet handlers, pet AI и pet damage;
- DoT, CC и полная resource economy;
- burst reservations/settlement, все production caps и сторонние listeners в полном event ordering;
- Bow partial draw, Quick Charge, projectile travel, hit probability, ammunition и movement;
- range, line of sight, positioning, arena geometry и реальные Paper entity interactions;
- полноценная PvE матрица.

Метрики Equipment Lab: win rate, median TTK, mean DPS, mean HPS, critical rate и avoidance rate. Они описывают только перечисленные сценарии и эту модель; это не метрики полного production combat и не подтверждение live PvP balance.

## CI и runtime evidence

Combat CI Guard проверяет JSON Schema definitions, Python validators, comparator tests, pending-baseline contract и combat diff audit. Он **не запускает** `CombatLabRunner` или `CombatLabEquipmentRunner`, не генерирует их свежие отчёты и не выполняет statistical comparison этих отчётов.

Paper cadence check запускается отдельно в Watchtower и проверяет пять reference materials. Успешный Combat CI Guard подтверждает корректность contract tooling/diff audit, а успешный cadence marker — только указанные Paper material references. Ни то ни другое не является выполнением полной статистической симуляции.

Следовательно, Equipment Lab сейчас является воспроизводимым диагностическим профилем для ограниченного набора auto-attack/equipment сценариев, а не утверждённым baseline и не заменой production integration tests.
