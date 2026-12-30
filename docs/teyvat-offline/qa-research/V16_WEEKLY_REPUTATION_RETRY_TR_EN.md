# V16 — Weekly reputation request retry / Haftalık itibar görevi ödül kayıt güvenliği

## TR
Baz 0a7fc8e8dc56bb31579d8ee5c53a247a81a0da1c: QA6 fidelity + önceki şehir/kabile itibar ödülü düzeltmesi. CityReputationManager önceki blob 5c6824eabe2e8af16d3fd321db9d9071d6b14b21.
Gerçek onQuestFinished callback'i, ödül verilemese bile kabul edilen haftalık görevi kaldırıp alınmış olarak işaretliyordu. Ayrıca parent görev tamamlanması doğrulanmadan callback ile ödül verilebiliyordu. Yeni akış, gerçekten bitmiş parent quest ve önceden kabul edilmiş talep şartını kontrol eder, teslim başarısızsa kalıcı acceptedRequests işaretini korur. NPC itibar sayfasının gerçek GetCityReputationInfoReq handler'ı ve girişte kullanılan sendLevels yolu, eksik kaynak veya dolu envanter sonradan düzeldiğinde bekleyen görevi yeniden deniyor. Ödeme ve işaret aynı mevcut Inventory monitöründe; tamamlanmış ama ödülü bekleyen görevin iptali reddedilir; tamamlanmamış normal iptal devam eder.
- Eksik ödül haritası: önce talep kayboldu, sonra bekledi; harita onarılınca gerçek NPC handler'ı 10→13 materyal verdi, ikinci denemede değişmedi.
- Dolu envanter: 20 adet sınırında ödül verilmedi; 5 adet harcandıktan sonra girişte kullanılan sendLevels yolu 15→18 verdi; tekrar yok.
- Tamamlanmamış parent callback/NPC/giriş: ödeme yok.
- Bitmiş bekleyen görev iptali artık reddediliyor; normal bitmemiş iptal korunuyor.
- Bekleyen state Gson round-trip ve yeni haftadan sonra da korunuyor, doğal NPC sorgusuyla bir kez ödeniyor.
- Eski geçerli callback tek ödül davranışı korundu.
Hedefli aynı7 test: 2/7→7/7; QA6+önceki reputation fix tam gerileme 1000/1000. Gerçek handler, QuestManager, envanter; bitmiş/tamamlanmamış parent kayıtları ve mapping sentetik fixture. Gson sadece kayıt şekli doğrulaması, gerçek Mongo restore değil.

Bu mevcut acceptedRequests→finishedRequests kaydını güvenli normal retry için kullanır; yeni durable journal/DB transaction eklemez. Başarılı envanter yazımı ile player.save arasındaki süreç çökmesi belirsizliği hâlâ mevcuttur; otomatik geçmiş ödül tekrar basılmaz. Önceden yanlışlıkla finishedRequests olarak işaretlenmiş kayıtlar yeniden verilmez. Gerçek DB/crash ve native müşteri kabulü bekleniyor. Kullanıcı cihazı, gerçek save, oyun varlıkları veya Colab kullanılmadı.

## EN
Base prior city/tribe claim fix (QA6 plus both source classes). The real weekly completion callback retired accepted request records on failed delivery and trusted the callback without checking completed parent state. The existing accepted marker now remains pending, with genuine finished-parent validation and retry through the actual city reputation officer query and login notification path. Cancellation of completed pending requests is blocked; ordinary incomplete cancellation unchanged. Actual handler and inventory tested, synthetic quest records. Matched 2/7→7/7; full prior union 1000/1000. JSON round-trip and new-week retry verified in fixture, not database durability. Existing inventory-delivery/player-save crash boundary remains; no new durable receipt journal or migration, no regrant of previously marked paid requests. Native and MongoDB acceptance pending, no deployment.

New City blob 5b9b50313502955129cabd39d08ab98e4ce89b3b, fixture 89a3a3500774f2f4cd1aa60605d3106d3ee8bf0d. Underlying QA6 fidelity overlay SHA256 bdb95d6d37a146ca28f442819f525315baa8a41eae1787e06e6da255382c8a8f.
