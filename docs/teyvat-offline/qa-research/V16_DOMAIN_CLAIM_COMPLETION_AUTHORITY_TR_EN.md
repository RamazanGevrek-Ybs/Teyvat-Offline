# V16 — Dungeon reward claim completion authority / Zindan ödülü tamamlama yetkisi

**Status:** independent experimental candidate, native/DB acceptance pending, not deployed. Base clean `1d231a994471056276f3277542a971ea75efcf83`; original upstream v16 `277606a80aa9816413410ce2c2fc96864e98065c`. Both changed production source blobs identical upstream vs clean. Original v16 fat jar SHA256 `63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5`. Cloud only, no user PC/internet/Colab/download/live save.

## Türkçe

Konkret farm güvenliği sorunu: `GadgetRewardStatue.onInteract` normal ödül ağacı UI START/FINISH isteği geldiğinde, zindan henüz tamamlanmadıysa hardcoded `DUNGEON_COND_FINISH_CHALLENGE [1,0,0]` olayını kendisi üretiyordu. `DomainRewardStatueHelper.tryClaimFromWorktop` da yalnız görsel state 203/401 ile aynı olayı üretiyordu. Gerçek `DungeonManager.triggerEvent` + gerçek `ConditionFinishChallenge` handler + sentetik pass-condition 1 fixture'ı çalıştırıldı. Ödül ağacına tıklamak hiç challenge yokken, devam eden iki düşmanlı challenge'da yalnız ilk kill sonrasında, başarısız challenge sonrasında veya worktop 401 görselinde gerçek manager'ı başarılı tamamlandı durumuna geçiriyordu. Bu sadece source assertion değil, native production method execution. Fixture test metadata'sı gerçek zindan satırı değil; gerçek ödül veya Mongo yazısı yapılmadı.

İki küçük kaynak düzeltmesi:
- `GadgetRewardStatue`: Başarı zaten native manager'da doğrulanmadan ödül UI/claim işlenmez. Genel error response; unfinished run için resin popup/claimable-state relight yapılmaz. Çözüm challenge/quest state veya timer üretmez.
- `DomainRewardStatueHelper.tryClaimFromWorktop`: Görsel claimable state tek başına kanıt değildir; real success yoksa false. Native ödeme/receipt/reward akışı değişmedi.
- `WorldChallenge.done/finish` ve mevcut `DomainRewardStatueHelper.onChallengeSuccess` gerçek başarı akışı korunur. Önemli kalan not: bu genuine-success helper da native callback sonrası hardcoded 1 compatibility event taşır. Gerçek authored domain rows olmadan onu kaldırmak veya challenge mapping tahmin etmek doğru olmaz. Çok aşamalı domain/separate challenge identity QA'da ayrıca incelenmeli. Bu aday yalnız etkileşimin kendi başına uydurduğu completion'u kapatır.

**Gerçek server fixture öncesi 0/5, aday 5/5.** Native challenge devam ederken ilk gerçek monster-death event sonrası tıklama sonucu tamamlanmaz, ikinci gerçek monster-death event üzerinden `WorldChallenge` doğal success ile DungeonManager tamamlanır ve aynı ödül ağacı UI START gerçek paketini verir. Resin artışı/eksilmesi yok; fixture gerçek ödeme yapmaz.

### Farm tekrar başlatma testi
Geniş panel ilk 138/144; 6 hata eski `DungeonRestartExecutionTest` (hardcoded 7.1 req/rsp 7857/9666 ve retcode/dungeon/point field tags 3/9/11). Aynı 6 eski test, resmi baseline'da 0/6 ve birebir aynı hata kimlikleriyle yeniden üretildi. Eski test silinmedi/gevşetilmedi. Ayrı `DungeonRestartExecutionV73Test` aynı altı senaryoyu, pinned generated proto/PacketOpcodes gerçek 7.3 req27338 / rsp23919, point5/dungeon11/retcode14 alanlarıyla çalıştırıyor. 6/6 PASS; normal restart yeni claim-run identity, denied transfer, unchanged old run after resource failure, unclaimed/unfinished error, missing player and exact real response wire order. Üretim restart code değişmedi.

Güncel v7.3 geniş panel: **144/144, 0 fail/skip** (3879ms). Bu, önceki claim/admission/receipt/gather/chest 99 testi, yeni 5 authority testi, mevcut dungeon lifecycle/restart/settlement/revive/weekly/farm testleri ve ayrı 6 v7.3 restart testinden oluşur. Gerçek native klient ve DB hâlâ yok.

### Native kabul kuyruğu (spoiler yok)
1. Ayrı QA hesabı ve verified save copy, 1×; kalıcı account/Columbina korunur. Normal artifact, weapon, talent ve weekly boss domain kategorilerinden sırayla uygun mevcut içerik.
2. Challenge başlamadan ve eksik kill sırasında reward-tree/worktop tıklama varsa completion, reward visual, resin ve DB inventory farkı oluşmamalı; native rejection UI statları gözlemlenmeli.
3. Gerçek gerekli karşılaşmayı tamamla; native callback ve exact authored pass conditions başarıyı vermeli; UI açılmalı. Bilinmeyen pass condition sapması varsa resource mapping incelenmeli; recovery adına fake completion veya timestamp yok.
4. Yetersiz resin retry, gerçek ödenmiş claim, receipt, doğru loot, resin, restart yeni run ve tekrar farm. Eski QA save üzerinde native persistence/relog; gerçek client ancak yeterli kanıt sonrası.
5. Tüm domain satırlarının kapsamı bilinmediğinden genel oyuncu-doğal farm yüzdesi veya tamamlandı iddiası yapılmaz.

## English

Two interaction paths were synthesizing a hardcoded finish-challenge event from an interaction/claimable model, allowing premature completion in actual production pass-condition fixtures. This candidate refuses unfinished dungeon interactions before showing/paying rewards; a genuine native second monster kill still completes the challenge and opens the correct UI. The existing actual challenge success callback remains untouched; its authored compatibility mapping needs native metadata evidence before a broader change. Red 0/5 → green 5/5. A legacy restart wire test class failed identically 0/6 on base; a distinct companion class preserves all six scenarios with exact v7.3 opcodes and protobuf fields, 6/6. Current focused regression 144/144. No real resource/grant/DB/client deployment; actual natural farm acceptance listed above.

SHA256:
- GadgetRewardStatue.java `ea8020cff2663e8a2b22f11ff7aae0d76641b25decce39734334edd020dad755`
- DomainRewardStatueHelper.java `5cac009317a9d03dfb8a8877f5dbd0173efc0a239153322436a3561c0f8147b0`
- DomainClaimCompletionAuthorityTest.java `92a0480d2c0dae52b279fd365e753aa6c2002320735d89925322ecac49e35978`
- DungeonRestartExecutionV73Test.java `ca25b696bdb347decca44cc3fca35ae452f92060cbb9e8610b5ee7327b460dbf`

Raw evidence and selectors: `docs/qa/domain-claim-authority/`.
