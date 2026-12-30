# Dungeon challenge terminal event / Zindan challenge bitiş olayı

## Türkçe
Pristine v7.3.0-16 `277606a80aa9816413410ce2c2fc96864e98065c` ve birleşik QA6 `361c830c75f71339a823f258c0b747e5b1f367ac` DungeonChallenge.java aynı blob `ed55f362775b68c1d1cdd6eb9eab6a02a7e6c912`. WorldChallenge.done() başarı geçişini yalnız aktif durumda gerçekleştirip DUNGEON_COND_FINISH_CHALLENGE olayını zaten yayıyor. Ancak DungeonChallenge.done() super çağrısından sonra koşulsuz aynı olayı tekrar yayıyor: başlamamış/başarısız stale callback gerçek dungeon başarı koşulunu sağlayabiliyor; doğru başarı da iki olay üretiyor. DungeonChallenge gerçek caller'ları TheaterFight, LeyLineChallengeCombat. Oyun içindeki sıklık veya bu iki modun native akışı doğrulanmadı.

Aday yalnız gereksiz subclass done() override'ını ve zaten tamamen yorum satırı olan settle gövdesini kaldırır. WorldChallenge orijinal bitiş/Fail/Lua/HUD/başarı dispatch'ı tek otorite olur; stage setter/getter ve constructor aynen, yeni ödül/quest/dungeon verisi yok. Doğal challenge başarı yolunu değiştirmiyor.

Aynı 7 JUnit **4/7→7/7**, 0 atlama, engine 1,988→2,475 sn. Üç kırmızı: başlamamış ve fail edilmiş challenge'da doğrudan done callback gerçek eşleşen DungeonManager.isFinishedSuccessfully=true yaptı; geçerli başarı 2 finish olayı. Aday iki geçersiz durumda 0 olay ve false success, gerçek geçerli başarıda 1 olay ve tekrarlı çağrı yine 1. Dört kontrol: WorldChallenge başarı tekrar guard, upstream DungeonGroupClearTest ve DungeonAndChallengeLifecycleTest#finalKillSendsTheResultWithoutAStaleTimerUpdate, #scriptedStopUsesTheLiveChallengeIndexAndTheLuaResult. Gerçek DungeonChallenge/WorldChallenge/DungeonManager/DungeonSystem, Scene event pass-through, sentetik eşleşen condition ve fixture packet sink. Hiçbir native istemci, protected asset, gerçek save, full Gradle veya deployment yok.

## English
Pristine and QA6 DungeonChallenge.java are identical. Base WorldChallenge.done() owns guarded successful completion and sends DUNGEON_COND_FINISH_CHALLENGE; subclass unconditionally sends it again even if the base rejected the inactive/failed callback. The subclass is instantiated by TheaterFight and LeyLineChallengeCombat. Remove only its redundant override and commented-out settlement body; stage API, constructor and base behavior remain. No manufactured completions or rewards.

Matched **4/7→7/7**, zero skipped, engine 1.988→2.475 s. Actual matching DungeonManager became successful after an unstarted or failed challenge's stale done() on pristine; candidate remains unfinished with zero events. Successful subclass challenge emitted twice on pristine, exactly once on candidate even when called again. Four controls remain passing. Actual Java lifecycle and real DungeonManager conditions with synthetic metadata/packet sink. Native client, actual Theater/LeyLine progression, game resources, save/Mongo and full Gradle not verified; no deployment.

Official JAR SHA256 `63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5`.
Source SHA256 `65166082d182b14fdc10791c40e5f1cb21c48c32cd85965c4d39eb36a8e9f8c7`.
Test SHA256 `e221305d1ecd8b55046e06647e2f828e24f7b40c6d27d3577e6c6cb6517485fe`.
Baseline/candidate log SHA256 `7aa5dcf95ad8ddcbccab7dd3db198a886f34fc0dd0aad13532728e1e4bb9c5b8` / `005dd56dd8d1b9f0a03fd6da06c7e685dcfe37c962239a6bd7359ae9d8fb6097`.

Java21 compiler, original package hierarchy + root Lombok config, official fat JAR, JUnit standalone6.1.3 and existing compiled ServerResourceFixture/TestPlayers/TestWorld. Select DungeonChallengeTerminalTest, DungeonGroupClearTest and the two named original lifecycle methods with/without the candidate overlay.
