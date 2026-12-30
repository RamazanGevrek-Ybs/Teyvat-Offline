# Alchemy batch output authority / Simya üretim çıktısı bütünlüğü

**Status:** actual native Java request-handler and inventory fixture verified; real recipe availability/output type, UI and DB persistence pending. Not deployed.

## TR
Gece aday5 `8c1c5714a8dfaffd9b14928fc7d207dd891dd0f7`, upstream v16 `277606a80aa9816413410ce2c2fc96864e98065c` CombineManger aynı blob `d16e5e0a72d68eb42882f1ffe959004a6eb048a2`. Önceki simya yolu bütün output count'u tek GameItem'da oluşturuyor; GameItem ekipman constructor count'u 1'e indiriyor. Böylece sentetik iki ekipman çıktısı olan tarifte üretim iki kez ödenirken tek item verilebiliyor, bir boş slotla iki item ödeme yapılabiliyor. Mevcut 7.3 alchemy tablolarında birebir böyle bir ekipman tarifi olduğu iddia edilmez; sentetik test gerçek yöntem hatasını gösterir.

Dar düzeltme: mevcut InventoryGrantBuilder.create ile doğru bütün sonuç listesi admission'dan önce oluşturulur; mevcut ALL_OR_NOTHING ödeme ve admission sınırı değişmez. Ekipman ve tekil etki öğeleri mevcut builder'ın semantiğini kullanır; tekil effect davranışı bu fixture ile ayrı doğrulanmadı. Stackable malzeme miktarı ve mevcut 7.3 CombineRsp per-craft sayısı korunur. Recipe fiyatları, access/unlock, rarity, rates veya diğer sistemler değişmedi; upstream login'te tüm tariflerin açılması intentional server convenience olup doğal profile yönelik ayrı audit gerektirir. Artifact strongbox yolu değişmedi. DB atomikliği iddiası yok.

Gerçek HandlerCombineReq, CombineManger, Inventory debit ve exact item GUID: baseline 2/4 -> aday 4/4 (resmi v16 ve aday5). İki adet ekipman için eski 10->6 malzeme, 1 item; yeni 10->6 ve 2 ayrı GUID. Tek boş slotta eski 10->6, yeni 10->10 ve 0 output; iki boş slot açılınca normal retry 2 item. Geçersiz output ve stackable malzeme normal miktar eski/yeni korunmuş. Mevcut CombineRequestFailureTest 2/2. Aday5 overlay SHA256 `e952b8cedf4597919a0f44c30f110f195c0a263d5dd87b082e51c343ce38811d`; resmi v16 JAR SHA256 `63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5`. Aday5 + tek sınıf overlay broad 559/559 (555 önceki + 4 yeni), 0 fail, tam Gradle değil.

Native kabul: gerçek tarif tablosundan stackable ascension/talent book ve mevcut diğer recipe türleri için tekli/toplu üretim, inventory capacity, maliyet, item hint/UI response ve QA save/reload. Oyun istemcisi, gerçek kaynak satırları, kullanıcı PC, canlı save, Colab veya ücretli API kullanılmadı.

## EN
The previous alchemy path materialized the entire output quantity as one GameItem. Its equipment constructor truncates count to one, so a synthetic multi-equipment recipe can consume the full cost yet yield only one item and pass single-slot admission. The existing InventoryGrantBuilder now materializes the complete result before the unchanged admission/payment boundary. Normal stack yields and response count are unchanged. No authored 7.3 recipe row is invented or claimed, and effect-item delivery, access/unlock rules, strongbox and durable transaction semantics remain outside this change.

Real packet handler, inventory debit/grant, distinct GUIDs and capacity fixture: baseline 2/4 -> candidate 4/4; existing alchemy failure cases 2/2. Candidate5 plus overlay 559/559. Actual native/client/resource and DB acceptance still required.
