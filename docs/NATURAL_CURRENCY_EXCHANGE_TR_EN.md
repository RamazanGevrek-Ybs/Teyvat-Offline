# Natural virtual-currency conservation / doğal sanal para korunumu

**Candidate only / deneysel aday:** exact merged base 54d4b0954e7067cc64471764bcf438d4699cf172. CPU fixtures on isolated cloud, no real player, payment, live database, client, local computer, or credentials. Nothing deployed.

## TR

Mevcut bağımsız sanal para çevrim isteğinde istemcinin bildirdiği maliyet ve kredi bağımsız iki değer olarak kullanılıyor. Yetersiz bakiye denetimi yalnız iki değerin eşit olması halinde çalışıyor. Bu durum doğal hesaba kazanılmamış Primogem eklenmesine veya hatalı çevrimle para kaybına yol açabilir.

Kalıcı/izole doğal QA profillerinde geçen çevrim artık pozitif tam 1:1 maliyet/kredi, yeterli Genesis Crystal, geçerli negatif olmayan bakiyeler ve taşma kontrolü gerektirir. İki PlayerPropertyChangeEvent gerçek olay mekanizmasıyla **herhangi bir bakiye değişmeden önce** denetlenir. Olay reddi, değer/özellik değişikliği veya preflight sırasında bakiye değişimi çevrimi reddeder. Telafi edici ayrı kredi, kısmi geri alma veya tahmini düzeltme yapılmaz. İki kesin değer prepare edildikten sonra mevcut Player kaydı yazımı ve native özellik paketleri kullanılır. İstek tekrarları para yaratmaz: yalnız mevcut kaynak miktarı kadar çevirim mümkündür.

Wish ekranının birleştirilmiş alışveriş isteği mevcut sunucu tarafından hesaplanan 1:1 oranını korur ve çevrim reddedilirse mağazaya geçmez. Geçerli çevrimden sonra normal mağaza satın alma akışı aynen kullanılır; mağaza başarısız olursa önceki tasarım gibi çevrim ayakta kalır. Çevrim dışındaki alışveriş, mevcut mağaza maliyet/ürün mekanizması ve normal QA/default davranışı değiştirilmedi. Gerçek ödeme yoktur.

Sınır: envanter ve Welkin nesne kilidi altında bellek içi çift bakiye değişikliği test edildi. Normal asenkron Player yazımının ACK/çökme dayanıklılığı ve diğer eşzamanlı süreç/nesnelerdeki yazımlar doğrulanmadı. Welkin kapalıyken sıradan Player save işleminin bu kilide uyması da garanti edilmiş değildir; bu aday tek başına kalıcı Mongo işlemi sertifikası değildir. Plugin'in kendi bağımsız yan etkileri geri alınmaz. Doğal hesabı kurmadan iki bakiyenin kayıt yedeği, oturum değiştirme, eşzamanlı erişim ve süreç öldürme senaryolarında kesin toplam korunumu ayrıca test edilsin.

## EN

The independent currency conversion request uses separate untrusted cost and credit values and only checks insufficient balance when the two match. The natural profile now requires positive exact 1:1 conversion with sufficient funds and bounded balances. Both native PlayerPropertyChangeEvent hooks are preflighted before either balance changes; a veto, adjustment, or intervening balance change rejects the entire conversion, without compensating grants. Approved exact values are staged under the inventory and Welkin object locks, existing Player save is requested, and native property notifications follow.

The combined wish-shop request continues deriving one Primogem per Genesis Crystal, aborts before the shop on rejected conversion, and delegates the accepted purchase to the existing native shop handler. Existing post-conversion purchase-failure semantics remain unchanged. Default/ordinary QA behavior is unchanged.

No Mongo, real client, real payment or production deployment. In-memory preflight/mutation conservation does not prove durable atomicity: ordinary asynchronous Player saves need not acquire the Welkin lock when that experiment is disabled; cross-object/process races and crash recovery remain acceptance gates. Plugin side effects are neither rolled back nor duplicated by the transfer. The normal shop debit/credit machinery is not redesigned here.

## Evidence

- Parent direct exchange blob 878fa4facd492008ae6197688918059693c3ee20 and combined purchase blob c5d887626ecd93cea0813945c8750a4c6e0c18b3 matched exact GitHub source.
- Java 21 production overlay compilation passed.
- Actual protobuf request handlers and real PlayerPropertyChangeEvent dispatcher through synthetic listener: baseline 3/7 vs candidate 7/7. Controls: positive exact conversion, repeated request, insufficient/mismatched/invalid request rejection, credit overflow, debit/credit cancellation or adjustment, ordinary valid conversion, native combined wish-shop material purchase and early conversion rejection.
- Regression: 24/24 across the 7 new tests, existing shop ledger deadlines, persistent benefits, Welkin. No real database or native resource/client acceptance.
86dfc682fc7f147bd6a0ae58625b41a468675da30f186c55f65d8fcb1ba2ce4c  v16-natural-currency-exchange-20261230/baseline.log
4b8f2fd7b33159f296bd12975bdff3143cfd81f795dcf19bd73e8982a2a24ccf  v16-natural-currency-exchange-20261230/candidate.log
bcb4c814724666682d8bef7871670cc4a827a9ec9534d0855dd9c7b6ac7fde64  v16-natural-currency-exchange-20261230/regression.log
