# V16 — Daily commission calendar authority / Günlük görev kota ve ödül bütünlüğü

## TR
QA10 baz 9a6cbdfa19dbab469126e891cec09d107dcbfaf1; önceki DailyTaskManager blob 23386eb9d2c53bdc6bec5b80c5fd3f91c66bb0c7. Otomatik günlük görev üretimi yalnız aynı gün eşitliğini denetliyordu. Cihaz saati önceki güne döndüğünde, daha ileri tarihte tamamlanıp ödenmiş görev seti ve Katheryne bonus işareti silinip yeniden üretilebiliyordu. Saat doğru tarihe döndüğünde aynı döngü yeniden yaşanıyordu.

Daha önce kabul edilmiş mevcut sentetik ordinary reward-mapping fixture genişletildi, yeni görev/ödül satırı veya sertifika kimliği eklenmedi. Gerçek DailyTaskManager dört yakın düşman ölümü callback'i, gerçek Katheryne packet handler, gerçek Inventory:
- İlk dört görev+bonus sonrası 10→23 test materyali.
- Önce: saat geri alınıp dört görev ve bonus tekrar ödenebiliyor; tarih doğru güne döndüğünde yeniden ödeniyor, son 49 (26 fazla).
- Sonra: 23 korunuyor, ödendi bayrağı, görev seti ve tarih değişmiyor; önceki günde aktif grup/claim yok; doğru tarihte tekrar ödeme yok. Gerçek sonraki gün dört görev üretimi korunuyor.
- Kalıcı profilin gerçekten boş sertifikalı Mondstadt havuzu olduğu kontrol: eski sıradan board korunuyor, yayınlanmıyor ve active grup boş. Herhangi bir sertifikalı görev eklenmedi. Kalıcı profil admin reset yasağı ve mevcut reward-mapping guard aynen korunuyor.
- Tek otomatik ensureDailyTasksForToday guard; QA admin açık reset davranışı ve bağımsız mevcut bekleyen ödül retry değiştirilmedi.
Eşlenik 5/6→6/6, geniş QA10 fidelity 1083/1083. Tarih sadece fixture override; gerçek cihaz saati değiştirilmedi. Gerçek client/Mongo, kaynak sertifikasyonu ve canlı save kurulum yok.

## EN
Automatic daily board quota considered equality only. Rolling the date backward replaced a paid board and score marker; returning to the original date reopened it again. Existing exact synthetic ordinary reward-map fixture, actual nearby death callbacks, Katheryne handler and real inventory reproduced 10→23 normal, then 49 after rollback and restoration (26 extra). A single monotonic automatic-generation guard preserves the saved date/board/paid marker and existing current-board claim gate. Correct next day still generates. Actual permanent mode with empty certified list remains unpublished and unchanged, no new certified task IDs or data. Existing explicit QA admin reset remains as before.
Matched 5/6→6/6; exact QA10 fidelity 1083/1083, no real client or DB durability proof. No local device, account or Colab access.
Overlay SHA256 e2ea32e8c95a241d05523abba2edf766c5d4c3aec1a8dc530e72719e921cf44d; source blob 1c00ce6791a4d3d8e29ce997a336a811b797fa80; extended exact fixture blob 22a2c4ca0f6c3493314ca60b16d82fdb0da92727.
