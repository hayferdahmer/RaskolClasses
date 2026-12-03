<!-- © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE. -->
<!-- SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0 -->

# Исследование Paper 26.2: TextDisplay для боевых чисел

**Дата проверки:** 2026-12-03  
**Версия API:** Paper 26.2  
**Назначение:** выбрать поддерживаемый Paper API для плавающих чисел урона без внешнего hologram-плагина.

## Источники первого уровня

1. [Paper 26.2 — Display Javadoc](https://jd.papermc.io/paper/26.2/org/bukkit/entity/Display.html)
2. [Paper 26.2 — TextDisplay Javadoc](https://jd.papermc.io/paper/26.2/org/bukkit/entity/TextDisplay.html)
3. [Paper — Display entities guide](https://docs.papermc.io/paper/dev/display-entities/)

Это официальная документация Paper API, а не сторонние туториалы или форумы.

## Подтверждённые возможности API

- `TextDisplay` — штатная display entity Paper/Bukkit для отображения Adventure `Component`.
- Display поддерживает billboard, видимость сквозь блоки, тень и управление фоном текста.
- Базовый `Display` предоставляет `setTeleportDuration(int)`. Значение задаёт длительность интерполяции teleport в тиках; API ограничивает диапазон 0–59.
- `TextDisplay` можно создать в мире через `World.spawn(Location, TextDisplay.class, Consumer)`.
- Перемещение через `Entity.teleport(Location)` при заданном teleport duration может быть использовано для плавного движения числа вверх.

## Принятое применение в RaskolClasses

1. До нанесения урона production path сохраняет `Location` и UUID цели.
2. После получения фактически применённого урона создаётся независимый `TextDisplay` в сохранённой точке попадания.
3. Display не добавляется в passengers цели: его срок жизни не зависит от того, пережила ли цель lethal-hit.
4. Spawn выполняется в текущем тике; teleport к верхней точке запускается общей lifecycle-задачей на следующем тике. Это оставляет клиенту отдельный spawn state и позволяет увидеть интерполяцию.
5. Используется одна общая задача, которая обслуживает активные отображения и завершает их lifecycle. Per-hit scheduler task не создаётся.
6. Содержимое — только числовой текст; цвет выбирается по школе урона. Никаких иконок, критических символов или подписей.

## Ограничения

- Paper API отвечает за рендеринг display, но не определяет, какой урон считать применённым. Это остаётся ответственностью `DamageAttribution`, Path A MONITOR и `CombatService`.
- Нельзя использовать `TextDisplay` как источник истины о величине урона.
- Нельзя привязывать отображение к пассажирскому lifecycle цели, если индикатор должен переживать её смерть.
- Лимиты и очистка обязательны: в RaskolClasses сохраняются caps 256 активных display глобально и 6 на цель.
- QA должен отдельно проверять lethal-hit, numeric-only text и независимость display от удалённой цели на Paper 26.2.

## Вывод

Paper 26.2 предоставляет достаточный штатный API для реализации плавающих чисел урона. Внешняя зависимость DecentHolograms не нужна. Реализация остаётся presentation-only и не меняет боевые расчёты.

