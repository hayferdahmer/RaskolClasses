# Combat Lab — Equipment Lab и Weapon Cadence

**Срез:** `main` на `c00fc2401e769b5df5fb0d1ec12c6f4024574022`  
**Платформа:** Paper 26.2 / Java 25  
**Назначение:** ограниченный headless профиль экипировки и автоатак, не утверждённый балансный baseline.

## Реализованные компоненты

- `CombatLabEquipmentSnapshot` строит immutable equipment snapshot из production `ItemRegistry`.
- `CombatLabEquipmentRunner` загружает production `items.yml` через headless loader, использует production item definitions, eligibility, affix roller и set bonus services.
- `CombatLabDuelEngine` выполняет ограниченную модель equipment-aware auto-attack дуэлей.
- `WeaponCadence` и `PaperWeaponCadenceResolver` описывают/проверяют cadence оружия.
- `CombatLabEquipmentRunnerTest`, snapshot parity tests и cadence tests проверяют контракты модели.

## Матрица Equipment Lab

- 18 специализаций.
- Все направленные пары различных специализаций.
- Уровни: 1, 15, 30, 45, 60.
- Итого 1 530 сценариев.
- Минимум 1 200 дуэлей на сценарий.
- На уровнях 30/45/60 проверяются пять предметных слотов и соответствующий specialization set; уровни 1/15 намеренно остаются без экипировки.
- Equipment report schema 1.2 фиксирует специализации, item IDs, active sets, weapon family, attack type, mastery multiplier и cadence model.

Выбор loadout детерминирован по классу, специализации, уровню, rarity, slot, специализационному приоритету, WeaponMastery, item level и стабильному item ID. Snapshot использует фактические item stats без искусственного масштабирования характеристик под уровень персонажа.

## Weapon Cadence

- Для melee используется committed material attack-speed reference и агрегированная модель equipment attack-speed modifier.
- Bow моделируется как полный critical charge: 20 ticks / 1 секунда.
- Crossbow моделируется как unenchanted reload: 25 ticks / 1,25 секунды.
- Unarmed reference: 4 полных атаки в секунду.
- `PaperWeaponCadenceResolver` проверяет фактические Paper base attributes и HAND modifiers для настроенных melee materials.
- Watchtower на Paper 26.2 подтвердил `PAPER_WEAPON_CADENCE_PASS materials=5`. Это runtime QA доказательство для проверенных материалов, не доказательство полного PvP-баланса.

## Ограничения профиля

Equipment Lab моделирует только physical/magic auto-attacks и WeaponMastery в рамках собственной headless duel model. Он не моделирует полный production event pipeline.

Не входят:
- active abilities;
- все 20 отключённых talents;
- pet handlers и pet AI;
- DoT, CC и полная resource economy;
- burst reservations/caps и сторонние listeners;
- bow partial draw, Quick Charge, projectile travel, hit probability, ammunition и movement;
- полноценная PvE матрица.

Следовательно, отчёт Equipment Lab — калибровочный/диагностический артефакт, а не утверждённый live balance baseline.

## CI и runtime evidence

Combat CI Guard проверяет JSON schemas, Python validators, comparator tests и pending-baseline contract. Он **не запускает** `CombatLabRunner` или `CombatLabEquipmentRunner` и не выполняет statistical comparison их свежих отчётов. Paper cadence check запускается отдельно в Watchtower.

Зелёный Combat CI Guard поэтому подтверждает корректность contract tooling и diff audit, но не факт выполнения полной статистической симуляции.
