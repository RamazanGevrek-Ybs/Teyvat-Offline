# Home sow admission / Evde tohum ekme ön kabulü

## Türkçe

Pristine v7.3.0-16 (`277606a80aa9816413410ce2c2fc96864e98065c`) HomeFarm.java ile bütünleşik QA4 `d68cb50bfd9defda19744c8c572148197b867673` dosyası aynı (blob 97821cf91cffb44e9a241233fb2427953881826a). HandlerHomePlantSeedReq tek retcode gönderiyor; mevcut sow yerleri doğruladıktan sonra her tohumu ayrı ödüyor. Son tohum yoksa ilkini harcayıp eker ve tüm isteme hata döndürür. CheckSeed authored fieldSlotNum'u kontrol ediyor fakat fiziksel kaydedilmiş subfield sayısını kontrol etmiyor; refresh zaten eksik fiziksel yerleri gösteremiyor.

Aday sadece sow/checkSeed'i değiştirir: authored kapasite ve kaydedilmiş gerçek yer sayısı birlikte kontrol edilir; bütün seed planı hazırlanır, mevcut Inventory.payItems toplu quote/admission kullanılır (yinelenen ID dahil); güvenli affordability reddinde hiçbir mahsul eklenmez. Doğru yer/ödenebilir batch aynı tohumları aynı konumlara eker. Büyüme/hasat/ödül verisine veya save şemasına dokunulmadı, yeni ödül yok. Envanter ve home DB yazıları arası transaction garantisi yok; önceki hasarlı kayıtlar değiştirilmez. Ayrı pending HomeCrop pickedPoints deneyiyle birleştirilmedi.

Aynı 9 JUnit **6/9→9/9**, atlama 0, 1,622→1,423 sn. Üç kırmızı: 4 authored fakat 2 fiziksel yer olan tarlada index2 kabul edilip görünmez mahsul ekleniyor; iki aynı tohuma bir adet stok yetmediğinde ilk tüketiliyor; ikinci farklı tür eksik olduğunda ilk tüketiliyor. Aday üçünde de ret, bakiye/mahsul korunması. Doğru karma ve tekrar tohumları, tam index/ödeme, işgal edilmiş/negatif/boş giriş ve dört özgün HomeCropTest kontrolü. Gerçek HandlerHomePlantSeedReq, Inventory materyal tab/ödeme/kaldırma, HomeFarm ve layout protokolü; sentetik tarla/bitki/eşya tanımları, bellekte save/paket uçları ve ownerId0 item. Native oyun, Mongo/BSON, gerçek kaynak satırları veya full Gradle doğrulanmadı, deploy yok.

## English

Pristine HomeFarm is byte-identical to the current combined QA4 version. A single-result planting request currently consumes and plants a prefix before discovering an insufficient later seed, and checks only authored field capacity, not actual saved physical subfield count. The latter can persist an invisible crop, because refresh already skips missing physical slots.

The narrow candidate validates both geometry bounds and constructs the complete seed plan before using existing Inventory.payItems aggregate admission. Insufficient aggregate affordability rejects without planting or payment, including repeated seed IDs. Valid sowing uses the same seeds and positions. No new data, rewards, save field, bundle-harvest patch or historic save mutation. No database transaction guarantee.

Matched **6/9→9/9**, 0 skipped; engine 1.622→1.423 s. Three actual red cases: authored capacity 4 vs physical 2 with index2, insufficient duplicate seed, missing second species. Candidate preserves balance and crops on each refusal; valid mixed/repeated costs, occupied/negative/empty admission and four upstream HomeCropTest controls pass. Actual request handler, Inventory material payment/removal and HomeFarm, fixture data and packet/save sinks. No native client, Mongo/BSON, real resource rows, full Gradle or deployment.

Official JAR SHA256 `63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5`.
Source SHA256 `f0fac16fab574c511e5d61d75a443ef27a1ca753a3a1dd6d1dc84b3c207e986c`.
Test SHA256 `f7f66a3ab124cf8bd4fca5c20e35f86245d4a7dca8cb76309b4ea2cde8e070e2`.
Baseline/candidate raw log SHA256 `7c8cbb85c86b42fcb58ea10663aa2279583586f3f67696f82ba60e0d8502035a` / `f7a6d8da496c2d655c560ee497a424364e9b710c4027895aebba7c7c90482d31`.

Java21 compiler, official fat JAR, JUnit standalone 6.1.3 plus compiled upstream ServerResourceFixture and TestPlayers. Select `HomeSowAdmissionTest` and `HomeCropTest` with/without production overlay before official JAR.
