# Natural resin purchase / doğal reçine satın alma bütünlüğü

**Experimental candidate only, not deployed.** Exact QA6 parent 361c830c75f71339a823f258c0b747e5b1f367ac, ResinManager.java blob c6074af66c1bca5f59b44051c5a34f32e38db71b. No real player, client, DB, payment, credentials, local PC, or downloads.

## TR

Normal reçine satın alma önce Primogem harcıyor, günlük alım sayısını artırıyor, sonra void addResin(60) çağırıyor. Önceki düzeltme gerçek property yazımı reddedilirse addResin'in timer'ı yanlış tüketmesini engellese de satın alma çağrısı hala başarılı dönebiliyor; oyuncu Primogem ve günlük hak kaybediyor. Native hard property upper bound=2000 (doğal 200 yenilenme sınırı ayrı bir şeydir), ayrıca native RET_RESIN_EXCEED_LIMIT ve RET_RESIN_GAIN_FAILED vardır.

Kalıcı/izole doğal QA satın alımı önce gerçek property kapasitesi ve yeterli parayı doğrular. İki gerçek PlayerPropertyChangeEvent, maliyet ve +60 reçine için **bakiyeler/sayaç değişmeden önce** çağrılır. Reddedilmiş/değiştirilmiş olay veya ön kontrolde değişen bakiye/sayaç reddedilir. Sonrasında sadece iki kesin değer ve günlük sayaç hazırlanır; gerçek yenilenme timer kuralı, eski fiyat basamağı, altı alım limiti, hint ve protokol yanıtı korunur. Başarılı doğal alım mevcut Player save yolundan kaydedilir. Kısmi telafi/refund kredisi yapılmaz. Normal QA/default ve diğer reçine harcamaları/satın alma ile ilgisiz ödül claim yolu değiştirilmedi.

Sınır: doğal 200 yenilenme kapasitesi, 2000 hard property kapasitesi olarak yanlış yorumlanmamalıdır; aday doğal kullanıcıya ekstra reçine vermez. Bu in-memory doğrulama gerçek Mongo çökme/ACK dayanıklılık sertifikası değildir. Inventory ve Welkin kilidi altında işlem hazırlanır; önceki ResinManager->Inventory kilit düzeni korunur, mevcut ters çağrıların eşzamanlılık riski ayrı gerçek test ister. Sıradan asenkron Player kaydı her durumda aynı Welkin kilidini kullanmayabilir. Başarısız yazım sonrası telafi kredisi yapılmadığı için çift ödül oluşturacak geri alma yoktur. Native istemci, crash/reload, iki oturum, gerçek veri ve concurrency kabulü bekliyor.

## EN

Ordinary BuyResin first debits Primogems and increments daily count, then invokes a void +60 resin grant. If the actual property hard limit or native property event rejects/adjusts that grant, the previous code can report success after charging the player. The existing 200 regeneration cap is distinct from the supported 2000 resin property maximum; native limit/gain-failed retcodes exist.

The natural-only purchase path checks hard property room and funds first, preflights both actual native property-change events before mutating either balance or daily count, and rejects any cancelled/adjusted/intervening state. Accepted exact values and count are staged together, native price ladder, six-purchase limit, timer behavior and packets retained, existing Player save requested. Default QA purchase and other resin/claim mechanisms unchanged. No compensating credit or fabricated reward. This is in-memory acceptance, not DB crash/concurrency proof; existing manager-to-inventory lock order and possible reverse paths remain an acceptance limitation, and ordinary async saves may not acquire the experimental Welkin lock.

## Evidence

- Exact QA6 reproducible artifact, Java 21 overlay compilation passed; no hierarchy/Lombok changes.
- Actual BuyResin handler, native PlayerPropertyChangeEvent dispatcher, real Player property maps and inventory; synthetic item metadata only.
- Baseline 3/6 -> candidate 6/6. Baseline failures: hard property cap debit, native event rejection/adjustment, missing explicit save on accepted natural purchase. Valid 50/100 ladder, +60, under-regeneration timer preservation, above-cap timer clear, exact hard-cap equality and ordinary QA controls retained.
- Candidate combined selected resin recharge, persistent benefits and Welkin panel: 30/30 PASS.
- Authorized native Combine/Material/Compound metadata unavailable in the cloud checkout; speculative recipe restrictions not applied.
20d89bee613405712a34f46be298589c426950956ba1f23274ae2ff8fd185e02  v16-natural-resin-purchase-20261230/baseline.log
d1b9b5363d67f5aee534ef2518728c12f4b18e7cbfa31a976ebacd4440bcefcb  v16-natural-resin-purchase-20261230/candidate.log
1c3c8211673d797aa1729c67fc01a88a4f7c03e87cad8dcfc15c488e15e13778  v16-natural-resin-purchase-20261230/regression.log
