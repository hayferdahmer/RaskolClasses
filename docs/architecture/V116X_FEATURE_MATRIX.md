# RaskolClasses 1.16.x — матрица функций и архитектурных зависимостей

**Срез:** 2026-12-05  
**Статус:** согласованный план; не свидетельство реализации.  
**Связанные документы:** [ROADMAP](../ROADMAP.md), [DECISIONS](../DECISIONS.md), [CI/CD Automation](../CI_CD_AUTOMATION.md).

## 1. Прогрессия, класс и специализации

| Возможность | Текущее основание | План/критерий |
|---|---|---|
| Уровни 1–60, XP, PvE progression | Базовая система уже присутствует | 1.16.0 release regression; не реализовывать повторно |
| AuraSkills separation | AuraSkills не является источником XP/level | Проверить остаточные зависимости/compatibility при release audit |
| Class Lock | Базовая реализация LuckPerms group | 1.16.1 live validation, ambiguity, class change, fail-closed |
| Spec 2.0 | Частичная интеграция; PR #112 в release branch | 1.16.1/1.16.2 полный lifecycle, save/load, primary/secondary gates |
| 20 disabled talent nodes | Не считать реализованными | 1.16.2: effect handler + requirements + server validation + tests для каждого узла |
| Build apply/respec | Есть отдельные существующие пути; integration coverage требует аудита | 1.16.2: preview, validation, atomic apply/rollback, reset tests |

## 2. Class Book и описания

| Возможность | Целевое поведение | Патч |
|---|---|---|
| Специализации | Главный раздел; выбор spec открывает её talent tree; все specs видны, но вторичная прокачка может быть заблокирована | 1.16.1 |
| Reset UX | Сброс spec находится в контексте spec; нет кнопки полного сброса всех деревьев; reset узла — контекстный | 1.16.1 |
| Class/passives | Отдельный ясный раздел с пассивами и актуальными эффектами | 1.16.1–1.16.3 |
| Gear/sets | Просмотр экипировки, характеристик, порогов и активных бонусов | 1.16.6 |
| Ability descriptions | Full Class Book / short hotbar из единого источника | 1.16.3 |
| Values | Итоговые значения текущего персонажа; без раскрытия базовых формул/коэффициентов | 1.16.3 |
| Talent ranks/requirements | Текущий+следующий ранг; причины недоступности; полный requirement progress и визуальные зависимости | 1.16.3 |
| Talent preview/links | Полный preview изменений; двусторонние talent↔ability links | 1.16.2–1.16.3 |
| Combat presentation | Cooldown, resource cost, target/range/area, final duration, school, CC, protection, healing, buffs/debuffs | 1.16.3 |

## 3. Боевые механики

| Возможность | Целевое поведение | Патч |
|---|---|---|
| Black Mass | При Warlock HP ≤50%: +20% damage всех способностей и −20% incoming damage; старые 6.66% lifesteal/reflect заменить | 1.16.4 |
| Black Mass correctness | Path A, Path B, DoT, reflect, absorption, cancellation, nested events, attribution и порог HP | 1.16.4 |
| Damage school | Текстовая школа + единый цветовой код; цвет не заменяет текст | 1.16.3/1.16.5 |
| Calculated vs applied damage | Различать потенциально рассчитанный урон и фактически применённый/capped урон | 1.16.5 |
| Damage Indicators | Paper TextDisplay, кастомизация без второго combat renderer | 1.16.5 |
| 60-minute statistics | Одна canonical attribution stream, bounded retention, cleanup, aggregation | 1.16.5 |
| DecentHolograms | Необязательный adapter для статистических holograms; не зависимость для floating numbers | 1.16.5 |

## 4. Экипировка

- Проверить все слоты, item requirements, class/spec restrictions, attributes и источники модификаторов.
- Реализовать/проверить 18 специализационных комплектов и их пороги.
- Пересчёт должен корректно реагировать на equip/unequip/swap/death/reload, если эти события поддерживаются.
- Class Book показывает активные бонусы, недостающие части и требования.
- Не дублировать attribute aggregation и не менять баланс комплектов без отдельного утверждения.

