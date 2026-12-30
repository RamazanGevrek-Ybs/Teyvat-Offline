# V16 — Artifact transmuter calendar authority / Eser dönemi kayıt güvenliği

## TR
Baz d68cb50bfd9defda19744c8c572148197b867673, birleşik QA4. Önceki ReliquaryState blob 86097f2907791f889a3287260efdde0c9b8ac4a5.
Cihaz saati daha eski 42 günlük döneme döndüğünde normal Transmuter.ensureCycle, harcanmış iksir kotasını ve eser seti işlem kayıtlarını siliyordu. Tek yönlü dönem sınırı eklendi; kaydedilmiş daha ileri dönem, kota ve set kayıtları zaman gerçekten ilerleyene kadar korunuyor. Mevcut dönem süresi, ilerleme, maliyet ve ödüller değiştirilmedi. Yeni veri veya ödül yok.

Gerçek HandlerReliquaryOfferExtractReq ve Inventory ile örnek kayıt: ilerideki mevcut dönem 1800043200, cihazın mevcut dönemi 1796414400. Önce eski dönemi kabul etti (ret=0), 240 malzeme→40 ve iksir2→3; kaydedilmiş dolu kota silindi. Sonra ret=-1, ileri kayıt, sayaç, bitiş, 15.5 ilerleme, set kotası, 240 malzeme/2 iksir korunuyor. Normal çıkarma, aynı dönem, geçmiş dönem reddi ve gerçek ileri dönem reseti doğrulandı.

Hedefli aynı test1/3→3/3, birleşik regresyon913/913. Gerçek sunucu handler, protobuf ve envanter; sentetik konfigürasyon ve bellek içi kayıt/fixture. Sistem saati değiştirilmedi, geri alınmış saat senaryosu ileri tarihli kayıtla simüle edildi. MongoDB, istemci, mevcut oyuncu kayıtlarına kurulum yok. Geleceğe dönük bozuk kayıt için otomatik politika değiştirilmedi; saat eşleşene veya kayıt ayrı incelenene kadar eski dönem açılmayacak.

## EN
The saved 42-day artifact transmuter quota and per-set counters were reset by backward wall-clock changes. The minimal monotonic guard keeps the saved cycle until actual forward time. In the real extraction packet handler, using synthetic configuration and real inventory, an old schedule previously spent 200 materials and granted another elixir after a persisted exhausted later cycle. Candidate refused without charging or changing quota. Normal extraction and true future cycle reset preserved. Matched 1/3→3/3, combined QA4 913/913. No device clock change, live player save, database/client proof or deployment.

Base overlay SHA256 1e96d408a9cbe6438b6f374832b8d9fd030a7a8dd98a8d8aaadc657a26f042b6. New blob 1325e10d4c8fe5dc651221e6729c20d326869468; regression fixture 176e278c79f43591ecdebb50e41b1671e4e0381f.
