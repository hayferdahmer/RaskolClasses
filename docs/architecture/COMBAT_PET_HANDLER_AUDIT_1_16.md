# Аудит исторических Pet handlers — Combat Lab 1.16.x

**Текущий main на момент актуализации:** `d3fa4598fb0bcfba0773f6e0ba62747f721436b1`  
**Кодовый срез аудита:** `c00fc2401e769b5df5fb0d1ec12c6f4024574022` (PR #121 изменил только Markdown; Java-код, к которому относится аудит, остался без изменений)  
**Исторический источник:** `feat/v1.16-combat-lab-abilities-talents`  
**Платформа:** Paper 26.2 / Java 25  
**Статус:** read-only source audit. Никакие handlers не перенесены.

## Вывод

Старые pet talent handlers не входят в текущий `main`. Актуальный `PetService` реализует pet lifecycle, summon/despawn, базовые характеристики, buffs, TTL, follow, orphan cleanup, ownership/friendly-fire и targeting. Он не содержит старых talent handlers `onPetDamage`, `onPetIncomingDamage`, `onOwnerDamageCopy` или `onOwnerRegainHealth`.

Поэтому выводы ниже относятся к историческому коду ветки и не должны трактоваться как описание активного production поведения.

## 1. Wild Bond — nested damage из MONITOR

Старый `onOwnerDamageCopy`:
- слушает `EntityDamageByEntityEvent` на `MONITOR`;
- читает `event.getFinalDamage()`;
- рассчитывает 10% копируемого урона;
- вызывает `target.damage(copiedDamage, pet)` внутри обработчика;
- включает `SUPPRESS_PET_TALENTS` вокруг вложенного вызова.

Риски:
1. `MONITOR` предназначен для наблюдения, а не для создания нового damage event.
2. ThreadLocal suppresses только handlers, которые явно проверяют тот же флаг. В старом коде `onPetIncomingDamage` его не проверяет.
3. Вложенное событие всё равно проходит сторонние listeners и независимые proc handlers.
4. Прямой вложенный `target.damage()` не открывает дочерний `DamageAttribution` scope. Stage 4 characterization показал, что такой урон может войти в delta родительского frame.
5. Нельзя гарантировать exactly-once settlement, burst accounting и proc attribution только локальным ThreadLocal.

**Решение:** старый handler не переносить. Будущий контракт должен определить безопасную точку dispatch вне MONITOR, явную attribution scope для отдельного удара, suppression policy и exactly-once правила для исходного hit.

## 2. Spirit Bond — requested heal против actual heal

Старый `onOwnerRegainHealth`:
- слушает `EntityRegainHealthEvent` на `MONITOR`;
- при proc берёт `event.getAmount()`;
- лечит питомца на 50% этой величины.

Риски:
- `event.getAmount()` не доказывает фактически восстановленное здоровье владельца;
- overheal и max-health clamp могут сделать фактическое лечение меньше запрошенного;
- обработчики могут изменить/отменить исходное событие;
- pet heal выполняется как side effect из MONITOR;
- нет exactly-once контракта для вложенных/составных healing paths.

**Решение:** не переносить. Сначала определить подтверждённую величину actual owner heal и безопасный post-application dispatch. Не подменять actual heal requested amount.

## 3. Cobra Reflexes — слишком широкий dodge scope

Старый `onPetIncomingDamage` принимает общий `EntityDamageEvent`, а не только прямые hostile hits.

Потенциально затрагиваются melee/projectile, environmental damage, fall/fire/lava, периодический урон и другие причины. Обработчик не проверяет `SUPPRESS_PET_TALENTS`, поэтому nested Wild Bond hit также может пройти через dodge. Проверка только `ignoreCancelled = true` не ограничивает тип источника.

**Решение:** не переносить до определения источников, которые считаются уклоняемыми, и явной политики для projectile/AoE/DoT/environmental damage. Нужен один roll на одну допустимую исходную атаку.

## 4. Pet outgoing damage и critical

Старый `onPetDamage` на LOW:
- распознаёт pet по PDC owner key;
- проверяет владельца, цель и `CombatService.canHit`;
- использует `petDmgPercent` плюс `pet_phys_dmg_pct`;
- делает pet crit roll и потенциально запускает Frenzy;
- меняет `event.setDamage()`.

Риски/границы:
- работает через `EntityDamageByEntityEvent`, но не доказывает покрытие всех типов атак всех pet archetypes;
- damage modifier применяется на event path, а базовый damage вычисляется отдельно — необходимы тесты на отсутствие двойного scaling;
- нужно подтвердить порядок относительно global caps, mitigation, damage attribution и внешних listeners;
- pet critical и frenzy требуют интеграционного теста реального Paper hit, а не только проверки чистой математики.

**Решение:** не переносить без проверки каждого архетипа, damage source и итогового pipeline.

## 5. Managed attack cadence

Старый `startAttackTask()` запускал задачу каждый тик. Она проверяла pet/owner/target, мир, расстояние, line of sight и `canHit`, вычисляла интервал и вызывала `pet.attack(target)`. При RuntimeException cadence отключался для питомца и оставлялась ванильная атака.

Положительная сторона: attack speed моделируется интервалом ударов, а не `MOVEMENT_SPEED`.

Открытые риски:
- `nextAttackTick` обновляется до результата атаки; отменённый другим listener hit всё равно расходует интервал;
- нужно подтвердить поведение `Mob.attack(target)` для wolf/demon/shadowfiend на Paper 26.2;
- необходимы тесты смены цели, недоступной/выгруженной сущности, смены мира, despawn, смерти и выключения плагина;
- нужно проверить влияние на внешний AI и общую event/damage attribution цепочку.

**Решение:** scheduler — кандидат для отдельной адаптации, не готовый production handler.

## 6. Task lifecycle и несовместимость со старой схемой ownership

Историческая ветка добавляет:
- `PetTalentMath`;
- `startAttackTask()`;
- `CompositeTaskHandle`;
- старую версию `PaperPetTaskScheduler`, объединяющую lifecycle tick и attack task.

Текущий main уже имеет:
- `PetRuntimeOwner`;
- `PetRuntimeRegistration` / `PaperPetRuntimeRegistration`;
- `PetTaskScheduler`;
- `PaperPetTaskScheduler`;
- `TaskScope`;
- восемь сценариев в `PetRuntimeOwnerTest`.

Текущий scheduler регистрирует две задачи: lifecycle tick и orphan scan. Shutdown contract: сначала `despawnAll()`, затем отмена owned tasks, затем unregister listener. Старый `startAttackTask()` в main отсутствует.

Старый `CompositeTaskHandle` старается отменить все дочерние задачи и агрегировать ошибки; старый scheduler отменяет lifecycle task при ошибке создания attack task. Эти идеи полезны, но не должны создавать второй независимый owner или возвращать pet tasks в root `activeTasks`.

**Решение:** если cadence будет одобрен к реализации, расширять текущий `PetTaskScheduler` и Paper adapter, оставляя `PetRuntimeOwner` единственным lifecycle owner. Сохранить rollback и shutdown ordering.

## 7. Что доказывают старые тесты

`PetTalentMathTest` покрывает:
- sanitization/clamping шансов и процентов;
- conversion proc fraction → percent;
- cadence interval math;
- composition pet physical bonus и crit;
- базовый damage scaling;
- наличие ожидаемых talent declarations.

Это unit tests чистой математики и деклараций. Они не доказывают:
- корректность Paper event priority;
- отсутствие MONITOR side effects;
- actual heal semantics;
- допустимый dodge cause scope;
- exactly-once nested damage;
- работу scheduler с реальными сущностями;
- shutdown/cancellation в runtime.

## Матрица решений

| Область | Историческое состояние | Решение |
|---|---|---|
| Wild Bond recursion | Nested `damage()` из MONITOR, локальный ThreadLocal | Не переносить |
| Spirit Bond | `event.getAmount()`, не actual heal | Не переносить |
| Cobra Reflexes | Любой `EntityDamageEvent` | Не переносить до cause contract |
| Pet damage/crit | Event mutation на LOW | Требует полного pipeline audit |
| Frenzy | Состояние + scheduler cadence | Требует Paper runtime proof |
| Attack scheduler | Per-tick `Mob.attack` | Кандидат на адаптацию |
| Composite task handle | Multi-task cancellation с error aggregation | Идея пригодна, но ownership остаётся в main PetRuntimeOwner |
| PetTalentMath | Чистая математика | Можно использовать как источник тест-кейсов, не как доказательство runtime |

## Ограничения

- Не менять combat formulas, coefficients, caps, item stats или баланс.
- Не включать ни один из 20 талантов.
- Не переносить старые handlers в production.
- Не менять текущий `PetService` и lifecycle owner в рамках документационного PR.
- Любая будущая реализация — отдельный PR с unit tests, Paper 26.2 runtime matrix и Combat CI Guard.

