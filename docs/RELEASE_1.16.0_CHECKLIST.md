# Релизный контрольный список — RaskolClasses 1.16.0

**Актуальный срез:** 2026-12-06  
**Платформа:** Paper 26.2 + Java 25  
**main:** `8f9ccfa16da1a5b3db0f8f055d4a9b9d752c2381`  
**release/1.16.0:** `76d49881b300b9c628c497dd4cfb11fa3934d561`  
**PR #110:** [Draft, open](https://github.com/hayferdahmer/RaskolClasses/pull/110), base `main`, head `release/1.16.0`, GitHub `mergeable=true`.  
**PR #112:** [Merged](https://github.com/hayferdahmer/RaskolClasses/pull/112) в `release/1.16.0`, merge commit `8e687e4a4ebf7feabcc9460591ed990b5666d78b`.  
**PR #114:** [Merged](https://github.com/hayferdahmer/RaskolClasses/pull/114) в `main`; workflow fixes перенесены в release merge commit `76d49881`.

## 1. Исправления live smoke test

- [x] Все три дерева специализаций видимы; просмотр вторичного дерева не меняет `mainSpec`.
- [x] Покупка талантов и применение билдов во вторичных деревьях закрыты до полного изучения доступной ульты основной специализации.
- [x] Существующие вторичные ранги остаются видимыми; отдельное дерево/узел можно сбросить.
- [x] Полный сброс очищает ранги всех деревьев одной storage batch-операцией и сохраняет `mainSpec`.
- [x] Damage Indicators для Path A, Path B и DoT используют независимый numeric-only Paper TextDisplay; lethal-hit lifecycle покрыт Watchtower probe.
- [x] Standard HUD ранее подтверждён владельцем как PASS; в PR #112 его логика не менялась.
- [x] Боевые формулы, коэффициенты, caps и баланс в этих исправлениях не менялись.

## 2. CI на актуальном PR HEAD

Проверяемый SHA: `76d49881b300b9c628c497dd4cfb11fa3934d561`.

| Контур | Run | Результат |
|---|---:|---|
| Forge — Build & Test (Java 25) | 47620558735 | PASS |
| Forge — Quality Gate (Spotless + SpotBugs) | 47620558735 | PASS |
| Forge — Paper 26.2 Watchtower | 47620558735 | PASS |
| Arena — Combat CI Guard | 47620558702 | PASS |
| Sentinel — Integrity & Tamper Audit | 47620558746 | PASS |
| Archivist — Storage Integrity Tests (Java 25) | 47620558715 | PASS |
| RIPS Official Signing Check на PR event | 47620558735 | SKIPPED штатно |
| Signed Release Publication | 47620558735 | SKIPPED штатно |

Предыдущий signing verification:
- Forge #4744, attempt 2, на SHA `8e687e4a4ebf7feabcc9460591ed990b5666d78b`.
- Artifact: `raskol-classes-1.16.0-official-verification`, ID `15880832667`.
- ZIP SHA-256: `c417296e460a2b5ad8074fcb92de1f003415b4afc69604191cf811e8b20e12f2`.
- JAR SHA-256: `eb0f5c208da37948998ca0895f8ee9521deb2109ab7e093d3aa8fd4732619a31`.
- Подпись Ed25519 действительна; 639 manifest entries проверены; `build.type=OFFICIAL`; version `1.16.0`.

Этот артефакт относится к предыдущему candidate SHA `8e687e4`. Он остаётся подтверждением подписи и содержимого того кандидата, но не заменяет signing run для текущего SHA `76d49881`.

## 3. Оставшиеся gates

- [ ] Запустить RIPS Official Signing Check на текущем `release/1.16.0` HEAD `76d49881` и получить новый verification artifact.
- [ ] Проверить подпись, manifest и SHA-256 нового JAR.
- [ ] Провести повторный live smoke test владельца на Paper 26.2 + Java 25 именно с новым JAR.
- [ ] Завершить финальное ревью diff PR #110 (45 изменённых файлов после синхронизации с main).
- [ ] Проверить фактические GitHub Rulesets/branch protection для `main` и `release/1.16.0`: API подтвердил `main protected=false` и enforcement required checks выключен; repository-level rulesets и защита release branch пока не подтверждены.
- [ ] После закрытия gates отдельно решить перевод PR #110 в Ready и его merge.

## 4. Публикация и запреты

- [ ] Тег `v1.16.0` — только по отдельному разрешению.
- [ ] GitHub Release и Signed Release Publication — только после закрытия gates и отдельного разрешения.
- [ ] Production JAR и серверный deploy — только по отдельному разрешению.

PR #110 остаётся Draft. Никакого публичного тега, GitHub Release или production deployment не выполнялось. RaskolNPC не затрагивался.
