# Deferred global quest variable receipt / Ertelenen genel görev değişkeni kaydı

Base: `361c830c75f71339a823f258c0b747e5b1f367ac` QA6; production commits `2f1f2bd`, `94fbc73`, `0b3f874`; test `5388d53`. **Isolated server candidate only, not deployed.** No story text, client, downloaded assets, real account or Mongo daemon used.

## Türkçe

Depodaki `src/main/resources/quests/restored_execs_6_5.json` belgesinde 118 SET ve 1 INC global değişken eylemi bulunur (begin/finish/fail). Gerçek eylem satırları 102401 (`10009=5`), 102402 (`10009=0`) ve 7380401 (`23042 += 1`) testte doğrudan kaynak JSON'dan ayrıştırıldı. QuestSystem gerçek ertelenmiş yürütücüsü, QuestManager gerçek oyuncu haritası güncellemesi ve QuestGlobalVarNotify gerçek paket serileştirmesi çalıştırıldı; oyuncu/üst görev ve save alıcısı sentetik. Önceki kodda değer bellekte ve pakette değişse de eylem tarafında oyuncu save çağrısı yok; önceki snapshot eski kaldı. Bu gözlem gerçek DB veya gerçek yeniden giriş kanıtı değildir.

Üç eylem sınıfında (SET/INC/DEC) mevcut geçerli değişiklikten sonra bir adet oyuncu save çağrısı eklenir. SET çoklu çiftlerinin tamamı tek kayıt çağrısından önce uygulanır; mevcut olay ve bildirim sırası, sayısal işaret aritmetiği, ayrıştırma ve geçersiz SET reddi değiştirilmez. DEC için bu JSON'da doğrulanmış authored satır bulunmadı; yalnız mevcut aynı aile kodu ve sentetik işaret kontrolü test edildi. QuestManager, NPC, ödül, görev bitirme ve diğer global değişken çağırıcılarına dokunulmadı. Bu ek çağrı asenkron yazıcının disk dayanıklılığını veya olay/persist atomikliğini garanti etmez; normal kapanış ve gerçek izole DB/relogin ayrıca sınanmalıdır.

## English

The restored quest action file contains 118 SET and one INC global-variable actions. Tests parse actual rows 102401, 102402 and 7380401 directly, dispatch through the real asynchronous QuestSystem, invoke the real QuestManager mutation, decode the actual QuestGlobalVarNotify packet, and capture a synthetic player's save snapshot. Before the patch the in-memory value and wire notification change without an action-side save; the earlier snapshot remains stale. This is not evidence of an actual database loss or native client defect.

Each SET/INC/DEC action now calls the existing player save boundary exactly once following its successful existing operation. The SET batch saves after all pairs; event/packet sequencing and numerical semantics remain unchanged. No authored DEC row was found in this restoration file; its signed arithmetic is a synthetic compatibility control. No other callers, quest completion or reward logic touched. The asynchronous database writer remains outside the proof; process crash, durable disk write, simultaneous mutation and native relog remain unverified.

## Actual matched results / Gerçek eşlenmiş testler

| Panel | Baseline | Candidate |
|---|---:|---:|
| New focused JUnit | 1/5 | 5/5 |
| Entire QA6 selectors + same 5 tests | 987/991 | 991/991 |

Full engine 11.099 s baseline; 10.226 s candidate; 0 skipped or aborted. The four failing baseline tests are exact authored set/reset, exact authored increment, signed decrement and multi-pair batch receipt; invalid SET control already passed. Baseline and candidate share exact QA6 reproducible overlay and upstream official 7.3.0-16 jar, only three compiled action classes override on candidate. Existing DungeonDrop default test fixture included. Full Gradle, real client, Mongo restore/reentry, actual player profile and full gameplay remain unverified.

`emu.grasscutter.game.quest.exec.DeferredGlobalQuestVarReceiptTest` is the reproducible JUnit entry. Java21 against exact QA6 and official server jar, no game assets. Run the complete QA6 selector list and method selector list unchanged plus this class for broad regression.

SHA256 source SET `659f2756ff5170c8628cd4f428ebf429cc7edc910c0d71c7ba66066e3ff14649`, INC `4abfcb477d671b08761bc7567a522a25ccf05a1c961090c1dde61fcc0efe160a`, DEC `e90a87bb68bf2c034b795e10a8a0408746099ea72917b2f0ccd4a225a5213932`, test `883a1e5c74875a993b81fc19dd5628fdd17dce5417825948468c44fa44897d14`.
