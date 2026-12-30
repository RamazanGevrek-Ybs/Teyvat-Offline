# V16 — Avatar ascension authority / Karakter yükseltme ödeme güvenliği

## TR
Baz 71ff80750a9d292aea2c072809173376c7f174f7 (birleşik QA3), InventorySystem blob 96432510012c0113dae9d65634fb4defdad6e277. Normal karakter yükseltme, hedef ve aşamayı envanter ödeme kilidinden önce okuyordu. İki eşzamanlı istek tek aşama için iki kez Mora/malzeme tüketebiliyordu; kilit beklerken hedefin fixture kadrosundan çıkması da ödeme yapıyordu.

Yalnızca normal promoteAvatar girişini mevcut envanter monitöründe doğrulama, ödeme ve uygulamayı kapsayacak şekilde düzenledik. Ek seviye 90+ protokol köprüsü, mevcut fiyatlar, AR ve seviye koşulları ile önceki silah yükseltme düzeltmesi değişmedi. Yeni ödül veya gerçek oyun satırı eklenmedi.

Gerçek HandlerAvatarPromoteReq, InventorySystem, Inventory, Mora ve malzeme kullanıldı. ThreadMXBean ile iki handler gerçek envanter monitöründe bekletildi. Örnek maliyet 100 Mora/2 malzeme:
- Önce iki eşzamanlı istek: 1000→800 hatalı; sonra 1000→900, 10→8 malzeme, bir yükseltme, bir save çağrısı.
- Beklerken fixture kadrodan çıkarılan hedef: önce 1000→900, sonra 1000→1000, 10 malzeme korunuyor.
- Sıralı tekrar ve yetersiz Mora kontrolü korunuyor.
- Aynı hedef testleri 2/4→4/4. Birleşik QA3 regresyon 876/876. Sentetik fixture metadata ve kayıt/istatistik stub sınırı. Gerçek kayıt yok; MongoDB ve istemci denenmedi.

Kalıcı hesaba kurulmadı. Ayrı QA hesabında gerçek AR koşullu yükseltme, tek maliyet, tekrar reddi ve yeniden girişte seviye/malzeme bakiyesini doğrulamak gerekiyor. Kullanıcı cihazı, interneti, Colab veya oyun varlığı kullanılmadı.

## EN
The normal avatar ascension path validated stage before entering the real inventory payment monitor. Overlapping real packet handlers could debit twice for one stage; removal in the fixture roster while waiting could still debit. The narrow wrapper moves revalidation/payment/application into the existing inventory lock. Previous weapon ascension correction, 90+ bridge, ordinary AR gate and authored prices unchanged. Real packet handlers and inventory performed the test with synthetic mapping, fixture persistence/stats boundary.
Matched baseline 2/4, candidate 4/4, broader combined QA3 876/876. Real client and database durability pending; no deployment or live save changes.

Base overlay SHA256 079379913dd97a78057628da9a2287a5b48f2b7cbbd169fb67e5dc36cac125eb.
Updated InventorySystem blob 4c7ea24c1d64b865467cff5535ec004d91b452c3; fixture blob 38405ca41111f5b9cec87ed15f0c4096b37dc055.
