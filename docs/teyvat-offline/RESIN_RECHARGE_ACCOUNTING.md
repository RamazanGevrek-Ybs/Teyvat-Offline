# Offline resin accounting / Çevrimdışı resin birikimi

**EN:** Player property updates can be cancelled or adjusted by `PlayerPropertyChangeEvent` (or rejected by bounds). `ResinManager.rechargeResin` advanced all scheduled intervals even if no resin was admitted. Tests simulate the real property API's rejection and partial acceptance. Both failed before: timer moved despite no credit, or two intervals consumed for one credit. After the fix the timestamp advances only for successfully credited due units, and rejected grants remain retryable. Existing stale over-cap timer behavior is unchanged. `PersistentBenefitsTest` 5/7 → 7/7 passed. No price, cap, refill interval, gameplay rewards, or paid system was altered.

**TR:** Oyuncu özellik güncellemesi etkinlik veya sınır yüzünden reddedilebiliyor ya da miktarı değişebiliyor. Resin yenileme kodu buna rağmen bütün bekleme süresini tüketiyordu. Kontrollü iki testte reddedilen ödül ve kısmen verilen ödül zamanı eski kodda yanlış ilerledi. Düzeltme sonrası yalnız gerçekten verilmiş ve zamanı gelmiş resin birimleri kadar süre ilerler, kabul edilmeyen işlem tekrar denenebilir. Mevcut cap ve fiyat değişmedi. `PersistentBenefitsTest` 5/7 → 7/7. Gerçek istemcide çevrimdışı süre, cap ve satın alma akışı ayrıca test edilmeli.

Run: `./gradlew test -PskipHandbook=1 -PexcludeTags=integration,pending73 --tests '*PersistentBenefitsTest'`.
