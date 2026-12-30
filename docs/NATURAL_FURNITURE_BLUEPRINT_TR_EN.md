# Natural furnishing diagram consumption / Doğal mobilya planı tüketimi

## TR
- Taban: QA10 `9a6cbdfa19dbab469126e891cec09d107dcbfaf1`; InventorySystem kaynak blobu `73d99271a36f71383083c6de6d1b38a0a73c8335`.
- Mevcut sunucuda mobilya formülü ve seti eylemleri ön kullanımda koşulsuz başarı veriyor; InventorySystem kaynak öğeyi çıkarıyor, sonra FurnitureManager tekil sahiplik kümesine ekliyor. Zaten öğrenilmiş planın eklenmesi başarısız, ancak sonuç kullanılmıyor. Yığın kullanımı da bir sahiplik kaydı için birden fazla öğe tüketebiliyor. İkinci öğe eylemi de bu durumda işlenebiliyor.
- Doğal profil ve izole doğal QA için ücret/ödül veya yerleşim değişikliği olmadan mevcut öğe kullanım ön kontrolüne iki açık öğrenme eylemi eklendi. Öğrenilmiş plan, geçersiz pozitif olmayan kimlik, geçersiz sahiplik kümesi veya birden fazla kullanım reddediliyor. Diğer eylem çalışmadan önce reddediyor. Geçerli tek plan aynı sunucu mekanizmasıyla öğreniliyor. Önceki Combine koruması ve olağan/QA varsayılan davranışı korunuyor.
- Gerçek UseItemReq işleyicisi, gerçek InventorySystem, Inventory ve FurnitureManager, sentetik bağımsız öğe tanımları: eski 1/8, yeni 8/8; birleşik önceki blueprint, BGM, combine ve inventory kabul paneli 44/44; sıfır atlanan. Fixture kalıcı veritabanını kurmaz; asenkron kayıt uyarıları var. Bunlar gerçek istemci veya Mongo dayanıklılık kanıtı değildir.
- Yerel kaynak doğrulaması ve ayrı deney dalı. Kullanıcı hesabı, kayıt, oyun dosyası veya istemci kullanılmadı. Bu değişiklik yeni doğal mobilya açma koşulları üretmez; gerçek kaynak eşlemelerinin/öğrenme akışının istemci doğrulaması ve mevcut kayıtların çapraz doküman yazım kesintisi ayrıca bekler. Belirsiz bilinmeyen pozitif mobilya/set kimliklerinin yetkili kaynak doğrulaması ve use-on-gain davranışı kapsam dışı.

## EN
- Baseline QA10 exact source. Both furniture formula/suite actions say successful before use, then the inventory removes the source stack and FurnitureManager adds a single ownership bit. An already-known ID returns false after consumption and that return is ignored. A bulk use can consume several copies for one bit; another item action can also execute.
- Narrow opt-in natural-policy preflight before any explicit item effects rejects already-known, nonpositive ID, absent ownership set, and bulk use of those two actions. Valid single learning stays native. Existing combine and ordinary QA behavior remain unchanged. No inferred unlock rules, grants, resource data changes, or migration.
- Actual request/Inventory/FurnitureManager fixture with synthetic definitions: baseline 1/8, candidate 8/8; focused combined regression 44/44. Async no-datastore warnings are expected in this fixture; no real save/reload or graphical client claim. Unknown positive resource IDs and use-on-gain semantics need authentic native data before any further restriction.
- Raw local JUnit log SHA256:
  - baseline 7b601aae29e890bf3c007488c1d798c00c8694bad49c738d84d147f9284d7320
  - candidate f65cb179fe4b108a5f9fb964812e7a38f31c6a3be7a73d70b910ec3442fc975b
  - regression 4b09ee9ef262a732abe1b3379d4848b962d54bc1921c2c4f313c657a7539932e
