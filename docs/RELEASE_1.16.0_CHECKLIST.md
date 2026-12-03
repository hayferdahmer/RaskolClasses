# Релизный контрольный список — RaskolClasses 1.16.0

**Статус:** подготовка кандидата; тег и публикация запрещены до отдельного подтверждения.  
**Основная база:** `main` SHA `21d713793adbbd15e6e223ba000542c4c339def2`.  
**Релизная ветка:** `release/1.16.0`.  
**Платформа:** Paper 26.2 + Java 25.

## 1. Версия и метаданные

- [x] В `pom.xml` указана стабильная версия `1.16.0`, без `-SNAPSHOT`.
- [x] Maven `finalName` формирует `raskol-classes-1.16.0.jar`.
- [x] `plugin.yml` использует `${project.version}`; Maven resource filtering включён для этого файла.
- [ ] Build должен подтвердить, что внутри JAR находится `plugin.yml: version: 1.16.0`.
- [ ] Проверить, что в артефакте нет `SNAPSHOT`, development identity или незаполненных placeholders.

## 2. Changelog и документация

- [x] Изменения 1.16.0 отделены от `Unreleased`.
- [x] Объём релиза согласован с release train: Class Lock live-validation — 1.16.1; Soul Tome replace и Equipment — 1.16.4.
- [x] Обновлены `DEVELOPMENT_STATUS.md`, `ROADMAP.md` и `RUNBOOK.md`.
- [x] Документировано, что `main` остаётся на `1.16.0-SNAPSHOT`.
- [ ] Проверить ссылки, release notes extraction и отсутствие устаревших утверждений.

## 3. CI на release candidate

Все PR проверки должны относиться к одному и тому же точному HEAD SHA:

- [ ] RASKOL Forge — Build & Test (Java 25), Quality Gate, Paper 26.2 Watchtower.
- [ ] RASKOL Arena — Combat CI Guard.
- [ ] RASKOL Sentinel — RIPS Security.
- [ ] RASKOL Archivist — Storage Integrity и migration tests.
- [ ] Нет красных, пропущенных по ошибке или относящихся к другому SHA обязательных jobs.

Chronicle Live Badges запускается на push в `main`, а не на PR release branch; он не считается PR gate. Все пять post-merge контуров уже прошли на main SHA `21d713793adbbd15e6e223ba000542c4c339def2`.

## 4. RIPS signing и runtime

- [ ] После успешного PR CI вручную запустить RASKOL Forge → Run workflow на ветке `release/1.16.0`.
- [ ] Подтвердить RIPS release signing policy и получить отдельный OFFICIAL verification artifact.
- [ ] Передать временный OFFICIAL JAR владельцу сервера для smoke test на Paper 26.2 + Java 25.
- [ ] Проверить стартовый RIPS `VERIFIED` и последующий runtime переход `RUNNING → VERIFIED`.
- [ ] Зафиксировать run ID, commit SHA, SHA-256 JAR и итоговый вывод проверки.

## 5. Публикация

- [ ] Провести финальное ревью кандидата и проверить официальный артефакт.
- [ ] Получить отдельное разрешение владельца на merge релизного PR.
- [ ] Получить отдельное разрешение владельца на создание тега `v1.16.0`.
- [ ] Только после этого запускать tag-triggered Signed Release Publication и проверять GitHub Release assets.

**Нельзя:** создавать тег, публиковать GitHub Release, сливать PR или выдавать DEVELOPMENT artifact за OFFICIAL до выполнения соответствующих gates и отдельного разрешения.
