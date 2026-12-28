# Investigation cooldown persistence / Araştırma yaratığı bekleme kaydı

**EN.** Existing `InvestigationSpawnHelper` serializes the shared cooldown map directly into `data/investigation_elite_respawn.json` using a truncating write. Interrupted/repeated writes can lose the previous valid file. The replacement serializes writes and their snapshots, writes complete JSON to a same-directory temporary file, forces its file contents, then requests atomic replacement. If atomic move is unsupported it fails and logs through the existing caller, rather than silently truncating the previous file. JSON keys/values and the twelve-hour rule remain unchanged. This is durability hardening, not a claim that crashes cannot lose a last update; parent directory fsync and per-player cooldown redesign are outside scope.

**TR.** Eski `InvestigationSpawnHelper`, paylaşılan bekleme tablosunu direkt önceki JSON'u kısaltarak yazıyordu. Kesinti veya eşzamanlı yazma önceki geçerli kaydı kaybettirebilir. Yeni yardımcı tüm yazımları sıraya alır; aynı klasörde geçici dosyaya tam JSON yazar, dosya içeriğini diske zorlar, atomik değiştirme ister. Desteklenmezse eski dosyayı kısaltmak yerine hata verir. JSON biçimi ve 12 saatlik mevcut süre değişmedi. Tam güç kaybında son güncellemenin kesin korunacağı ya da oyuncu bazında yeni bekleme sistemi iddia edilmez.

- Existing source risk identified by inspection; no simulated crash of the old writer claimed.
- Tests 3/3 PASS: round-trip replacement, 32 concurrent updates, failed replacement cleanup.
- Command: `./gradlew test -PskipHandbook=1 -PexcludeTags=integration,pending73 --tests '*InvestigationKillStoreTest'`.
- Real client and restart playtest pending: hunt a known group, relog, restart, verify timer and other groups.
