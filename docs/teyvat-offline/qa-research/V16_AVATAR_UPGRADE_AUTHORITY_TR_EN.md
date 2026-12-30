# V16 — Avatar experience authority / Karakter tecrübe ödemesi

## TR
Baz ba364128bdb65678dd460a1c1612396f025ebb51 (QA5; tam kaynak fidelity overlay). Önceki InventorySystem blob 4c7ea24c1d64b865467cff5535ec004d91b452c3.
Normal seviye yükseltmede, mevcut karakter ve seviye sınırı ödeme monitörünün dışında kontrol ediliyordu. Gerçek AvatarUpgradeReq isteklerini aynı envanter monitöründe bekleten fixture, 19→20 tek seviye sınırında iki ödemenin yapıldığını gösterdi (1000→960 Mora). Sonra 1000→980, 10→9 kitap, tek başarılı seviye ve tek seviye sınırı reddi. Monitör beklerken fixture kadrosundan çıkarılan hedef de önce 20 Mora tüketiyor, sonra hiç tüketmiyor.
Her iki ücretli normal API overload'u mevcut Inventory kilidinin içine taşındı; ücretsiz/quest XP yolu, mevcut fiyat, kazanılan XP, yükseltme sınırı, silah/karakter ascension ve önceki değişiklikler aynen korundu. Yeni değer veya ödül yok. Gerçek native handler ve envanter; gerçek item-use action ve sentetik metadata, persistence/stats test sınırı. Eski API sıralı testi, yetersiz Mora, normal sıralı çift istek, kısmi XP birikimi geçti.
Aynı hedef test 4/6→6/6. QA5 fidelity build geniş regresyon 954/954. MongoDB, istemci, gerçek kayıt doğrulanmadı ve kurulmadı. Ayrı QA hesabında normal XP kitabı tüketimi ve yeniden giriş bakiyesi doğrulanmalı. Kullanıcının cihazı, interneti, Colab, oyun dosyaları kullanılmadı.

## EN
Normal paid avatar experience stage validation preceded the inventory monitor. Real concurrent request handlers could debit twice at the cap, or spend against an avatar removed in the fixture while waiting. The narrow wrappers cover paid old/new API only, keeping live membership/cap validation, debit, and application under the same monitor. No data changes, new rewards or prices. Matched tests 4/6→6/6, full QA5 fidelity overlay regression 954/954. Natural client and MongoDB acceptance pending, no production changes.

QA5 overlay SHA256 49d9e00a2ef275c7953f985eec21548c374281a2f317692aac4c5b8641d28753. New source blob 1c47659a31790367fcb7b538a9ccc215070b08fa, fixture blob 791aa3bea54e7b307a17eeb193598399d87b6ecf.
