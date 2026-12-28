# Fallback spawn reservations / Fallback spawn rezervasyonları

**EN.** In v7.3.0-15, `Scene.checkSpawns` clears dead entries when their grid blocks leave the loaded set. But `killEntity` removes the entity first, so the later live-entity removal loop never sees its remaining `spawnedEntities` reservation. A dead fallback spawn can therefore remain reserved forever in that scene instance after leaving and returning. The synthetic regression creates the exact post-death state and unloads its block: old code clears the dead marker but leaves the reservation (FAIL); patched code releases both in the departing block (PASS). Still-loaded blocks are untouched. This preserves the existing fallback policy; it does not implement official respawn intervals, nor change Lua-scripted spawns, elite cooldowns or boss flowers.

**TR.** `Scene.checkSpawns`, bölgeden ayrılırken ölü işaretini temizliyor ancak yaratık önceden sahneden kaldırıldığı için canlı varlık listesindeki silme döngüsü artık onu göremiyor. Spawn rezervasyonu aynı sahnede sonsuza kadar kalabiliyor. Sentetik test bu durumu üretip bölgeyi boşaltıyor: eski kodda rezervasyon kalıyor (FAIL), düzeltmede ölü işaretiyle birlikte kalkıyor (PASS). Yüklü kalan bloklara dokunulmuyor. Bu, resmi yeniden doğma sürelerini veya scriptli/boss davranışını değiştirmez.

- Pinned upstream: `d39e7352260b8962eec408096401da895a0aa840`.
- Test: `FallbackSpawnReservationTest`, before 0/1, after 1/1, no skip.
- Command: `./gradlew test -PskipHandbook=1 -PexcludeTags=integration,pending73 --tests '*FallbackSpawnReservationTest'`.
- Real client validation pending: leave/return, no duplicate monsters, normal drops, coexisting groups and relog.
