# Forge output and resource-update compatibility / Demirci çıktısı ve güncelleme uyumluluğu

**Status:** actual server handlers, queue progression and inventory admission verified; native client, actual recipe rows, real Mongo save/reload pending. Not deployed.

## TR
Temiz v16 aday `1d231a994471056276f3277542a971ea75efcf83` ve upstream `277606a80aa9816413410ce2c2fc96864e98065c` ForgingManager kaynak blob `d180b17a0a4c9acff6ff0787895ca32b3842f6b5` birebir aynı. Kullanıcının güncellemelerde ücret ödenmiş üretim kayıtlarını koruma hedefiyle incelendi. Önceki tekli ve tüm çıktıyı toplama yöntemleri:
- Kaynak güncellemesinde önceden ödenmiş kuyruğun recipe veya sonuç item tanımı yoksa NullPointerException; Take All başka geçerli kuyrukları da işleyemez, yanıt gönderilemez.
- Çıktı miktarı unchecked int multiplication ile taşabilir.
- GameItem weapon constructor adeti birle sınırlar; birden fazla ekipman oluşumu gereken bir sentetik recipe'de tek ekipman verip kuyruğu silebilir. Gerçek 7.3 tariflerinde bu miktar bulunduğu iddiası yok.

Dar düzeltme: ortak çıktı inşa fonksiyonu eksik/geçersiz resource için boş sonuçla RET_FAIL döndürür, ücretli kuyruk korunur, Take All diğer geçerli kuyruklara geçer. Math.multiplyExact ve mevcut InventoryGrantBuilder kullanılır, ekipman adetleri ayrı item olur. Her çıktı için mevcut PlayerForgeItemEvent korundu; event reddedilen batch teslim edilmez. Tek kuyruğa ait bütün çıktılar mevcut ALL_OR_NOTHING admission altında, böylece iki silah için tek boş slot varsa hiçbirini vermeden kuyruk bekler. Bu, DB atomik işlemi veya crash journal garantisi değildir. Recipe kaynakları, fiyatlar, forge zamanları, ödeme veya BP sistemleri değiştirilmedi.

Kanıt: gerçek HandlerForgeQueueManipulateReq ve HandlerTakeAllForgeOutputReq, gerçek ForgingManager ve Inventory ile izole somut fixture. Yeni 6 test baseline 0/6 -> aday 6/6: missing recipe tekli, missing item Take All + resource düzeltme/retry, missing recipe Take All, pozitif int wraparound reddi, iki ekipman ayrı GUID ve miktar, iki ekipman/tek slot tüm batch reddi ve iki slotla retry. Mevcut forge başlangıç, iptal ve çıktı regression 7/7. Seçilmiş güncel v7.3 broad 152/152. Resmi v16 JAR SHA256 `63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5` ve overlay compile; tam Gradle değildir.

Native kabul: gerçek tarif kaynaklarıyla ücret ödeyip bekleyen üretim, kısmi zamanlı çıktı, envanter sınırı, Take All, forge sonrası yeniden giriş/QA yedek-veritabanına restore; ücretli sıra kopyasıyla resource değişimine karşı test. Gerçek kullanıcı hesabı ve istemci kullanılmadı. Oyun varlığı, indirme, PC, Colab, ücretli servis yok.

## EN
Both claim paths previously dereferenced missing recipe/item resources and used unchecked result quantity arithmetic. A paid queue could crash a claim after a resource update and block valid other queues; an equipment constructor also silently truncated a multi-equipment synthetic output to one. A shared validated builder now keeps invalid queues pending while Take All continues valid queues, checks multiplication, materializes exact equipment count, and preflights all outputs for each queue together. Event callbacks remain in the output path. No recipe data or costs changed, no persistence transaction implied.

Real 7.3 Java handlers, manager and inventory fixture baseline 0/6 -> candidate 6/6; existing forge tests 7/7, selected broad 152/152. Equipment test metadata is synthetic and does not assert that a real 7.3 recipe produces several weapons. Native client/resource validation and Mongo save/reload remain explicit acceptance gates.
