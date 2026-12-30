# Mobilya üretimi: süresi dolmuş hızlandırma isteği / Expired furniture speed-up

## TR
- Tam QA11 tabanı: `7eadd9eccd2756d65b9af0b88a43fc37dd79b2ea`. FurnitureManager önceki blob `eb3de8a4d1a883e18e6d151252e565e73db39e36`.
- İstemci erken alma isteğini gönderip sunucuya ulaşana kadar üretim sayacı bitebilir. Önceki sunucu, isFastFinish bayrağına göre tamamlanan üretime de bir hızlandırma şişesi harcıyordu; oyuncunun şişesi yoksa tamamlanmış ödül reddediliyordu.
- Doğal ve izole doğal QA profillerinde, mevcut atomik envanter kabul yetkisinde önce gerçek üretim süresi kontrol edilir. Süresi dolmuşsa şişe gerekmez; gerçekten devam eden üretim için mevcut bir şişe maliyeti aynen uygulanır. Olağan QA davranışı, ödül miktarı, üretim süresi ve kapasite kuralları değişmedi. Ek kaynak veya ödül verilmez.
- Gerçek TakeFurnitureMakeReq/TakeFurnitureMakeAllReq, gerçek Inventory ve FurnitureManager; sentetik mobilya tanımı, kayıt yerine izole GameHome. Aynı 6 test: önce 4/6; sonra 6/6. İki kırmızı: şişenin haksız tüketimi ve şişesiz bitmiş siparişin reddedilmesi. Kontroller: gerçekten erken alma, şişesiz erken alma reddi, normal bitmiş sipariş ve olağan profil. Aynı sipariş tekrar isteminde ödül çoğalmadı.
- Birebir QA11 FurnitureMakeTakeTest ve önceki doğal BGM/blueprint paneliyle birlikte 21/21. Bu testler gerçek istemci/kalıcı Mongo kaydı değildir; fixture asenkron kayıt hataları game datastore başlatılmadığı içindir. Gerçek istemcide istemci zamanlayıcısı ve ağ gecikmesi senaryosu, kayıt dayanıklılığı ayrıca bekler.

## EN
- Exact QA11 baseline. Client fast-finish intent can be stale when the server has already finished the order. Previously a completed order still spent a speed-up vial, or was refused without any vial.
- Natural and isolated natural QA only: re-check the actual timer inside the existing inventory authorization callback; elapsed orders require no vial. Genuinely unfinished orders still cost one. Ordinary behavior, reward quantities, timer, admission and repeat handling are unchanged.
- Actual single/collect-all packet handlers and native Inventory/FurnitureManager with synthetic item rows and isolated GameHome; identical fixture baseline 4/6, candidate 6/6. Exact previous FurnitureMakeTakeTest, BGM and blueprint tests: combined 21/21. No game client, real save, user account, or new resources. Non-Mongo synthetic fixture only; database interruption/reload and real-client acceptance remain separate.
- Raw synthetic JUnit output SHA256:
  - baseline 0e66642871716554899d22ef141990afb3d8ccc6be2eb22b3d52ecd98a22feb0
  - candidate 500d7519ae7f78d95ebd21e519b3556addee7bac3b4b3b0b9d873700355d42da
  - regression 2cc78dd9316ce4d2888c26b0421c4cb4e8654a136155f225fd3d01f81a809a7b
