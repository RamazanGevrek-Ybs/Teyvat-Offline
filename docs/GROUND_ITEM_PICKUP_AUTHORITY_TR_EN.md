# Ground loot one-shot pickup / yerdeki ganimet tek seferlik alım yetkisi

**QA candidate only; not deployed.** Exact QA8 parent 6d0dea1575014113fbab83c013a2010fb40e3876, EntityItem.java original blob c778305d8985f0aeb3a57e071399b4ad557bf950; original source hierarchy and root Lombok config retained. CPU-only synthetic fixture; no real account, user PC, resource download, client, DB, paid resource, or game asset copied.

## Türkçe

Yerdeki ganimet nesnesinin mevcut etkileşim akışı önce envantere eşya ekliyor, sonra görev callback'i çalıştırıyor ve nesneyi kaldırıyor. Aynı nesneye daha önce çözülmüş iki istek arasında veya önceki referansla tekrar etkileşimde canlı sahne kimliği ve tek-seferlik alım denetimi yoktu. Ödül eklenip görev callback'i hata verirse nesne tekrar ödenebilir kalıyordu.

Dar ortak düzeltme mevcut paylaşım/özel sahiplik kuralını ve normal başarılı toplama davranışını korur. Nesnenin sahne tablosundaki kimliği doğrulanır; atomik rezervasyon yalnız bir isteğe işlem yetkisi verir. Envanter açıkça reddederse (ör. çanta dolu) rezervasyon bırakılır ve gerçek oyuncu daha sonra tekrar deneyebilir. Başarılı eklemeden sonra ödül tekrar verilmez. Görev callback hatası loglanıp nesne kaldırılır; belirsiz, mutasyon ortası envanter istisnasında otomatik yeniden ödeme engellenir ve kayıt oluşturulur. Bu istisnada gerçek para/eşya durumunun ne olduğu bilinmediğinden yeni ganimet uydurulmaz. Normal QA ve doğal profil aynı ortak doğru davranıştan yararlanır; hile kolaylığı veya yeni ödül/loot dağılımı eklenmedi.

Sınır: bu nesne ömrü içindeki tek-seferlik Java atomik durum denetimidir; süreç çökmesi, sahne değişiminde yerdeki eşyaların kalıcılığı ve DB kaydı ayrıca doğrulanmalı. Belirsiz durumdaki nesne karantinada kalabilir, otomatik telafi/yeniden grant yoktur. Sahne kaldırma ve envanter işlemi bir veritabanı transaksiyonu değildir; sahne kimliği kontrolü başka thread'in daha sonra kaldırmasını atomik olarak kilitlemez. Gerçek oyuncu/client testi yapılmadı.

## English

EntityItem pickup previously had no scene-identity or one-shot claim guard. An already-resolved stale object, overlapping requests, or a failing quest callback after credit could make the same material payable again. The narrow common fix uses actual scene membership and a per-object atomic reservation, retaining private owner/shared drop semantics. Explicit inventory refusal releases the reservation for legitimate retry. After accepted inventory grant, no second grant is authorized; optional quest callback failure is logged and the entity is removed. Ambiguous insertion exceptions leave the pickup quarantined instead of fabricating a compensating item. Ordinary QA's successful pickup behavior is unchanged. No drop table, reward odds or natural balance values changed.

This is an object-lifecycle and in-memory concurrency fix, not durable ground-loot persistence, DB atomicity, scene-removal transaction, or cross-process proof. A quarantined object may remain unpickable pending diagnosis; no blind duplicate recovery. Real client and crash/restore tests pending.

## Evidence / Kanıt

- Exact QA8 reproducible overlay and upstream JAR, Java 21 compile, root lombok.config retained.
- Actual EntityItem, Scene entity map and real Inventory material stock, synthetic item metadata and controlled optional callbacks.
- Baseline 2/7 -> candidate 7/7. Stale replay, previously removed reference, overlapping request threads, optional failed quest callback, ambiguous post-credit exception now fail safe. Existing explicit reject/full-bag retry and private owner control pass both.
- Combined 42/42 selected ground item, gather point persistence, gather interactions, generic gather admission, configured chest auto-collection and inventory admission regressions.
- Missing Mongo datastore logs from synthetic fixture persistence callbacks are expected; no real Mongo or user data. No full native client proof. Acceptance: ordinary material pickup from chest/enemy, full bag -> free slot -> retry, rapidly repeated interactions, owner/share and relog/crash/persistence on isolated authorized runtime.

Additional blocker / Diğer engel: configured WorldChestLootHelper remarkable-chest fallback explicitly substitutes luxurious grade where furnishing reward metadata is absent. Do not guess actual reward contents or modify this data policy without authorized native furnishing/drop mapping; real fixture/resource audit required. Ground reward journal already marks ambiguous prior deliveries non-retryable, but durable per-ground-item replay after relog is not proven by this one-shot guard.
173e4b2e7dee99463067240b7db32ac7646ef27a042530f624e97646384af3ce  v16-ground-pickup-once-20261230/baseline.log
7b55eeba2ec35ba62b95fa7bf3cd86322612d86ec8bc14f537887d34a7c6fefa  v16-ground-pickup-once-20261230/candidate.log
0c5488dad2afbdda0f6fd08e6b95d1b760ca3db1181c932db86c61c31e6d23ed  v16-ground-pickup-once-20261230/regression.log