**Патч:** 1.16.6.

## 5. RaskolClasses Plus

- Публичное имя: RaskolClasses Plus; существующие внутренние IDs мигрировать только при необходимости.
- Единый server-side entitlement service.
- Права Plus не смешиваются с moderation/admin/game permissions.
- Damage Indicator customization и публикация билдов — Plus-gated согласно решениям.
- Сохранить expiry, renewal, gift, grant/revoke, activity/audit behavior и обратную совместимость подписки.

**Патч:** 1.16.7; отдельные Plus-gated возможности могут подключаться в 1.16.5 через общий entitlement API, не создавая второй gate.

## 6. Personal build library

Доменные сущности: personal snapshot, automatic history, curated template. Требования:
- snapshots текущего персонажа и отдельный editor;
- full preview/comparison перед apply;
- server validation и atomic rollback;
- unlimited automatic history;
- named snapshots account-wide с персонажной привязкой;
- Plus quota только для named snapshots; после expiry существующие сохраняются;
- folders one-level, favorites, private notes, filters/sorting/search;
- full comparison любых классов без искусственной общей шкалы;
- внутренний versioned build schema для серверных snapshots и transfer payloads; не файловый JSON import/export;
- восстановление/передача через короткий серверный код или offer → accept/reject; перед применением — preview и server validation;
- provenance, immutable received snapshots, duplicate detection и privacy controls;
- длинные описания/заметки вводятся внутриигровым чатовым сценарием с лимитами, подтверждением и отменой; локальные файлы и системный clipboard не используются.

**Патч:** 1.16.7.

## 7. Public community

Отдельный bounded context от personal library:
- in-game public catalog;
- SQLite `plugins/RaskolClasses/community/community.db`;
- async repository layer, transactions, indexes, migrations, backup/restore;
- UUID author identity, nickname display-only;
- Plus publication permission; free public view/search/apply;
- moderation lifecycle с revisions и audit;
- likes/dislikes, flat comments, reports, sanctions;
- profiles, collections, notifications, stats, editorial picks, seasons, non-gameplay achievements;
- privacy, profile/content deletion и server-side validation входящих snapshots/publication drafts;
- каталог и управление публикациями реализуются постраничными inventory GUI, а длинные текстовые поля — ограниченным чатовым вводом;
- публикация создаётся внутриигровым редактором или на основе собственного server-side snapshot; файловая загрузка JSON не поддерживается;
- сайт, браузерный UI и внешнее приложение не являются частью продукта.

**Патч:** 1.16.8.

## 8. Arena и общая проверка

- Arena-01 workflow/contracts уже присутствуют в main.
- Production-backed deterministic runner и approved baseline ещё не считать готовыми.
- Не дублировать Forge Maven/quality или Watchtower Paper runtime.
- Не объявлять statistical PASS при pending baseline.
- Проверять 18 specs, PvE/PvP, storage migrations/recovery, shutdown/lifecycle, async callbacks, performance и Paper 26.2.

**Патч:** 1.16.9.

## 9. Дубли, которые запрещены

1. Второй renderer для combat numbers или второй damage event pipeline.
2. Независимые full/short descriptions с разными текстами/значениями.
3. Отдельные Plus checks в каждой кнопке вместо единого entitlement service.
4. Смешивание curated templates, personal snapshots и public publications.
5. Автоматическая миграция несовместимых билдов без подтверждённого mapping.
6. Копия production combat formulas в Arena.
7. Обязательная зависимость DecentHolograms для core plugin.
8. Глобальный full-tree reset UI, противоречащий принятому решению о контекстном reset.
9. Показ игроку базовых коэффициентов вместо итоговых значений.
10. Автоматическое изменение combat balance без отдельного разрешения.

## 10. Источники доказательств

Каждую функцию переводить в Implemented только после:
- source review на точном commit;
- unit tests для логики;
- service/integration tests для реального пути;
- runtime QA там, где затрагивается Bukkit/Paper lifecycle;
- migration/compatibility tests для данных;
- CI evidence на том же SHA;
- обновления roadmap/status/changelog.
