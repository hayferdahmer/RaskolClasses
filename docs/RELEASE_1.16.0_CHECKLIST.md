# Релизный контрольный список — RaskolClasses 1.16.0

**Статус:** <badge> </badge> RELEASED · 2026-12-06  
**Платформа:** Paper 26.2 + Java 25  
**main:** `a6e309d3e77c64968d83f16b8213e95525edb32f`  
**PR #110:** [Merged](https://github.com/hayferdahmer/RaskolClasses/pull/110)  
**Tag:** [v1.16.0](https://github.com/hayferdahmer/RaskolClasses/releases/tag/v1.16.0) — target `a6e309d3e77c64968d83f16b8213e95525edb32f`

## 1. Live smoke test и исправления

- [x] Владелец подтвердил smoke test подписанного OFFICIAL verification JAR на Paper 26.2 + Java 25.
- [x] Исправления специализаций и Damage Indicators из PR #112 вошли в release branch и затем в main через PR #110.
- [x] Standard HUD ранее подтверждён владельцем как PASS; отдельная логика keepalive не менялась.
- [x] Боевые формулы, коэффициенты, caps и баланс в этих исправлениях не менялись.

Примечание: live smoke test владельца относится к verification JAR на release branch SHA `9ab1108f11a1d4f61e20ae24adc387f81bcf6b38`. Ассистент не подключался к production-серверу и не утверждает, что финальный release asset был там отдельно установлен.

## 2. Merge и tag

- [x] PR #110 объединён в `main`.
- [x] Merge commit: `a6e309d3e77c64968d83f16b8213e95525edb32f`.
- [x] Tag `v1.16.0` создан на том же commit.
- [x] GitHub Release опубликован; `draft=false`, `prerelease=false`.
- [x] Release asset `raskol-classes-1.16.0.jar` загружен из Signed Release Publication job.

## 3. CI на release commit

| Контур | Run | Результат |
|---|---:|---|
| Forge — Build & Test Java 25 | 47688208556 | PASS |
| Forge — Quality Gate (Spotless + SpotBugs) | 47688208556 | PASS |
| Forge — Paper 26.2 Watchtower | 47688208556 | PASS |
| Forge — Signed Release Publication | 47688208556 | PASS |
| Arena — Combat CI Guard | 47687170609 | PASS |
| Sentinel — Integrity & Tamper Audit | 47687170635 | PASS |
| Archivist — Storage Integrity | 47687170552 | PASS |
| Chronicle | 47687170537 | PASS |
| RIPS Official Signing Check отдельным job | 47688208556 | SKIPPED штатно на tag event; подпись выполнялась в Signed Release Publication |

Первичная ошибка Maven Central HTTP 429 была transient dependency-resolution failure; повторный запуск Forge завершился успешно. Не трактовать первый сбой как дефект исходников.

## 4. Официальный JAR и криптографическая проверка

- [x] Asset: `raskol-classes-1.16.0.jar`, 1,570,671 bytes.
- [x] SHA-256: `47139e55bbe452225351ad65e0f29a001c78c91b706a2ecc55b672d156c014ad`.
- [x] Build identity: product `RaskolClasses`, version `1.16.0`, build type `OFFICIAL`.
- [x] Build ID: `47688208556-1`; source commit `a6e309d3e77c64968d83f16b8213e95525edb32f`.
- [x] RIPS release signing policy: PASS.
- [x] Ed25519 signature valid; active public key fingerprint `274ed8b8a8c6dd094a1a42f44a32fe734203d85f101b39e68dd8ddb0cc485cfd`.
- [x] Все 639 manifest entries проверены: 0 missing, 0 size mismatch, 0 hash mismatch.
- [x] ZIP integrity, packaged plugin metadata и release digest проверены.
- [x] SHA-256 JAR совпадает с GitHub Release asset digest.

## 5. Итог

**1.16.0 закрыта и выпущена.** Все release gates, подтверждённые в этом документе, привязаны к фактическим run IDs, commit и опубликованному asset. Старые verification artifacts из candidate runs не заменяют финальный JAR.

Следующий рабочий этап — **1.16.1 Class System & Class Book**. Production deployment остаётся операцией владельца сервера и не выполнялся ассистентом.

RaskolNPC не затрагивался.
