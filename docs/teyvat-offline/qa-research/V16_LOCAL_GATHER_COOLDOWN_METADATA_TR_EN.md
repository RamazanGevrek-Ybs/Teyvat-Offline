# Local cooldown metadata integrity (TR/EN)

TR: OpenWorldSpawnHelper eski yerel cooldown cache yalnız timestamp saklıyordu. Mongo geçici erişilemezken fallback group refresh id kullanıyordu ve gatherItemId tamamen kayboluyordu. Özel kaynak (999921, 48h varsayılan) 20h sonra yanlışlıkla group default12h üzerinden açılıyor; bir defalık oculus 240h sonra normal cooldown gibi açılıyor. Gerçek upstream code + açıkça null datastore altında reproduces; oyuncunun gerçek DB'sinde outage yaşandığı iddiası değildir.

Minimal çözüm: immutable in-memory record consumedAt, refreshId ve gatherItemId saklar; DB document'dan cache yüklenirken de aynı metadata alınır. Normal DB kaydı/filtreleri, server clock, refresh policy, exact owner/scene/group/config key, group clear, record removal, persistence schema değişmedi. Mongo doc present authority remains existing. Bu **yalnız süreç içi fallback**; Mongo yazma başarısızlığından sonra server restart veya stale existing DB row durumunda yeni garanti yok. DB repair ayrı değerlendirilir.
- Actual Java tests, deliberately no datastore (assertNull): 3/5→5/5. 48h specialty blocked at20h, permanent oculus blocked at240h; 24h daily expires at26h, recent blocked/other owner unaffected, explicit clear deletes local state all unchanged.
- Matched clean+gather precedence panel 179/181→181/181, 43 containers, 0 failed/skipped/aborted. No DB client/network writes, actual save, game download, Colab, or user PC. This covers resource economy and in-memory save consistency, not actual respawn/cooldown proof in live game.

EN: Metadata lost by in-memory fallback causes premature specialty respawn and forgets permanent oculus exclusion during database unavailability. Keep consumedAt, refreshId, gatherItemId together in immutable record; existing DB schema and positive policy unchanged. Real Java no-datastore tests3/5→5/5; matched clean+precedence179/181→181/181. No restart durability or stale-record recovery claim; no deployment.

Source SHA256 4188cfebb5d4f8087cafd157faa0306ed031ecc5f8c622a4be4638692c359c16.
Test SHA256 92d3c269866e52710535a7c8efb809811b055f85c9d353acd8f82c3e096e8e44.
Focus baseline1e594870583240c9ff478511c27005d991d076092d1f699859dbbe0e4a46adef; candidate5c0a05884adb4b862a982585dad2ec6b833efe5f8b418a2d03c299c705f47d57.
Combined baseline f4785956808effc56a3ecefcd3cb6ce3816fc9cb335176b71d38a2924eb65d7e; candidate f66c66a9986f3d2dbdc4d4756588725dcfaa006ac9b10e3a01d2e18678ab35f7.
