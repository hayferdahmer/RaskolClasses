<!-- © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE. -->
<!-- SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0 -->

# Специализации и Damage Indicators — архитектурный контракт 1.16.0

**Дата:** 2026-12-03  
**Платформа:** Paper 26.2 + Java 25  
**Статус:** контракт принят; реализация проходит повторную проверку после live smoke test.

## 1. Специализации Spec 2.0

### 1.1. Основная специализация и просмотр дерева

- У персонажа сохраняется одна основная специализация (`mainSpec`).
- У класса есть три дерева талантов.
- Все три дерева всегда доступны для просмотра в GUI.
- Переключение просматриваемого дерева — временное состояние интерфейса (`VIEW_SPEC`), оно не вызывает `chooseMain`, не меняет `mainSpec` и не переключает активную специализацию.
- GUI обязан показывать уже сохранённые ранги во вторичных деревьях, даже если покупка новых рангов пока закрыта.

### 1.2. Условие прокачки вторичных деревьев

Основное дерево доступно для покупки по обычным правилам дерева и общего бюджета очков.

Вторичное дерево можно прокачивать только после того, как в основном дереве куплен хотя бы один ранг узла:
- `Spec2Node.isUltimate() == true`;
- узел не находится в `disabledSet()`;
- сохранённый ранг этого узла достигает `maxRank`.

Открытие шестого ряда, наличие свободных очков или старые ранги вторичного дерева не заменяют покупку ультимативного узла.

Правило централизовано в `Spec2ClassState.canPurchaseTree(...)` и `Spec2Service.mutationAllowed(...)`. Его обязаны соблюдать `purchase` и `applyBuild`. GUI показывает причину блокировки, но окончательное решение всегда принимает сервис.

### 1.3. Сброс рангов

- `resetNode` и `resetTree` разрешены для любого дерева текущего класса. Блокировка покупки не блокирует возврат ранее вложенных очков.
- Полный сброс (`resetAllTrees`) очищает ранги всех деревьев текущего класса одной операцией.
- Перед очисткой рассчитывается стоимость по прежней формуле: `respec-base-cost + respec-per-level × spentGlobal`.
- Ранги очищаются только после успешной оплаты. Batch-операция `CharacterProfileStorage.clearSpecializationRanks` валидирует все ключи до изменения состояния, очищает их под одной блокировкой и помечает профиль dirty один раз.
- `mainSpec` сохраняется. Общий бюджет 46 очков и формулы талантов не меняются.
- При закрытии доступа к вторичным деревьям уже купленные ранги не удаляются автоматически: они остаются видимыми и могут быть сброшены.

## 2. Damage Indicators

### 2.1. Источник данных

Индикатор получает только фактически применённый урон после production attribution:
- Path A: финальный ненулевой урон на MONITOR;
- Path B: итоговый defensive-pool delta после завершения `DamageAttribution`;
- DoT: отдельный атрибутированный путь `CombatService.applyDotDamage`.

Перед применением урона сохраняются координаты попадания и UUID цели. Это позволяет создать индикатор даже если lethal-hit немедленно убивает или удаляет цель.

### 2.2. Отображение

- Используется Paper `TextDisplay`; обязательная зависимость от DecentHolograms не добавляется.
- Display создаётся независимо от цели и не добавляется ей в passengers.
- Текст содержит только числовое значение. Цвет определяется школой урона.
- Не выводятся значки, звёзды, мечи, критические маркеры, суффиксы и подписи.
- Малый положительный урон, округляющийся до нуля при одном десятичном знаке, отображается как `0.1`, чтобы сохранить numeric-only формат.
- Число плавно перемещается вверх через Paper teleport interpolation. Teleport запускается на следующем тике общей lifecycle-задачей, чтобы клиент успел получить исходную позицию display.
- Одна общая задача обслуживает все активные отображения; отдельная scheduler task на каждый hit запрещена.
- Лимиты: не более 256 активных отображений глобально и 6 на одну цель; длительность и лимиты остаются конфигурируемыми.

### 2.3. Границы ответственности

Damage Indicators — только presentation. Они не меняют damage profile, формулы, mitigation, caps, crit, passive percentages, absorption или burst settlement. Сбой визуального отображения не должен влиять на уже применённый урон.

### 2.4. Визуальные ориентиры

Визуальное направление сверяется с World of Warcraft аддонами:
- [Mik's Scrolling Battle Text (MSBT)](https://www.curseforge.com/wow/addons/mik-scrolling-battle-text)
- [NiceDamage](https://www.wowinterface.com/downloads/info27010-2.2.1-release.html)
- [Nameplate Scrolling Combat Text](https://www.curseforge.com/wow/addons/nameplatesct)

Это только референсы поведения и визуальной подачи. RaskolClasses не зависит от этих аддонов и не переносит их код или ресурсы. Для первой реализации обязательны читаемое цветное число, плавное движение вверх и отсутствие декоративных символов.

## 3. Проверки

- `Spec2ClassStateTest`: вторичная покупка закрыта до полного изучения доступной ульты и открывается после неё.
- `Spec2ClassStateTest`: disabled ultimate не открывает вторичные деревья.
- `Spec2ClassStateTest` и `Spec2ServiceTest`: unit-проверки чистой policy-функции — основное дерево доступно, вторичные закрыты до полного ранга доступной ульты; неизвестное дерево/несовместимый класс отклоняются. Это не end-to-end вызов Bukkit-методов `purchase`/`applyBuild`.
- `SpecsTabTest` и `TalentsTabTest`: проверяют список трёх деревьев и разделение временного выбора просмотра от `mainSpec`; это тесты GUI helper seams, не полный inventory click simulation.
- `CharacterProfileStorageTest`: проверяет атомарную очистку нескольких деревьев, сохранение `mainSpec`, запись/reload и независимость рангов остальных деревьев при очистке одного дерева.
- Отдельный Bukkit service integration test для реальных методов `resetTree`, `resetAllTrees`, `resetNode`, `purchase` и `applyBuild` в этом PR не заявляется; соответствующие сервисные пути проверены по исходнику и через policy/storage unit tests, но остаются возможным усилением покрытия.
- `DamageIndicatorServiceTest`: проверяет eligibility, цвет школ и числовой формат; Paper runtime подтверждает фактический display lifecycle.
- Paper 26.2 Watchtower: `LETHAL_ABILITY_DAMAGE_INDICATOR_PASS` подтверждает появление и независимый lifecycle TextDisplay после lethal ability hit.

## 4. Авторитетные источники Paper API

- [Paper 26.2 — Display Javadoc](https://jd.papermc.io/paper/26.2/org/bukkit/entity/Display.html): `setTeleportDuration` и интерполяция перемещения Display.
- [Paper 26.2 — TextDisplay Javadoc](https://jd.papermc.io/paper/26.2/org/bukkit/entity/TextDisplay.html): Adventure Component, background, billboard и свойства текстового display.
- [Paper — Display entities guide](https://docs.papermc.io/paper/dev/display-entities/): создание и управление display entities.

