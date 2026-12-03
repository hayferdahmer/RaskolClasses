# Релизный контрольный список — RaskolClasses 1.16.0

**Актуальный статус:** release candidate подготовлен на ветке `release/1.16.0`; live smoke test не выполнялся. PR #110 остаётся Draft. Тег и публикация запрещены.  
**Основная ветка:** `main` · SHA `21d713793adbbd15e6e223ba000542c4c339def2`.  
**Релизная ветка:** `release/1.16.0` · HEAD `ae52c59297f755d045c6e3b768c65857b8d01153`.  
**PR #111:** слит в release branch этим merge commit.  
**PR #110:** Draft, open, не слит; head — release SHA, base — main SHA.  
**Платформа:** Paper 26.2 + Java 25.

## 1. Версия и метаданные

- [x] Кандидат использует стабильную версию `1.16.0`, без `-SNAPSHOT`.
- [x] Forge Build & Test на release SHA завершился PASS.
- [x] Packaged artifact и release version metadata проверены.
- [x] Quality Gate (Spotless + SpotBugs) завершился PASS.

## 2. Интеграция исправлений PR #111

- [x] PR #111 интегрирован в `release/1.16.0`.
- [x] Итоговый merge commit: `ae52c59297f755d045c6e3b768c65857b8d01153`.
- [x] PR #110 по-прежнему Draft; `main` не менялся.

## 3. CI на release candidate

Все статусы ниже относятся к одному release SHA `ae52c59297f755d045c6e3b768c65857b8d01153`.

- [x] Forge Build & Test + Quality Gate — run #4723, ID `47131769743`, attempt 2.
- [x] Paper 26.2 Watchtower — job `144346289611` в run #4723, PASS.
- [x] Arena Combat CI Guard — run #300, ID `47131903079`, PASS; база сравнения — main SHA `21d713793adbbd15e6e223ba000542c4c339def2`.
- [ ] Sentinel — RIPS Security — post-merge run на release SHA не подтверждён.
- [ ] Archivist — Storage Integrity — post-merge run на release SHA не подтверждён.

Watchtower attempt 1 завершился из-за HTTP 429 от Maven Central, а не из-за ошибки исходного кода. Повторная попытка прошла все шаги: сборка временного combat QA plugin, установка protocol client, запуск Paper и проверка включения плагина. Итог — PASS.

Отменённый Arena run #299 не учитывается; успешный run — #300.

## 4. RIPS signing verification — артефакт создан автоматически

В рамках повторного выполнения Forge #4723 job RIPS Official Signing Check неожиданно выполнился автоматически. Отдельного согласования владельца на создание нового JAR до этого не было. Факт фиксируется прозрачно; это не разрешение на передачу, установку или публикацию.

- [x] RIPS Official Signing Check — job `144347570700`, PASS.
- [x] Actions artifact: `raskol-classes-1.16.0-official-verification`.
- [x] Artifact ID: `15739915738`; размер 1,469,741 bytes.
- [x] SHA-256 подписанного JAR: `0c7a942dc89bb9ee2a3b278fe03a54444b6ad5038f8a4179bc9363dd30e679ba`.
- [x] Artifact URL: https://github.com/hayferdahmer/RaskolClasses/actions/runs/47131769743/artifacts/15739915738
- [x] GitHub Release не создавался; Signed Release Publication пропущен.
- [ ] Получить отдельное решение владельца о дальнейшем обращении с уже созданным verification artifact.
- [ ] Не передавать и не устанавливать этот JAR на сервер до отдельного решения и завершения остальных gates.

## 5. Live smoke test

- [ ] Владелец сервера проводит тест на Paper 26.2 + Java 25.
- [ ] Проверить стартовый RIPS `VERIFIED` и runtime-переход `RUNNING → VERIFIED`.
- [ ] Сохранить серверный лог и сверить SHA-256 установленного JAR.

Live smoke test не выполнялся. CI Watchtower — изолированная автоматическая среда и не заменяет проверку на сервере владельца.

## 6. Публикация

- [ ] Завершить Sentinel и Archivist на точном release SHA.
- [ ] Провести финальное ревью после live smoke test.
- [ ] Получить отдельное разрешение на перевод PR #110 в Ready.
- [ ] Получить отдельное разрешение на merge PR #110.
- [ ] Получить отдельное разрешение на создание тега `v1.16.0`.
- [ ] Только после закрытия всех gates и отдельных разрешений запускать tag-triggered Signed Release Publication.

**Запрещено до отдельных разрешений:** менять `main`, переводить PR #110 в Ready, сливать PR #110, создавать тег, GitHub Release или публиковать production JAR. Серверный deploy не выполнять.
