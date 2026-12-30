# Dungeon first-pass entitlement / İlk zindan ödülü hakkı

## Türkçe

Pristine v7.3.0-16 (`277606a80aa9816413410ce2c2fc96864e98065c`) kaynak ve resmi sunucu JAR'ı üzerinde, gerçek DungeonFirstPass, PlayerProgress ve Inventory ön kabul/virtüel bakiye akışı çalıştırıldı. Orijinal kod önce rewardedDungeons kaydını tüketiyor, sonra bilinmeyen eşyaları süzüyor ve teslim makbuzunu göz ardı ediyor. Bu yüzden kapasite/taşma reddinde veya eksik eşya tanımında ilk ödül hakkı kaybolabiliyor.

Aday yalnız DungeonFirstPass'i değiştirir: mevcut authored preview kayıtlarını eksiksiz InventoryGrantBuilder ile hazırlar; bilinmeyen/uygunsuz tanımda hak tüketilmeden döner. Mevcut ALL_OR_NOTHING kabulünün yetkilendirme geri çağrısı ancak ön kabulden sonra claimDungeonFirstPass'i çağırır. Kabulden önce ret güvenli tekrar hakkı sağlar. İlk yazıdan sonra belirsiz hata durumunda işaret kaldırılmaz; yinelenen ödül üretmemek için muhafazakar davranır. Bu veritabanı atomikliği garantisi değildir. Önceden alınmış haklar yeniden açılmaz. Yeni ödül, miktar, kaynak veya tamamlanma eklenmedi. Mevcut grantMissed yalnız tamamlanmış zindan listesini okur.

Aynı 8 JUnit testi: orijinal **6/8**, aday **8/8** (0 atlanan). Süre 1,896→2,542 sn. 2 kırmızı vaka: Int32 Mora taşması ve eksik Primogem tanımı. Adayda iki vaka da hak ve bakiyeleri korudu; koşul düzeldikten sonra sentetik 10 Mora + 3 Primogem tam bir kez teslim edildi. Kontroller: olağan teslim/tekrar giriş, eski alınmış hak, tamamlanmamış zindanda giriş, yazı sonrası kasıtlı istisna (ikinci teslim yok) ve 2 özgün DungeonFirstPassTest. Test oyuncusunun bakiye yazma, paket ve save uçları bellektedir; gerçek Inventory kabulü/işlemleri ve PlayerProgress işareti çalıştırıldı. Mongo, native oyun, gerçek ödül satırları veya eski hasarlı kayıt onarımı doğrulanmadı.

## English

The pristine v7.3.0-16 source/JAR marks the first-pass reward as claimed before item metadata filtering and inventory admission, ignoring the receipt. A pre-admission refusal can permanently consume an entitlement. Missing metadata can also yield a partial preview grant. The narrow candidate constructs the complete existing preview using InventoryGrantBuilder then uses the existing ALL_OR_NOTHING authorization callback to claim only after admission. Refused preflight can be retried by the existing completed-dungeons login path. Ambiguous post-admission failures retain the claim, deliberately avoiding duplicate grants; this is not a database transaction and does not repair historical claims. No new loot, quantities, completion or access. 

Matched differential **6/8→8/8**, 0 skipped, engine 1.896→2.542 seconds. Actual inventory admission and virtual-currency insertion, actual PlayerProgress state, fixture currency/packet/save sinks. Two failures fixed: currency overflow and missing metadata; on restored conditions the fixture's exact 10 Mora + 3 Primogems is delivered once. Four additional controls and two upstream tests remain passing, including deliberate exception after the first write with no replay. Metadata is synthetic; no native client, actual save/Mongo, protected asset retrieval, or deployment.

Official JAR SHA256: `63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5`.
Source SHA256: `bd98e8e3d2e71d8be3c6fdf074feac29ea45e61db0485f35dc06d46b38f65818`.
Test SHA256: `0f7b5c770fbf9381f287edcaabdf9fa5d0e8a9270a90a2ee0d1147c4c637a2c8`.
Baseline/candidate raw log SHA256: `8b3035a26c58bb5461a15863a0b9aebc30b8d12b20cfcb0146169bf740fdd698` / `5f0ebdb927533a3204037b416491f885ccf1a581a22ef189a60152307772c32c`.

Run with Java21 + official fat JAR and JUnit standalone 6.1.3, upstream ServerResourceFixture compiled separately, candidate source overlay ahead of official JAR, same two test classes `DungeonFirstPassAdmissionTest` and `DungeonFirstPassTest`. Drop the candidate overlay from classpath for pristine control. No full Gradle or native verification.
