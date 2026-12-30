# Natural + clean story candidate — exact integration report (TR/EN)

## TR — 30 Aralık 03:40 TRT
Ayrı QA entegrasyon dalı. Gerçek iki-parent merge e2162a337d1927608f246e3034e949027f79f632; doğal no-skip 142d2a8 ve temiz aday7 c7bd327. Orijinal v16 277606a tabanı ve iki önceki dalı geri dönüş için saklanmıştır. Kaynak ağaç karşılaştırması: temiz aday 61 üretim dosya farkı, doğal aday55; 46 üretim değişikliği doğal ağaçtan farklı, 8 çakışan dosya; kaynak/asset/data farkı 0. 124/124 seçilen GitHub blob doğrulaması.

Sekiz çakışma bağımsız incelendi ve Java21'de birlikte derlendi (19 yeniden derlenmiş sınıf):
- QuestManager, GameMainQuest, Scene, ScriptLib: üç-yol merge birebir temiz aday kaynakları; doğal dalın ilgili önceki düzeltmelerini zaten içeriyor.
- Player: doğal Welkin/lonca davranışları + temiz relog/geçici dünya konumu.
- ResinManager: doğal satın alma sınırı + sadece fiili krediye göre zamanlayıcı.
- CombineManger: tam çıktı kabulü/ödeme + başarılı üretim sonrası lonca hook.
- GadgetGatherPoint: gerçek kabul edilen öğe sonrası cooldown kaydı ve sonra lonca hook, önceki kabul kaldırılmadı.
Odaklı 69/69 merged fixtures. Tam union 146 benzersiz sınıf seçicisi + 2 legacy bağımsız yöntem; önceki 615 temiz, 521 doğal panelin çakışan testleri tek kez. Nihai önceki fixture'ların doğru sürümünü kullanan artifact **846/846**, 0 failed/skipped/aborted; ayrıca doğal BP 13/13. Test yardımcı classpath'lerinde resmi/iki overlay üretim sınıflarıyla çakışma sayısı 0; gerçek birleştirilmiş archive çalıştırıldı. 176 class-only sınıf, 823280 B, SHA256 `54e683fe09af2cec36233cf44472291c61feb8aa555e74a086be3ae5e17fea64`.

**Açık test borcu:** İlk geniş union 848/849; eski Theater DailyTaskEligibilityTest varyantı, eksik reward mapping ile eski günlük görev tahtasının korunması bekleniyor ama mevcut ordinary v16 yolu 4 görev oluşturuyor. Önceki doğal panelin gerçek v16 test sınıfı kullanılarak exact union tekrarlandı, eski test sonucu saklandı. Bu kusur ayrı araştırmada, otomatik ödülsüz görev oluşması potansiyeli somut, fakat kalıcı sertifikalı allowlist mevcut guard ile boş olduğundan doğal hesaba yayınlanmadı. Bu test başarı olarak sayılmadı; 40 eski pending73 offering test borcu da aynen açık. Önceki kaynak bağımlı iki drop testi hâlâ açık.

Log SHA256 first mixed fixture `7d989a736858476b34808721a0a970628f30b94d0081eae67f549ba791c91206`, exact union `8e52b5d6e356c9b5faadeda8296a44d1a2bf8f381dd5a08cb675cf613d70f2cf`, natural BP `5139f13177458b1ccde00973542ce7f99f46f4f91bd9f0fe5e4b31cc953e1d6d`.

Bu gece hazırlanmış doğal profil, gerçek kullanıcıya kurulan sürüm değildir. Önceki native hesap HTTP/Mongo ve sentetik restore testleri yeni birleşik JAR için tekrar edilmedi. Gerçek istemci, QA ilk save/relog, oyun mekanikleri, doğal komisyon, Welkin ve guild native kabulü, exact taş/eskort ve yedek/geri yükleme ayrı gereklidir. Kalıcı gerçek hesap oluşturulmadı, gerçek save'e dokunulmadı, PC kapalı. Gelecek banner kadrosu veya kimlik bilgisi açıklanmadı.

## EN
Genuine two-parent integration: natural no-skip and clean story candidate7. Eight independently reviewed overlapping production files, four already exact clean supersets, four reconciled to preserve natural policy/guild hooks and clean safety. 124/124 tree blobs verified, no game data/resource changes. Exact archive ran 846/846 distinct union fixtures +13/13 natural BP; fixture classpath has zero production class overlaps. Initial alternate older Theater fixture 848/849 uncovered ordinary daily mapping issue, not hidden or counted as pass; follow-up underway. Legacy pending73 offering and two resource-dependent drop tests remain separately open. No native client or persistence acceptance for this new binary. No deployment or actual account modifications.