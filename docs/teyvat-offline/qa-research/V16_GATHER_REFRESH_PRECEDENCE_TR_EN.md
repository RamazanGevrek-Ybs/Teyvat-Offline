# Gather refresh metadata precedence (TR/EN)

TR: Doğal kaynak toplama/yeniden oluşma döngüsü için bir ortak lookup hatası. OpenWorldSpawnHelper.resolveGatherRefreshId, exact point metadata yoksa tek map taramasında daha az özgül item ID eşleşmesini hemen döndürüyor; sonraki exact gadget metadata hiç okunmuyor. Aynı oyuncu kaynak türünde farklı map iteration sırası yanlış respawn policy seçebilir. Sentetik GameData map ile gerçek upstream method reproduces: önce item fallback999932, sonra exact gadget999930 (normalize999900); eski method999932, aday999900. Kullanıcının gerçek kaynaklarında bu çakışma ölçülmedi.

Minimum fix: ilk uygun item fallback saklanır, exact gadget araması tamamlanır; exact point önceliği, eski ilk item fallback sırası, normalize ve metadata bulunmayan heuristics değişmez. No new time/respawn rate constants, no reward or save change. 
- Odaklı actual Java test 4/5→5/5, 1 expected red. Exact point precedence, fallback-only, invalid refresh and null/missing metadata pass both. 
- Aynı clean story guard 164 test + 5 yeni + 7 upstream passive group refresh lookup: 175/176→176/176, 42 containers, 0 skip/fail/abort. No full Gradle, native gather cycle, DB cooldown test or deployment.
- Bu bir doğrudan açık dünya mekanik guard; Archon/escort/stone ana önceliği korunuyor, native acceptance beklenirken bağımsız unblocked work. 

EN: Exact gadget lookup must outrank an earlier item-id fallback independent of iteration order. Actual Java method with synthetic metadata baseline4/5→5/5, clean matched175/176→176/176. Existing point lookup, first fallback and normalization retained. No claim of an observed real data collision, respawn timing change, native result or deploy. 

Source SHA256 2b6e61124f04080dd7950877247f58ce703e2a9fba81c3ca2e092c450ab3d872.
Test SHA256 e46e709db3ac176ed781aafdb7a9631a773927581722d63334657c7a2d29f3e1.
Focus baseline ea574300fc805c2da3910ac08bf8a89050994a60705a825b36b9b8003254f3a6; candidate 7a8b5793d6f16542220051e757ac895178452b6feee087fb3a11c287826c9f69.
Combined baseline 3cba6707c04bd06cab33429e1aa23828a9fb579f813e5579dabd6dd38a541199; candidate 4c5321f481a023ba1dacba31f7c457799dd31010c60de59c34501487aebb7d1d.
