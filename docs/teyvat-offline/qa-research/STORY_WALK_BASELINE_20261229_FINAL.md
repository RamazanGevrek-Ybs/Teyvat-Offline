# First full discovery Story Walk baseline / İlk tam keşif koşusu — 29 Dec 2026

## Türkçe
**Koşu tamamlandı; doğal oynanış tamamlanmadı.** Başlangıç prologue, 15:07–15:37 TRT, JUnit 1/1 (1,810.548 saniye; exit 0). Mevcut sabit 7.3.0 kaynak ve Stage4 üzerine, bağımsız sentetik Mongo. Journal denetimi: BLOCKED_OR_SKIPPED (denetçi exit 2, beklenen). 
| Metrik | Sayı |
|---|---:|
| Kaydedilen alt görev durumları FINISHED | 5967 |
| Simüle edilen done | 5841 |
| Zorla tamamlanan forced | 50 |
| Oynanamaz/atlanan unplayable | 76 |
| Seeded | 0 |
| Başlamış ana görev dokümanı | 833 |
| Bitti işaretli ana görev | 745 |
| Bekleyen alt görev | 75 |
| Komutla bile bitirilemeyen (bekleyenlerin alt kümesi) | 2 |
| Companion raporlanan action error | 0 |
| Bu koşudaki gerçek istemci kanıtı | 0 |

43 trial-avatar fixture exception log occurrences: reported action error count does not catch these asynchronous exceptions. No journal/state discrepancy; exact run directory contains both outputs but original schema has no embedded mutual binding. Current readback gives SHA256 JSON `ef84e02873fd3568ab8bbb3e62f0648eff8108c1d80bc614f68bf4c17c17d74e`, text `e962e80585cc098f3bf64e8fbe5b9a7a50b1a10c3d6239e73df58ae0b1dc6d5d`. No raw narrative or assets exported.

**Snapshot:** isolated copy of the stopped Mongo physical directory, loopback port 27032. Read-back 10 collections; exactly 5,967 ordered IDs + provenance and AR41 match JSON. Archive SHA256 `c3f18733fb90e04ba4d85f7c6eb74dff9528894ff1c39648b5e6555d52e2d7d9`, gzip integrity and mongorestore dry-run passed. First check failed due to extended BSON integer shape (not snapshot corruption); corrected parser and repeated successfully. Actual restored player login and quest replay remain unverified. Original Columbina backup SHA256 rechecked OK; no change to live or natural account. Laptop available memory 4.1 GiB after test, Tctl 45°C. No game client launched.

Next: preserve original journal and snapshot; classify main-story chapters with explicit source mapping (not guesses from numeric IDs), prioritize earliest Mondstadt blocker, integrate immutable snapshots and strict fixture provenance, target focused replay and comparable before/after. [Weather candidate](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/6f3092b666aca5ca4d6a860f59e5f260a637fdbb) 13/15→15/15 real JUnit, not yet integrated into this baseline.

## English
Discovery finished, not natural gameplay completion: 5,841 simulated done, 50 forced, 76 unplayable, 0 seeded; 75 waiting, including two unfinishable even by command. 833 main-state maps, 745 reported finished. Baseline JUnit 1/1 and journal accounting consistent, yet BLOCKED_OR_SKIPPED. 43 asynchronous trial-avatar fixture errors were not captured by the companion error count. No actual client verified by this walk. Physical-copy snapshot metadata and full ordered journal match, archive hash/gzip/dry-run passed, actual replay pending. Separate original game saves untouched. Region coverage is not yet known; no completion percentage inferred. Prior source/real client verification is reported separately.

### Technical blocker IDs (no narrative)
Waiting: 42102, 49102, 101906, 400007, 1010005, 1020006, 1100507, 1104105, 1110002, 1202912, 1202913, 1202914, 1202915, 1203601, 1204515, 2101103, 2101502, 2102402, 7010407, 7066502, 7102015, 7104413, 7104603, 7105521, 7106412, 7108801, 7165401, 7165405, 7165406, 7165409, 7165412, 7180448, 7180602, 7211225, 7212101, 7212201, 7212504, 7212813, 7214103, 7214503, 7216513, 7217801, 7267203, 7280116, 7302402, 7305320, 7307724, 7307727, 7319302, 7327001, 7329901, 7330401, 7350303, 7400801, 7407208, 7412101, 7413401, 7413501, 7413602, 7414906, 7416425, 7416430, 7467001, 7500501, 7501909, 7710243, 7714203, 7715304, 7715305, 7716024, 7716025, 7716030, 7720404, 7765103, 7765805
Unfinishable: 42102, 49102

## Actual archive restore / Gerçek arşiv geri yükleme
16:11 TRT: archived snapshot restored into a new unique synthetic namespace in the physical-copy Mongo instance. No drop/overwrite. Fresh dump of restored collections compared to original by exact sorted BSON extended-JSON documents: **10/10 collections, 7,994/7,994 documents identical**, exit 0. Original snapshot and production saves untouched. This establishes data-level restore, not Player.onLoad or natural progression. / Yalnız yeni sentetik ad alanında 10 koleksiyon ve 7.994 belge birebir eşleşti. Gerçek oyun tekrar giriş testi değildir.
