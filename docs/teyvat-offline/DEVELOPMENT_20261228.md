# Development log / Geliştirme günlüğü — 2026-12-28

**Status:** source-level verified, no client playtest. **Durum:** kaynak kodu ve otomatik test doğrulaması; oyun içi doğrulama yok.

Baseline: propanisen/Grasscutter v7.3.0-15, `d39e7352260b8962eec408096401da895a0aa840`, GPL-3.0.
Cloud Linux only. 20 GB disk capacity, ~17 GB free after compiling; 9.7 GiB RAM. No game client, unauthorized resource pack, user PC, internet quota or paid compute used. JDK 21.0.13.1 and Gradle 9.9.3 checksum-verified. Main branch untouched. All code contributions remain separable; no upstream PR submitted.

## Evidence / Kanıt

- First targeted run (four production defects still present): 42 executed, 36 pass, 6 fail. New persistence tests and migrated protocol tests already applied at this step.
- After four corrections: 48/48 targeted tests passed (six additional pre-existing regression cases included).
- Combined CI using upstream exclusions `integration,pending73`: 2,191 tests, **2,185 passed, zero failures, six skipped**. Real client, full resource pack and game-server Mongo integration are not part of this Java result.
- Prior all-non-integration 244 failures: all 47 classes tagged `pending73`. 22 historical failures addressed on separate verified branches (9 daily + 13 protocol). Remaining 222 not claimed fixed.
- Independently verified integration candidate code: [community/integration-candidate-20261228](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/community/integration-candidate-20261228), commit `2097a0039f31e2f6c64310bd68b6cc60242dc4d3`. All 15 changed source/test blob hashes matched the cloud test checkout. No custom F2P config or private saves included.

## Independent branches / Bağımsız deney dalları

| Area / Alan | Branch / Dal | Result / Sonuç |
|---|---|---|
| Fallback spawn | [fallback-spawn-reservation](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/community/fallback-spawn-reservation) | Dead fallback reservation remained after block unload, red 0/1 → green 1/1. Ölü yaratık rezervasyonu bölgeden çıkınca temizleniyor. |
| Investigation timer | [investigation-timer-atomic](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/community/investigation-timer-atomic) | Atomic JSON replacement, 3/3 new tests. Cooldown interval unchanged / süre değişmedi. |
| Daily task | [daily-stale-notify](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/community/daily-stale-notify) | Yesterday's finished count was sent after failed generation; 8/9 → 9/9. Eski görev durumu kayıt silmeden artık gönderilmiyor. |
| Story report | [story-walk-evidence](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/community/story-walk-evidence) | 0/2 → 2/2 report tests: separate forced/skipped outcomes. Yapay ilerleme başarı sayılmaz. |
| Story opening | [story-chapter-boundary](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/community/story-chapter-boundary) | 5/7 → 7/7 Java tests; respect declared chapter opening. Yanlış başlangıç tahmini engellendi. |
| Columbina | [columbina-team-state](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/community/columbina-team-state) | 2/4 → 4/4 predicate tests: explicit zero beats stale avatar value. Sıfırlanan Lunar Dew/alan durumu eski değerle canlandırılmıyor. |
| Legacy debt | [legacy-test-debt-audit](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/community/legacy-test-debt-audit) | Classified 244 historical failures; 222 unresolved. |
| Protocol tests | [port-four-protocol-tests-73](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/community/port-four-protocol-tests-73) | 18/18 current tests, 13 former failures addressed. |
| Save security | [experiment/save-safety](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/experiment/save-safety) | 18/18 unit/CLI, 1/1 real two-disposable-MongoDB round trip: 2 DB, 4 collections, 5 synthetic documents, exact BSON/index/options checks. Bozuk arşiv ve dolu hedef reddedildi; gerçek save yok. |
| Setup | [linux-mint-offline-install](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/docs/linux-mint-offline-install) | EN/TR dependency sizes, pinned incremental upgrades and offline checks. Actual installation untested. |
| F2P settings | [f2p-baseline](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/community/f2p-baseline) | Existing separate opt-in private gameplay profile, 7/7 Python tests. Not an upstream gameplay fix. |

## Prioritized TODO / Öncelikli TODO

| Priority | EN | TR | Verification gate |
|---|---|---|---|
| P0 | Acquire legitimate 7.3.0 client; verify exact version, client files, local disk and authorized resource availability. | Yarın geçerli istemci, sürüm, boş disk ve izinli kaynakları doğrula. | No unauthorized client/resource redistribution. |
| P0 | Stage isolated server/database and restore a verified test backup; bind services to loopback. | Ayrı sunucu/veritabanı, doğrulanmış test yedeği, yalnız loopback. | No writes to original save; clean offline start. |
| P0 | Measure simultaneous game and server RAM; begin with conservative Java heap. | 8 GB cihazda eşzamanlı RAM ölçümü, küçük heap ile başla. | No OOM, no uncontrolled swap/thermal strain. |
| P1 | Verify fallback grid enter/leave/re-enter and actual normal enemy drop/respawn. | Normal düşman, bölge geçişi ve ödül; boş/çift spawn. | Real client test + reproduction evidence. |
| P1 | Verify 12h investigation timer across restart, boss flower lifecycle and re-entry. | Elit bekleme, boss ödül çiçeği ve yeniden giriş. | Existing rule only, official timing still unknown. |
| P1 | Verify daily reset, city selection, incomplete board, bonus and pending payout. | Gün/şehir, eksik görev, bonus ve bir kez ödeme. | Real client, date boundaries and relog. |
| P1 | Play Mondstadt → Liyue → Inazuma naturally; record blockers, never skip as success. | Hikâyeyi doğal oynayıp mekanik engelleri kaydet. | Authorized resources + exact quest ID and repro. |
| P1 | Columbina E/Q, Lunar reactions, dew and end-of-field state. | Columbina yetenek/reaksiyon, tüketim/bitme. | Compare observed behavior; no guessed protocol magic. |
| P2 | Re-triage 222 old failures from case-level logs; port only evidence-backed expectations. | 222 eski vakayı hata mesajıyla ayır, yalnız kanıtlı portlar. | No weakened assertions. |
| P2 | Prepare minimal upstream-ready patch descriptions per branch with English reproduction. | Küçük katkılar için İngilizce yeniden üretme adımı. | Explicit user authorization before external PR. |

Save test used MongoDB 7.0.24, Database Tools 100.12.2 and PyMongo 4.13.2. MongoDB 8 could not start in this cloud because of missing sysfs; this is an environment limit, not proof that Mint or real game saves are compatible with MongoDB 7. Real game-schema and cross-version restore remain pending.

The full Story Walk needs authorized game resources and MongoDB; no actual automated story traversal has been run here. Source-level findings are not complete world coverage. The first deployment remains gated on the user's local client and legitimate resources.

Tam Story Walk izinli kaynaklar ve MongoDB gerektiriyor; bu ortamda gerçek hikâye yürüyüşü yapılmadı. Kaynak kodu düzeltmesi tüm dünyanın çalıştığını kanıtlamaz.
