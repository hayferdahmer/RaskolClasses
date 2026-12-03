# Релизный контрольный список — RaskolClasses 1.16.0

**Статус:** кандидат подготовлен; live smoke test и отдельные разрешения на выпуск ещё не получены. Тег и публикация запрещены.  
**Основная база:** `main` SHA `21d713793adbbd15e6e223ba000542c4c339def2`.  
**Релизная ветка:** `release/1.16.0`.  
**Проверенный HEAD кандидата:** `b1141411a8ab0bf0511f1cdc12844a06dfd62650`.  
**PR:** [#110](https://github.com/hayferdahmer/RaskolClasses/pull/110) — Draft, open, не слит.  
**Платформа:** Paper 26.2 + Java 25.

## 1. Версия и метаданные

- [x] В `pom.xml` указана стабильная версия `1.16.0`, без `-SNAPSHOT`.
- [x] Maven `finalName` формирует `raskol-classes-1.16.0.jar`.
- [x] `plugin.yml` использует `${project.version}`; Maven resource filtering включён для этого файла.
- [x] Build подтвердил внутри JAR `plugin.yml: version: 1.16.0`.
- [x] Проверены release artifact metadata и отсутствие `SNAPSHOT` в packaged version.
- [x] Maven verify: 877 тестов, 0 failures, 0 errors, 0 skipped.

## 2. Changelog и документация

- [x] Изменения 1.16.0 отделены от `Unreleased`.
- [x] Объём релиза согласован с release train: Class Lock live-validation — 1.16.1; Soul Tome replace и Equipment — 1.16.4.
- [x] README, DEVELOPMENT_STATUS, ROADMAP и RUNBOOK синхронизированы с фактическим состоянием кандидата.
- [x] Документировано, что `main` остаётся на `1.16.0-SNAPSHOT`.
- [x] Ссылки changelog для 1.16.0 подготовлены; release notes extraction использует раздел `[1.16.0]`.
- [x] Устаревшие формулировки о невыполненном signing-verification и ещё не созданной release branch удалены.

## 3. CI на release candidate

Все результаты ниже относятся к одному HEAD SHA `b1141411a8ab0bf0511f1cdc12844a06dfd62650`:

- [x] RASKOL Forge — Build & Test (Java 25), Quality Gate, Paper 26.2 Watchtower. Run `47060018470`.
- [x] RASKOL Arena — Combat CI Guard. Run `47060018537`.
- [x] RASKOL Sentinel — RIPS Security. Run `47060018382`.
- [x] RASKOL Archivist — Storage Integrity. Run `47060018427`.
- [x] Нет красных обязательных jobs на проверенном кандидате.

Chronicle Live Badges запускается на push в `main`, а не на PR release branch; он не считается PR gate. Все пять post-merge контуров прошли на main SHA `21d713793adbbd15e6e223ba000542c4c339def2`.

## 4. RIPS signing и runtime

- [x] Ручной RASKOL Forge verification run на ветке `release/1.16.0`: run `47060595081`.
- [x] RIPS Official Signing Check: job `144101040884`, PASS.
- [x] Подписанный OFFICIAL verification artifact сформирован и загружен: `raskol-classes-1.16.0-official-verification`, artifact ID `15698525535`.
- [x] SHA-256 подписанного JAR зафиксирован:

  `376bf659401c7bfc3c7a6da884f7fd4b3806a9ddb5bbd5e569c9643a3e253d95`

- [ ] Передать временный OFFICIAL JAR владельцу сервера для smoke test на Paper 26.2 + Java 25.
- [ ] Проверить стартовый RIPS `VERIFIED` и последующий runtime переход `RUNNING → VERIFIED`.
- [ ] Зафиксировать серверный run/log, commit SHA и SHA-256 установленного JAR.

## 5. Публикация

- [ ] Провести финальное ревью после live smoke test.
- [ ] Получить отдельное разрешение владельца на перевод PR #110 в Ready.
- [ ] Получить отдельное разрешение владельца на merge релизного PR.
- [ ] Получить отдельное разрешение владельца на создание тега `v1.16.0`.
- [ ] Только после всех gates и соответствующих разрешений запускать tag-triggered Signed Release Publication и проверять GitHub Release assets.

**Нельзя:** создавать тег, публиковать GitHub Release, переводить PR в Ready, сливать PR или выдавать verification artifact за опубликованный Release asset без соответствующих проверок и отдельных разрешений.

## 7. Дополнительный gate: live-дефекты кандидата (PR #111)

PR [#111](https://github.com/hayferdahmer/RaskolClasses/pull/111) направлен в `release/1.16.0` и остаётся Draft. Он исправляет дефекты, обнаруженные на подписанном кандидате, поэтому прежний smoke test не закрывает эту новую серию проверок.

- [ ] Damage Indicators: Path A, Path B, DoT, отражение, proc и pet event matrix проверена тестами и ревью.
- [ ] Один применённый hit создаёт один индикатор; cancelled/zero/suppressed carrier не создаёт индикатор.
- [ ] Массовый бой: глобальный/per-target budget, одна cleanup-задача, отсутствие утечек и stale TextDisplay подтверждены нагрузочным прогоном.
- [ ] Spec2: все mutation entry points проверяют текущий класс и выбранную main specialization; GUI и прямые service вызовы покрыты регрессиями.
- [ ] HUD: idle keepalive, transient notification restore, mode transition, reload и quit/disable lifecycle проверены.
- [ ] Forge Build & Test + Quality Gate, Arena, Sentinel, Archivist и Paper 26.2 Watchtower — PASS на одном SHA PR #111.
- [ ] После PASS CI и отдельного разрешения владельца PR #111 интегрирован в `release/1.16.0`.
- [ ] На обновлённой `release/1.16.0` вручную запущен Forge `workflow_dispatch`; RIPS Official Signing Check сформировал новый подписанный verification candidate. На feature branch PR #111 этот job намеренно пропускается политикой подписи.
- [ ] Владелец сервера провёл повторный smoke test нового подписанного кандидата на Paper 26.2 + Java 25.

До закрытия этих пунктов PR #110 не переводить в Ready, PR #111 не переводить в Ready и не сливать. Тег, GitHub Release и production JAR не создавать.
