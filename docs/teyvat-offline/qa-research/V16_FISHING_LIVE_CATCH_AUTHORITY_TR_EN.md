# Fishing live-target authority / Balık tutma canlı hedef doğrulaması

**Status:** matched actual server-handler fixtures and candidate4 regression passed, native fishing/client and real save/reload pending. Not deployed.

## TR
Gece aday4 kaynak `d27293c61438a34e044a384ddc90392761ccab78` ile upstream v16 `277606a80aa9816413410ce2c2fc96864e98065c` içinde FishingManager aynı blob `3dd2369c13bdc64bc78a0cfa72535b45c5e305a4`. Eski beginBattle yalnız seçili balığın sahnede olup olmadığına bakarak havuz artık yoksa bile yem harcayabiliyor. endBattle, daha önce seçilen balığın/havuzun sahnede gerçekten varlığını yeniden doğrulamıyor; sahne değişmiş, balık silinmiş veya havuz unload olmuşken gecikmiş başarı bildirimi ödül, yakalama kaydı ve görev olayı üretebiliyor. Bu bir gerçek oyuncu exploit raporu değil, gözlenen gerçek sunucu yöntemi fixture farkıdır.

Dar değişiklik: beginBattle ve endBattle için aynı sahne nesnesi, havuz/selected EntityFish nesne kimliği ve sahnenin gerçek entity registry üyeliği tekrar doğrulanır. Eski hedef için yeni yem harcanmaz, ödül/catch ledger/quest/Lua olayı üretilmez; aynı havuz yaşıyorsa ready/reset, havuz yoksa normal exit. Geçerli aynı balık/aynı havuz yakalaması ve ikinci ardışık result reddi korunur. Native QTE sonucu, bait timing, drop rates, pool respawn, client hareketi ve görev tanımı değiştirilmedi. Bu kontrol gerçek istemcinin QTE sonucu içeriğini doğrulamıyor; tam eşzamanlı farklı oyuncu catch/scene removal yarışı için ayrı concurrency tasarımı gerekir. Guild fishing progression'ın doğrulanabilir ayrı kanıtı değildir.

Fixture gerçek HandlerFishBattleBeginReq, HandlerFishBattleEndReq, FishingManager, Inventory bait debit/reward credit ve FishPoolRecord; seçili balık/phase sentetik fixture ile hazırlanır, gerçek handler begin ile BATTLE'a geçer; host saat değiştirilmez. Script callback sayılır, DB save no-op fixture. Eski 1/5 -> aday 5/5 hem resmi v16 hem gece aday4. Havuz silinip begin: eski yem 10->9, yeni 10->10. Begin sonrası balık silinmesi, havuz silinmesi, sahne değişmesi: eski balık stoğu 5->6, yeni 5->5, catch kaydı ve script olayı yok. Geçerli canlı hedef: 5->6, ledger 1, fish entity kaldırılır, tekrar aynı sonucu ödülsüz reddeder. Mevcut FishingDataTest 4/4.

Aday4 arşiv SHA256 `bc63f60aa98fe7e5c03954633c10782ef5f075ac2bd7856dd900892f5f75e5cf`, resmi v16 JAR SHA256 `63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5`. Birleşik aday4 overlay + bu tek sınıf: 526/526 seçili test (517 önceki + 9 fishing), 0 hata. Tam Gradle veya native test değildir.

Native QA: ayrı hesapta yakalama/bait harcama, kaçan balık, başarılı yakalama, bag limit, bölge değişimi/fishing exit, relog ve 72 saat stock kayıtları; gerçek istemci QTE ve DB restore ayrıca doğrulanmalı. PC, Colab, ücretli kaynak, oyun dosyaları, canlı kayıt kullanılmadı.

## EN
The old handler could consume bait with a despawned pool and award a catch against a stale selected fish, pool or scene before the next tick noticed the transition. The narrow change revalidates exact live scene and entity registry identities at battle start/end before debiting or awarding. The valid catch route is preserved. It does not establish native QTE authority or atomicity between simultaneous players; those require separate work.

Actual packet handlers, bait debit, reward inventory, catch ledger and script call fixture: baseline 1/5 -> candidate 5/5 on both official v16 and candidate4. Stale begin 10->9 vs 10 unchanged; stale success 5->6 vs 5 unchanged with no catch record; real present fish still grants once. Existing fishing 4/4. Candidate4 combined full selected regression 526/526, all green. No production save/client/DB use; native UI and persisted stock reload pending.
