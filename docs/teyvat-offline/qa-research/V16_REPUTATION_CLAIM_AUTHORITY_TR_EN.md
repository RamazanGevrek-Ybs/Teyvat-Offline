# V16 — Reputation claim authority / İtibar ödülü kayıt güvenliği

## TR
Baz 361c830c75f71339a823f258c0b747e5b1f367ac (QA6 fidelity). Şehir ve kabile itibar ödüllerinde, aynı seviyenin/bitmiş görevlerin ödülünü almadan önceki kontrol envanter monitörünün dışındaydı. İki eşzamanlı istek çift ödül verebiliyordu. Ayrıca birden fazla görev ödülünün içinden eksik ödül satırı atlanıyor, teslim edilmeyen görevin işareti de tüketiliyordu.
- Gerçek TakeCity/TribalReputationLevelRewardReq ve TakeCity/TribalReputationParentQuestReq handler'ları, gerçek envanter ve QuestManager içinde izole edilmiş sentetik bitmiş görev kayıtları ile test edildi. Gerçek görev ilerlemesi taklit edilmedi/kurulmadı, fixture yalnız ödüle uygun state sağlar.
- Aynı anda seviyeyi alan istekler önce 10→16, sonra 10→13. İki görevin eşzamanlı toplu isteğinde önce 7'şer ekleniyor, sonra 7 toplam bir kez.
- Eksik ikinci ödüllü toplu istek önce 3 malzeme verip her iki işareti tüketiyordu; sonra 10 malzeme ve iki alınmamış görev korunuyor. Eksik satır fixture'a geri verildiğinde 7 toplam ödül ve iki işaret bir kez; tekrar ödeme yok.
- Şehir/kabile level ve quest claim doğrulama, teslim ve işaret güncellemesi mevcut Inventory monitöründe; ortak give her ödül satırı ve öğesi mevcut/pozitif ve aritmetik taşma yoksa ödeme yapıyor. Eksik veya boş satır bütün toplu talebi bekletir. Oyuncu geçerli olanı ayrı isteyebilir. Mevcut ödüller, görev şartları ve ekonomi değerleri değişmedi.
- Hedefli 1/7→7/7; QA6 birleşik regresyon 993/993. Gerçek protokol ve envanter; sentetik metadata; kayıt/DB fixture sınırı. Gerçek istemci ve save restore doğrulanmadı. Kalıcı hesaba kurulum, kullanıcı PC/Colab/oyun kaynakları yok.
- Kapsam dışı: Şehir haftalık request onQuestFinished yolu ayrı bir erken işaretleme sorunu taşıyor. Bu yolda gerçek görev bitiş callback'i sonrası güvenli ve kalıcı retry tasarımı gerekir; bu yama bunu çözülmüş göstermiyor. Bounty/exploration kapsamı değişmedi.

## EN
Actual city/tribal level and parent-quest claim handlers could double-grant overlapping requests; a missing reward row was silently skipped while all requested quest markers were consumed. Existing inventory monitor now encloses both claim types; full reward preflight stops incomplete batches. Recovery delivers once when the missing fixture mapping is restored. No eligibility bypass, new rewards, forced real quest completion, or changed economics.
Matched 1/7→7/7, exact QA6 fidelity overlay 993/993. Actual server packet handling/inventory tested with synthetic reward and finished-state fixture, persistence stub. Native/MongoDB acceptance remains pending. Weekly request completion payout is a distinct unresolved early-claim-marker problem.
Base overlay SHA256 bdb95d6d37a146ca28f442819f525315baa8a41eae1787e06e6da255382c8a8f. New City blob 5c6824eabe2e8af16d3fd321db9d9071d6b14b21, Tribal 15290ecdece4357c5d3c3a233ae7b5a9940e66da, fixture 11414255f4d3550792fbda26b355c87cebb564e3.
