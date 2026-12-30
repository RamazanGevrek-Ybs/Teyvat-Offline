# Generic bargain offer receipt — TR / EN

## TR

**Durum:** Gerçek Java paket handler'ı ile eşlenmiş kaynak testi doğrulandı. Gerçek istemci, kurulu BargainExcel fiyatları, oyuncu/MongoDB relog henüz doğrulanmadı. Tamamen bulutta; kullanıcı bilgisayarı, interneti, Colab, oyun varlıkları ve canlı kurulum kullanılmadı.

Restored quest kaynaklarında generic bargain başlangıçları gerçekten mevcut: 1101105→5, 1101125→4, 7051802→7, 7052202→8, 7052302→9, 7228010→6, 7300008→10. Fixture kimliği 5 bu kaynaktan; fiyat/mood değerleri test amaçlı sentetik. Liyue'ye özel 1–3 branch'i değiştirilmedi.

Kök nedenler: generic HandlerBargainOfferPriceReq olmayan kayda cevap vermiyor; aktif teklif için Rsp constructor mood başarısızlığını NOT_ACTIVATED (404), ilk pazarlık başarısını FINISHED (405) olarak bildiriyor; teklif sonrası değişmiş receipt save edilmiyor; bitmiş kayıtta yeniden offer mevcut mood/result'u değiştirip ikinci quest event üretebiliyor.

Aday:
- Gerçek işlenen teklif retcode 0; bargainResult alanı pazarlık sonucunu ayrı taşır (mevcut Liyue özel branch'indeki sözleşmeyle uyumlu).
- Bulunmayan/yerinden alınmış kayda NOT_ACTIVATED, terminal kayıt FINISHED; null legacy result için sahte sonuç yok.
- Negatif/taşmış signed fiyatı mutasyonsuz reddet; per-record senkronizasyon, save sonrası quest event. Eski event seçimleri, fiyat formülü, ödeme davranışı korunur.
- Terminal retry'da mood, result, save, event değişmez.
- Bu kapsam evrensel bargain doğruluğu değildir: generic item ödeme, mood-alt-limit ve eski ITEM_LESS_THAN_BARGAIN event davranışı değiştirilmedi, kurulu authored verilerle sonraki test gerekir. Özellikle yeni generic fiyat mekanizması varsayılmadı. Mongo transaction/atomic ack veya geçmiş save tamiri iddia edilmez.

| Eşlenmiş JUnit | Önce | Sonra |
|---|---:|---:|
| Gerçek paket lifecycle, 7 vaka | 1/7 | 7/7 |
| Candidate5 eski 555 +7 | 556/562 | 562/562 |

Gerçek protobuf Req/Rsp ve BargainRecord.applyOffer, QuestManager queue ile çalıştırıldı; player.save recording boundary, QuestEventRecorder gerçek kuyruk olaylarını gözler. Eski baseline düşük teklif retcode404, mood değişmiş, 0 save; yüksek teklif retcode405, terminal in-memory ama 0 save; bilinmeyen 0 cevap; terminal tekrar mood değiştirip event üretmiş. Aday aynı fixture'larda geçer. Liyue reviewed inactive kontrolü iki tarafta da geçer. Tam aday panel 5.925s, 562 started/success, 0 skip/abort/fail.

## EN

**Status:** actual Java packet/record/queue differential, not real client, installed authored prices or database re-entry. Cloud-only. No game assets or downloads, user's computer, quota, credits, real save or deployment.

The generic handler incorrectly returned inactive/finished retcodes for first ordinary offers, failed to save the changed receipt, ignored absent records without a response, and accepted terminal retries that altered mood and emitted quest events. The narrow candidate returns retcode 0 for an accepted negotiation attempt (result remains separate), acknowledges absent/terminal requests with their existing error codes, rejects invalid negative signed price, saves the changed record before queueing its existing event, and leaves terminal receipts unchanged. The special reviewed Liyue branch is unchanged. Generic price, budget, mood-limit and old event-selection mechanics are deliberately not inferred or changed; actual authored acceptance must follow. No forced quest completion or automatic historical repair.

Focused real packet tests 1/7→7/7; identical candidate5's previous 555 plus the seven new cases 556/562→562/562. The old high offer showed wire 405 and no save, low offer 404 and no save; the fixture proves the actual packet contract and save boundary, not transactional DB durability.

## Exact evidence

Base `8c1c5714a8dfaffd9b14928fc7d207dd891dd0f7`; both handler and packet sources equal pristine upstream `277606a80aa9816413410ce2c2fc96864e98065c`.
- Handler commit `214b0e9fc6cb80dbf81df612673db5f59b54663b`, source SHA256 `bf486ed6902f996f274dd56bb4f9c62befe03a060aa0430263237657f96e0ff2`.
- Packet commit `d2aa1483de7ccaf8198189917d4d697698459b21`, source SHA256 `d563367ecb3f31eaa8f61740ed7cd7e154048edcc3dec2c627caba240cd6eed8`.
- Test commit `955773feea78a990708b3607cdd138f1589516d0`, source SHA256 `469c9016caf39acef38384f98d16c3568f193f9ce95c2e0fb36f5a2db2dc9f98`. Exact readbacks for all three.
- Compiled class SHA256: handler `15c0349c8dff65789929244720c562d8d9abd5b1a32ac676dc1c30ea2767d336`, nested switch `9e816bfd10afceedcf0a9a1322dca9c81d968f595a287e00a7058be77e27cf1b`, packet `f395ced6f57a09ec4c488987106678786acb92d6fc7e9016a6c52b3f18441cc5`.

Compile with Java21 against exact candidate5 and pinned official JAR SHA256 `63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5` and existing test classpath. JUnit selector `emu.grasscutter.server.packet.recv.BargainOfferReceiptTest`; append to unchanged 555 previous selectors; candidate class directory before candidate5 overlay, no other classpath difference. Existing repository default DungeonDrop.json used in broad run, no game resource download.
