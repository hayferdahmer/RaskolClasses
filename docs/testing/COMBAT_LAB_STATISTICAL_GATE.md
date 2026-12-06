# Combat Lab Statistical Gate — RaskolClasses 1.16

## Назначение и текущая граница

Общий statistical gate предназначен для сравнения воспроизводимых PvP/PvE-сценариев с утверждённым baseline. Он дополняет, но не заменяет Java unit tests, Combat CI Guard, Spotless, SpotBugs и Paper Runtime Smoke.

В `main` присутствуют два ограниченных Java CLI runner. Они генерируют **два отдельных формата probe-отчётов**, не общий statistical report:

- `CombatLabRunner` — unarmed physical auto-attack probe по шести классам, пяти уровням (1/15/30/45/60) и всем направленным парам разных классов: 150 сценариев. Минимум 1 200 дуэлей на сценарий. Без предметов, active abilities, talents, procs, pets, CC, resource spending и school effects. Использует фиксированный интервал автоатаки 0,8 секунды.
- `CombatLabEquipmentRunner` — equipment-aware auto-attack профиль: 18 специализаций, 306 направленных пар, пять уровней, 1 530 сценариев, минимум 1 200 дуэлей на сценарий. Использует production `items.yml`/ItemRegistry, EPIC loadouts, affix roller и set bonuses. На уровнях 1/15 экипировки нет; для unarmed участника этот профиль использует cadence 0,25 секунды (4 атаки/с), а не 0,8 секунды из отдельного unarmed probe.

Оба runner используют production-derived snapshots и ограниченный `CombatLabDuelEngine`. Это не полный production combat event pipeline и не полная модель PvP/PvE. Probe report schema 1.0 и equipment report schema 1.2 имеют отдельные validators. Они **не являются входом** общего comparator `compare_reports.py` и автоматически в общий формат не преобразуются.

Текущие runner-отчёты содержат win rate, TTK, DPS, HPS, critical и avoidance metrics. Общий comparator требует также `proc_rate`, `pet_damage_share` и `resource_waste_pct`; текущие runner эти показатели не моделируют и не генерируют. Поэтому их отчёты нельзя просто передать общему comparator или трактовать как покрытие этих метрик.

**Важно:** наличие CLI runner в main не означает, что он выполняется в CI. Текущий `.github/workflows/combat-ci.yml` проверяет schema definitions, Python validators, comparator tests, pending-baseline contract и diff auditor, но не запускает Java runners, не генерирует свежие отчёты и не сравнивает их. Paper 26.2 cadence runtime QA выполняется отдельно через Watchtower и не запускает duel simulation.

## Контракт общего statistical report

JSON Schema: `tools/combat-lab/schemas/combat-lab-report.schema.json`.

Обязательные метаданные:
- версия схемы и симулятора;
- идентификатор набора сценариев;
- SHA исходного commit;
- начальный seed и число итераций;
- время генерации;
- полный набор сценариев, ожидаемый baseline.

Обязательные метрики общего отчёта:
- win rate с 95% доверительным интервалом;
- медиана TTK;
- средний DPS и HPS;
- фактическая частота proc;
- доля урона питомца;
- доля потерянного ресурса;
- список нарушенных игровых инвариантов.

Все долевые метрики нормированы в диапазоне 0..1. Для каждой метрики отчёт обязан содержать CI95 и метод расчёта:
- `win_rate`, `proc_rate`: Wilson interval;
- `pet_damage_share`, `resource_waste_pct`, TTK, DPS и HPS: bootstrap percentile interval.

CI95 должен содержать точечную оценку и целиком помещаться в допустимый диапазон отклонения от baseline. Если интервал выходит за границу допуска, результат не считается доказанно стабильным и gate завершается ошибкой. Для каждого сценария требуется не менее 1 200 прогонов. Не допускаются NaN, Infinity, отрицательные значения, неполная матрица сценариев или несовместимые версии симулятора.

## Начальные пороги сравнения

Пороги — стартовые guardrails для обнаружения крупных регрессий, а не утверждённый live-баланс:

| Метрика | Допустимое отклонение от baseline |
| --- | ---: |
| Win rate | 5 процентных пунктов |
| Proc rate | 3 процентных пункта |
| Pet damage share | 5 процентных пунктов |
| Resource waste | 5 процентных пунктов |
| Median TTK | 10% |
| Mean DPS | 10% |
| Mean HPS | 10% |

Любое нарушение инварианта — FAIL независимо от среднего значения. Пороги уточняются по дисперсии и мощности выборки, а не расширяются ради зелёного CI.

## Правила baseline

1. Baseline нельзя генерировать из синтетических fixtures или вручную придумывать.
2. Утверждённый baseline содержит точный набор scenario ID, версию симулятора и source commit.
3. Изменение формулы или рангового коэффициента требует отдельного review baseline diff.
4. Нельзя обновлять baseline автоматически при падении gate.
5. Смена версии симулятора требует новой калибровки; отчёты разных версий напрямую не сравниваются.
6. Для каждого scenario CI должен проверять все предусмотренные итерации и seeds. Уменьшение выборки не должно скрывать регрессию.

Текущий `tools/combat-lab/baselines/v1.16.0.json` имеет статус **pending** и не содержит утверждённых игровых значений. Пока он pending, общий comparator намеренно блокирует сравнение.

## Статус интеграции

- [x] Общий report schema и comparator.
- [x] Версионированный baseline placeholder `v1.16.0.json` со статусом `pending`.
- [x] Comparator с проверкой полного набора сценариев, версии, выборки, CI и инвариантов.
- [x] Регрессионные тесты comparator.
- [x] Ограниченный unarmed Java CLI runner и отдельная probe schema/validator.
- [x] Ограниченный equipment-aware Java CLI runner и отдельная equipment schema/validator.
- [x] Paper 26.2 cadence runtime check в Watchtower; подтверждён маркер `PAPER_WEAPON_CADENCE_PASS materials=5`.
- [ ] Подключение Java CLI runners к CI с публикацией отчётов.
- [ ] Разработка явного adapter/contract mapping для ограниченных probe reports, если они будут использоваться общим comparator.
- [ ] Утверждённый baseline по полной PvP/PvE матрице.
- [ ] Обязательное statistical comparison в Combat CI Guard для combat-related PR.
- [ ] Расширенный nightly/manual профиль с тысячами прогонов.
- [ ] Полная production event-pipeline симуляция и отдельная интеграционная проверка способностей, талантов, питомцев, DoT, CC и ресурсов.

Команда общего comparator после утверждения baseline и подготовки отчёта именно по общему schema contract:

```bash
python3 tools/combat-lab/compare_reports.py \
  --baseline tools/combat-lab/baselines/v1.16.0.json \
  --report target/combat-lab/report.json
```

Проверка структуры текущего baseline:

```bash
python3 tools/combat-lab/compare_reports.py \
  --baseline tools/combat-lab/baselines/v1.16.0.json \
  --validate-only
```

## Безопасность интерпретации

- PASS общего comparator означает только отсутствие регрессий в сценариях и метриках, которые реально покрыты и представлены в общем отчёте.
- PASS unarmed probe не доказывает поведение экипировки, active abilities, talents, pets или PvE.
- PASS Equipment Lab не доказывает полный production event ordering, сторонние listeners или live PvP balance.
- PASS Paper cadence check подтверждает только пять проверенных Paper 26.2 material reference contracts.
- Pending baseline означает, что статистическое сравнение ещё не может быть принято как balance gate.
- Runtime Smoke, headless probe reports и общие statistical reports — разные виды доказательств; отсутствие одного не превращается в PASS другого.
