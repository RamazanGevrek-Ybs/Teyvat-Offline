# Scene handshake authority — experimental Stage5h / Sahne geçişi bildirimi koruması

## TR
Stage5g'nin son sahne bildirimi denetimi, önceki aşamalardaki gecikmiş bildirimleri engellemiyordu. Ayrı ve geçici test veritabanında gerçek sunucu işleyicileri, sahne 3 / nokta 579 → 1075, sadece görev 303103 başlangıcı ile test edildi. Gerçek istemci, kimlik doğrulaması ve doğal hikâye yürüyüşü değildir.

| Kontrol | Stage5g | Yeni aday |
| --- | --- | --- |
| Önceki geçerli token ile init | INIT (hatalı) | LOADING (reddedildi) |
| Geçerli init sonrası önceki token ile done | LOADED (hatalı) | INIT (reddedildi) |
| Geçerli done sonrası önceki token ile init | INIT (geriye gitti) | LOADED (reddedildi) |
| Geçerli mevcut token ile tüm giriş, post ve görev | Başarılı (kontroller sonrası toparlama) | Başarılı |

Baseline exit 1; aday exit 0; aday logout sahipliği 1 hesap/1 oyuncu/0 aktif. İki işleyici artık oyuncu/sahne varlığını ve bildirimin mevcut token ile eşitliğini yan etkilerden önce kontrol ediyor. Aynı token tekrarları ve yeni sıra zorlamaları bu deneyin kapsamı dışında; paket numarası tahmin edilmedi. Native 7.3 giriş/ışınlanma/yeniden canlanma kabul testi bekliyor. Çalışan sunucuya kurulmadı.

## EN
The same isolated seeded server-handler fixture reproduced three incorrect transitions with the previous real scene token and confirmed all three rejected by the candidate while the valid entry still finished the authored task and acknowledged post-entry. This is not native gameplay or natural story completion evidence. The two narrow guards reject non-current tokens before side effects without imposing a new ordering rule. Native client compatibility remains to be accepted in a separate test.

## Reproducibility / evidence
- Baseline Stage5g; new source blobs `8e61f01f78e83fe46c53045be336754223c07c5b`, `f1c2ac0718266c0936b31bd5eb378b6ca7e2013b`; exact fixture `41da5dfb3adcaa88de0a0f5cccfbea3de59b4ef0`.
- Packed local overlay SHA256 `f8ec080f59713e27ce211aa680f538ee5cc606313631afec67377fc329386bd8`; ZIP integrity passed.
- 134/134 previous selected regressions passed in corrected classpath. First run 129/134 due to conflicting older test helpers (missing QuestEventRecorder.parameters and StoryWalkSnapshot.validateCopy); corrected helper order only, 134/134, zero failed. No tests removed.
- No game assets, raw player data, or database uploaded; user saves untouched.
- Run fixture using existing isolated StoryWalkRealPostAuthBatchFixture configuration, fresh physical loopback Mongo, recording transport and existing authorized resource pack. Use the same compiled fixture for baseline and candidate; do not execute on a user's actual save.


## Packed acceptance controls / Paketlenmiş aday kontrolü (20:13 TRT)
Fresh isolated physical database 27103: fresh server-side post-auth login, ordered scene acknowledgements and logout PASS. Point 2025 to dungeon 1322: correct authored child FINISHED, opposite child UNFINISHED; logout PASS. Third scenario was refused before any login writes because the approved batch ownership policy allows only two scenarios (exit 1). This is a test-fixture capacity boundary, not a product failure; no boundary was relaxed. Fresh separate database 27104: point 2029 opposite discrimination PASS, then actual personal scene 3/2056→1159, seeded 701413: stale prior token at post-entry with LOADED state did not advance or acknowledge, valid current token advanced and acknowledged. Both logout ownership checks passed 1/1/0 and 2/2/0; exit 0. Exact second batch fixture dba2c07. First batch invoked the same earlier controls via fresh-login callback and prior SnezhnayaDungeonBatch.entry; first two were individually completed before capacity denial. Four independently successful packed server controls (one fresh login, two distinct dungeon entries, one new personal-scene presence); no native game success claimed. The packed Stage5h can become the next non-live story candidate. Client acceptance and ordinary no-cheat story journey remain pending. Both separate MongoDB instances shut down; no original save was accessed or changed.
