# QA10 exact archive — native Mongo7 save proof
30 Aralık 2026 04:40 TRT. Exact source `9a6cbdfa19dbab469126e891cec09d107dcbfaf1`, archive `e2ea32e8c95a241d05523abba2edf766c5d4c3aec1a8dc530e72719e921cf44d`. **Synthetic QA only**. Actual Mongo7.0.50 and official mongodump/mongorestore100.20.1.

## Türkçe
Aynı QA10 byte-birebir arşivde gerçek Player.save async quest write/clean restart/read, gerçek journaled natural Welkin (aynı gün/kaçırılan gün/30 gün/clock-back), ayrı sentetik pity sayaçları, gerçek BP earned mission trigger/claim/double claim/reload ve NaturalGuildMongoStore eski earned receipt restart testleri yeniden çalıştırıldı. Genel four-doc roundtrip ve bu ayrı native write/read'lerin tamamı geçti. Guild baseline eski receipt yeniden girişte teslim edemiyor, exact QA10 candidate deliver two older and restart no replay; grant transport synthetic. Source DB'ler ayrı owned temp ve temiz kapanmış, hiçbir gerçek hesap/istemci yok. 
Exact QA10 data ile **5 archive, 8/8 koleksiyon, 13/13 doküman, 8/8 mevcut index** gerçek logical dump→fresh Mongo restore, canonical document and index fingerprints same; original before/after dump same. 0 failed restores. 5 gzip arşiv + manifest özel yedek, byte-by-byte 6/6 readback. [Manifest](CLOUD_NATIVE_QA10_DUMP_RESTORE_MANIFEST.json) SHA256 `12fec34d2b5be228153c809e6db1df76a92866f698503116ca8cb02e48d96daf`. Native old Mongo7 only. No Mongo8 migration, real full player inventory, actual full native wrapper/session-end or actual client/account acceptance. Guild real item grant and actual authored missions still pending. Do not enable opt-in features or provision real profile solely on these synthetic persistence tests. 
Upstream code remains unmodified on main. User PC not touched, Colab not used, no paid services, no game assets.

### SHA256 of repeated native phases on QA10
Welkin/pity write `dc60d35dd030a579394c1f6a3fc6a0867a77f0437b9823457e3710a903d6f400`, read `08a335ad84e9b127062c215a9a7353d2b691ab756ea4dccef25d1f7e65409122`.
Earned BP write `ae6ca5c37e340b21ffa370770609f08edc562cbb72de664bed89c30e99d2cb68`, read `55a5191a72590a938ad9727b353ebc764d19607cd179bf9a9ee07ebe695e83ca`.
Async quest write `20615dd290d923cd8aeb3a9bded0641de303e8dc886b2a9c586d8bca6a877061`, read `a73fbd4d6128fc9fd13e7222d196ad65bf6530cd3635f4742bcf737e570217c5`.
Guild phases in QA10 main report f752eac.

## English
Exact candidate QA10 actual server persistence tests (synthetic participant and fixture resources) and official logical backup/restore on five owned temporary Mongo7 DBs completed. 13 documents, eight collections and eight index fingerprints matched. 6/6 private archive/manifest readbacks. Each source and target process clean shutdown. Real player/actual local Mongo8/client and full permanent backup/migration acceptance remain separate gates. No actual game completion claims.
