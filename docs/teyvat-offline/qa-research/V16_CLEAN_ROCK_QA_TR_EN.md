# Clean mechanics + rock experimental QA integration (TR/EN)

## TR
Temiz mekanik aday 9766cb6 (PointArray, pending suite, missing challenge row) ile önceki taş callback/trace fe13a33 ve teşhis kapsamı 01d2d54 ayrı deneysel adayda birlikte çalıştırıldı. Temiz118 → PointArray → pending-suite → challenge guard → rock callback/trace → rock observation layer; upstream fat JAR en sonda. 
- Ayrı katmanlarla 37 seçici: **170/170** test (43 container, 0 fail/skip/abort). Trace opt-out; ayrı fresh opt-in testleri 1/1 coverage (4 beklenen event) ve 3/3 scope. Bunlar sentetik entity ve server mekanik testleri; gerçek istemci değil.
- Çakışmalar denetimi: 8 beklenen sınıf override (2 EntityGadget, 6 rock observer), 36 benzersiz class. Sadece class dosyaları; kaynak/gadget verisi, oyun varlığı veya save yok. Exact per-class SHA manifest eklendi.
- Tek deneysel overlay oluşturuldu, 250,834 bytes, SHA256 `bacf1f46adbc581d5342fb348f8df6dabbbbf18bd38f11b71928a69274368b1a`. 36/36 seçilen class byte-for-byte ve ZIP CRC doğrulandı.
- Birleşik JAR + official v16 ile tekrar **170/170**; opt-in coverage ayrı **1/1**, scope ayrı **3/3**. Engine 3.780s (throughput iddiası değil). 
- Eski ayrı taş/fence/escort adayları saklandı. Bu birleşim **fence/escort layer içermez** ve canlı sunucuya kurulmamalı. Stone puzzle 1101309 için gerçek 1× görsel seed/receiver/quest progression kabulü hâlâ gerekli; callback trace mekanizma başarısı değildir. No force/skip. 
- No local PC, Colab, large download, real save, user/game input or deployment.

## EN
The existing clean mechanics candidate and isolated rock behavior/passive trace are compatible in this synthetic server-side panel. Separate layers 170/170, one consolidated 36-class artifact 170/170; separately enabled tests 1/1 coverage and 3/3 scope on each. Eight expected class overrides verified and individually hashed; no assets or saves. The artifact is **not** a release and excludes independent fence/escort changes. Native acceptance of the stone puzzle remains pending.

### Evidence
- Clean candidate: 9766cb65308e438502a4f640a2cb8f6edecf8251
- Rock trace: fe13a33e29fe0eb6af9965339baf2eb2010cf38e; observation: 01d2d54cfc7a00c8fe21de578bc06b13419a4ee8
- Original official JAR SHA256: 63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5
- Separate disabled log SHA256: 1359e031cda4452d36e700c94eefba5c855b97e42e02d6fb7e781e11534752b7
- Merged disabled log SHA256: 7eead06bd5822333d6814257ac8cf8a1e9479866c53c0f7ad1e0f2b14e50f640
- Merged enabled coverage log SHA256: 22b191325b5f7020c3f699d9dd73b5bbfab6fb63241f2c0d57e0f5b1dc9d0f93
- Merged enabled scope log SHA256: a72d09c675a208be33de819deee0f7326e6e7106b4ce067db589117f98fcc440
