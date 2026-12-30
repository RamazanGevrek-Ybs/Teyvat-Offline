# V16 — Handbook exploration reward authority / Macera rehberi keşif ödülleri

## TR
Baz QA7 8a2603a62ecb72cc22a6dd4b5a3f4920ee20e2cc; InvestigationHandbookHelper önceki blob 58ef89c906db0369956d75eab0f68995ce3c9435.
Macera rehberinin görünürlüğü mevcut AR ve open-state koşullarını kontrol ediyordu, ancak hedef ve bölüm ödülü talepleri aynı koşulları kontrol etmiyordu. Kayıtlı keşif noktaları daha düşük AR'da bile reconcile edilerek ödül alınabiliyordu. Ayrıca doğrudan bölüm ödülü istemi, daha önce rehber ekranı yenilenmediyse kayıtlı gerçek keşif ilerlemesini okumuyordu.

Gerçek TakeInvestigationTargetRewardReq / TakeInvestigationRewardReq handler'ları, gerçek envanter ve Player kayıtlı waypoint seti ile:
- AR 5, sentetik AR10 bölüm koşulu: eski hedef ve bölüm ödülü isteği ödüyordu; yeni reddediyor ama keşif sayısını koruyor. AR10 sonrası doğal hak kazanımı ve tek ödül doğrulandı.
- Open-state kapalıyken iki claim reddedildi; açıldığında hak edilen iki ödül verildi.
- Kayıtlı waypoint mevcut, bölüm erişilebilir, rehber sayacı henüz yenilenmemiş: önce ret, sonra doğrudan bölüm ödülü verildi.
- Eksik keşif ilerlemesi ödül üretmiyor. Önceden alınmış ödülün idempotent ACK davranışı korunuyor.
Mevcut isChapterUnlocked koşulu ve mevcut reconciliation kullanıldı. AR eşiği, open-state, ödül veya multiplier değiştirilmedi. Sentetik referans satırları yalnız testte; gerçek oyun verisi veya görev eklenmedi.
Aynı test 1/5→5/5; mevcut 52 payload testi her iki sürümde 52/52; QA7 fidelity geniş regresyon 1017/1017. Gerçek sunucu packet handler ve inventory, sentetik metadata, bellek içi save fixture. Gerçek istemci, MongoDB ve kayıt geri yükleme yapılmadı. Kalıcı hesap/yerel cihaz/Colab kullanılmadı.

## EN
The Adventure Handbook UI used the authored chapter rank/open-state gate, but target and chapter reward handlers omitted it. Saved exploration counts could disclose rewards before eligibility. Direct chapter claims also lacked the existing snapshot reconciliation. Apply the same existing gate to both admissions and reconcile chapter progress before eligibility accounting. No altered reward values, thresholds, multiplier, progression data, or forced tasks.
Matched real handler + inventory fixture 1/5→5/5; archived exact payload suite 52/52 both; QA7 fidelity 1017/1017. Saved waypoint set is real server state with synthetic fixture definitions. Real-client and MongoDB acceptance remain pending, no deployment.
Overlay SHA256 b7e20bfb18f8c1d37aa9973f4bda371cec7fda8e20f0af8b2fab794a4b967fe5; source blob e58cfbbde74f999294f539b9e65c25050b7bc59f, fixture b13467d2c2eab29ec559a7187c1c4967f7a8a734.
