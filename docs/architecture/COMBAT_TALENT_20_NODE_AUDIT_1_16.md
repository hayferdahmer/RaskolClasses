# Аудит 20 отключённых талантов — актуальный main 1.16.x

**Текущий main на момент актуализации:** `d3fa4598fb0bcfba0773f6e0ba62747f721436b1`  
**Кодовый срез аудита:** `c00fc2401e769b5df5fb0d1ec12c6f4024574022` (PR #121 изменил только Markdown; Java-код, к которому относится аудит, остался без изменений)  
**Платформа:** Paper 26.2 / Java 25  
**Статус:** source audit; не является спецификацией баланса или разрешением на включение узлов.

## Правило чтения аудита

Разделяем четыре уровня доказательства:

1. **Declaration** — эффект и значения объявлены в дереве талантов.
2. **Aggregation** — `Spec2Service` сохраняет значение в агрегате.
3. **Consumer** — production-код читает именно этот ключ и применяет его к соответствующему игровому событию.
4. **Runtime evidence** — интеграционный тест подтверждает поведение на Paper 26.2.

Агрегация не доказывает применение. Неизвестные специальные типы могут сохраняться в общем proc-агрегате, но это не создаёт обработчик. Исторический handler в несмерженной ветке также не считается consumer текущего `main`.

## Матрица 20 узлов

| # | Узел | Декларация / ключ | Состояние consumer в main |
|---:|---|---|---|
| 1 | `as_seal_fate` | `proc_combo_point` | Значение агрегируется; отдельного Combo Point resource, накопления, cap и consumers Rogue-способностей нет. |
| 2 | `bm_wild_bond` | `proc_pet_copy` | Значение агрегируется; обработчика копирования урона питомцем нет. Старый handler из Combat Lab не входит в main. |
| 3 | `bm_bestial_discipline` | `pet_attack_speed_pct` | Значение агрегируется; текущий PetService не имеет talent attack scheduler. Скорость движения не является скоростью атаки. |
| 4 | `bm_ferocious_inspiration` | `proc_group_buff` | Значение агрегируется; нет подтверждённого group/ally resolver и обработчика группового баффа. |
| 5 | `bm_cobra_reflexes` | `pet_dodge_pct` | Значение агрегируется; отдельного входящего pet-damage dodge consumer нет. |
| 6 | `bm_spirit_bond` | `proc_pet_heal` | Значение агрегируется; нет обработчика лечения питомца от фактически восстановленного HP владельца. |
| 7 | `bm_go_for_the_throat` | `proc_pet_crit_bonus` | Значение агрегируется; отдельного pet critical consumer нет. |
| 8 | `bm_primal_fury` | `pet_phys_dmg_pct` | Ключ агрегируется, но текущий `PetService` читает `petDmgPercent()` (ключ `pet_dmg_pct`), а не этот talent key. Talent consumer не подтверждён. |
| 9 | `bm_frenzy` | `proc_pet_frenzy` | Значение агрегируется; нет frenzy state и attack cadence consumer. |
| 10 | `bm_pack_leader` | `pet_crit_pct` | Значение агрегируется; отдельного pet critical consumer нет. |
| 11 | `mm_eagle_eye` | `crit_ranged_pct` | Значение агрегируется; отдельного ranged critical consumer нет. |
| 12 | `mm_sniper_training` | `crit_ranged_pct` | Использует тот же ranged-crit контракт; consumer в main не подтверждён. |
| 13 | `mm_piercing_shots` | `kit_pen_phys` | Агрегация есть; ability-scoped penetration для `aimed_shot` в актуальном main не подтверждён. |
| 14 | `mm_rapid_fire` | `kit_extra_arrows` | Значение агрегируется; consumer количества projectiles способности не подтверждён. |
| 15 | `sv_trap_mastery` | `trap_dmg_pct` | Значение агрегируется; production trap damage consumer не подтверждён. |
| 16 | `sv_resourcefulness` | `cd_trap_pct` | Значение агрегируется; универсального TrapCooldown consumer нет. Нельзя считать неизвестный proc-ключ применённым cooldown-модификатором. |
| 17 | `ol_dual_wield_specialization` | `offhand_dmg_pct` | Значение агрегируется; надёжная main-hand/offhand атрибуция в боевом pipeline не подтверждена. |
| 18 | `fury_unstoppable_force` | `kit_extra_hits` | Значение агрегируется; consumer последовательности дополнительных ударов `rampage` не подтверждён. |
| 19 | `guard_spell_ward` | `kit_resist_magic` | Значение агрегируется; ability-scoped magic resistance consumer для `balder_skin` не подтверждён. |
| 20 | `su_master_of_subtlety` | `kit_attr_agi` | Значение агрегируется; consumer бонуса ловкости для `shadow_dance` не подтверждён. |

## Проверенные границы

- `Spec2Service` агрегирует декларации, но общий fallback в proc aggregate не является runtime consumer.
- `ProcService` обслуживает конкретные зарегистрированные proc ID; наличие произвольного ID в агрегате не регистрирует новый proc.
- `AbstractKit` применяет только явно поддержанные общие kit-бонусы; это не доказывает поддержку любого ability-specific ключа.
- Текущий `PetService` обслуживает summon, pet state, базовые характеристики, follow/TTL, targeting и ownership. Talent handlers из исторической Combat Lab ветки в нём отсутствуют.
- `petDmgPercent()` и talent key `pet_phys_dmg_pct` — разные контракты; не считать их взаимозаменяемыми.

## Исторические реализации

Ветка `feat/v1.16-combat-lab-abilities-talents` содержала отдельные pet handlers и некоторые talent consumers. Они не входят в проверяемый mainline snapshot и рассматриваются только как источник для будущей адресной адаптации. В частности, старый PetService реализовывал handlers с проблемами MONITOR side effects, heal semantics и слишком широкого dodge scope; см. [COMBAT_PET_HANDLER_AUDIT_1_16.md](COMBAT_PET_HANDLER_AUDIT_1_16.md).

Старые документы с предложенными коэффициентами, длительностями и caps не являются утверждёнными значениями. Отличающиеся от текущих деклараций гипотезы нельзя переносить в код или считать balance decision.

## Статус и условия пересмотра

Все 20 узлов остаются **DISABLED** в конфигурации. Для каждого узла перед включением необходимы:

- явно определённый production consumer для конкретного ключа;
- контракт единиц, рангов, caps, источника и порядка применения;
- защита от повторного применения и рекурсии;
- unit tests для чистой математики;
- интеграционные тесты на соответствующем production event/API;
- Paper 26.2 Watchtower coverage;
- отдельное утверждение любых изменений баланса.

Этот документ фиксирует наличие/отсутствие runtime wiring, а не предлагает новые формулы. Никакие игровые коэффициенты, caps или значения деклараций этим аудитом не меняются.

