# V16 — Guild earned prior reward retry / Lonca kazanılmış dönem ödülü yeniden teslimi

## TR
Baz QA8 6d0dea1575014113fbab83c013a2010fb40e3876. Mevcut doğal profil ve lonca açık izin ayarları değiştirilmedi. Önceki ledger onLogin sadece mevcut günlük/haftalık anahtarı okuduğu için, dönem sonundaki tam kazanılmış ama dolu envanter yüzünden henüz kabul edilmemiş OPEN ödülü kalıcı Mongo kaydı olsa bile sonraki girişlerde hiç denenmiyordu.

Önceki dönemlerden yalnız aynı UID/dönem türüne ait tam hedefi ulaşmış OPEN kayıtları mevcut şema ve tarihe göre sorgulanır. En eski önce, girişte her dönem türü en çok 32 kayıt; mevcut dönem sayacı değişmez. RESERVED, DELIVERED, eksik, gelecek tarihli ve başka UID kayıtları teslim edilmez. Mevcut CAS reserve→complete ve Inventory bütün teslim kabulü aynen korunur; eski dönem ödül bildirimi tarih içerir. Ödül değerleri, kaynak/etkinlik uygunluğu, mevcut günlük/haftalık limitler ve veri şeması değişmedi. 32 sınırı yalnız giriş başına retry yükünü sınırlar, verilen ödülleri artırmaz; kalan tam OPEN ödüller sonraki girişlerde denenir.

**Bellek + gerçek envanter:** Tam günlük/haftalık görev dolu stack nedeniyle önceki dönemde OPEN kaldı. Yer açıp yeni dönemde girişte 15→19 test materyali (mevcut 1+3 advice miktarlarını temsil eden fixture öğesi); eski dönemler DELIVERED; yeni dönemler 0; tekrar yok. RESERVED, eksik, gelecek ve diğer UID kayıtları korundu; aynı gün retry korunuyor. Eşlenik 1/3→3/3. QA8 fidelity geniş paket 1043/1043.

**Gerçek MongoDB 7.0.50, ayrı bulut loopback 29019, izole geçici DB:** Dört ayrı sahipli Mongo süreci, tamamı exit0:
1. Eski kod write, altı gerçek `natural_guild_periods` belgesi, iki önceki dönem tam OPEN, bir RESERVED, bir eksik, bir gelecek, bir başka UID (test exit0).
2. Eski kod read: beklenen iki teslim yerine sıfır (test exit1), DB değişmeden temiz kapandı.
3. Yeni kod read: gerçek Mongo sorgusu ve CAS ile iki tam eski dönem DELIVERED (test exit0), kalan dört belge aynı.
4. Yeni kod verify: Mongo ve JVM yeniden başladı, sıfır tekrar, iki DELIVERED korundu (test exit0).
Gerçek Mongo fixture teslim callback'i rezervasyonu onaylayıp ledger teslim sayar; gerçek oyuncu envanter/mora/AR ödül telemetrisini doğrulamaz. Ayrı bellek fixture gerçek inventory admission kullanır. Her iki parçanın birleşik native oyuncu teslimi, client UI bildirimi, gerçek save geri yüklemesi ve çökme sırasında player/inventory yazımı doğrulanmadı. Mevcut RESERVED belirsizliği otomatik replay yapılmadan korunuyor.
Yerel kullanıcı bilgisayarı, interneti, Colab, gerçek hesap veya quest içeriği kullanılmadı. Üretim kurulum yok.

## EN
A completed OPEN prior guild period with refused inventory admission was never revisited by login after rollover. Query only the same UID/period's fully earned older OPEN receipts (32 per period per login), validate date and full stored state, reuse existing durable CAS/whole admission and show the original period date. No schema migration, reward value, opt-in, event eligibility or earned target change. Current periods unaffected; RESERVED/DELIVERED/incomplete/future/other UID records never replayed.
Matched inventory fixture 1/3→3/3, QA8 1043/1043. Actual isolated Mongo7 four process restart phases write PASS, old read expected FAIL (0 instead of 2), candidate read PASS (two completed), candidate verify PASS (0 replay); owned process exits all0. Real Mongo receipt query/CAS verified separately from real inventory fixture. Full actual player grant, client, cross-resource crash/save recovery pending. The explicit native test is disabled unless `qa.guild.phase=write|read|verify`; run only on owned empty loopback port29019 with an isolated fresh synthetic DB. Never point it at a real save.
Base overlay SHA256 ed6baab51f7f59deda88339c72d3ac4e30f7b2b7f072c4022a1bbb09c7706377; new Ledger blob 66147307587700ef90565f32753b27a525311897, Store 29c460344f20288997cb76b7ee8656077d6d5963; inventory fixture ab162f54226f853f600b717153a0ef727f912217; Mongo fixture a81511b4eaba092d29d096ffbe7dae9a8ac240ca.
