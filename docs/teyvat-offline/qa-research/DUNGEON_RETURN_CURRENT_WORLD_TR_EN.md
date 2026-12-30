# Deferred dungeon-return world provenance / Ertelenen zindan dönüşü sahne doğrulaması

Exact QA8 base `6d0dea1575014113fbab83c013a2010fb40e3876`, production `4fed20917a97e4418252fba71181912f7e457e00`, tests `60a33217a74856a19a99e300b4cf5350d81c2cfa`. **Server QA candidate only, no deployment, player computer, actual save, or game assets.**

## Türkçe
HandlerPostEnterSceneReq sadece kendi yüklenmiş açık dünya sahnesi için QuestManager.queueDungeonReturn çağırıyor. Ancak kuyruk işlemi ileride QuestDungeonReturn.onOpenWorld çalıştırıyor ve oyuncu yeniden zindana girse, henüz yükleniyor, oda/başka oyuncunun dünyasında veya bağlantısız olsa bile mevcut geri sarma mekanizması çalışabiliyor. Bu, doğal ilerlemede yanlış anda kazanılmış görev durumunun silinmesi riskidir.

Kaynak dayanağı: upstream QuestDungeonReturnTest, 1100401 giriş (zindan1010) ve 1100402 zindan başarısız olunca ilk adıma dönüş örneğini açıkça belgeliyor. Ara 1100499 sentetik test adımıdır; gerçek gizli görev ID'si veya oyun sahnesi olduğu iddia edilmez. Test mevcut gerçek QuestManager olay yürütücüsünü sınırlı latch ile durdurdu, normal dünya dönüş olayını kuyruğa verdi, oyuncunun sahne durumunu değiştirdi ve kuyruğu serbest bıraktı. GameMainQuest.rewindTo ve GameQuest.rewind/clearProgress gerçek kullanıldı; GameQuest.start ve save uçları sentetik (başlangıç sayacı ve kayıt çağrı sayacı). Beş eski yanlış geri sarma durumunda önce 1100401 FINISHED→UNFINISHED, ara adım UNFINISHED→UNSTARTED ve save çağrıları; yeni durumda tüm bu durumlar değişmeden kalır, save/restart çağrısı yok. Normal kendi yüklenmiş dünyasında mevcut geri sarma davranışı korunur.

Düzeltme yalnız QuestDungeonReturn.onOpenWorld: her adaydan önce mevcut sahne ve dünya varlığı, scene/world eşleşmesi, dünyanın sahibi, sahne ID'si, SCENE_WORLD, LOADED kontrolü. Giriş/çıkış olaylarını veya görev koşullarını değiştirmez, yeni görev bitirme veya ödül yok. Bu iş bir atomik scene-transition lock oluşturmaz; yalnız gerçek yeniden değerlendirme anındaki durumu doğrular. Aynı sahnenin yeni yükleme epoch'u için ayrı kimlik eklenmedi. Oyun içi tekrarlama, gerçek DB ve var olan kayıt doğrulaması ayrıca bekler.

## English
The post-entry handler enqueues dungeon return only for the loaded host's own overworld. Its asynchronous QuestDungeonReturn callback previously rewound quest progress blindly even when the player had since re-entered the dungeon, entered a room, joined another world, begun loading or disconnected. The upstream QuestDungeonReturnTest explicitly documents 1100401 entering dungeon1010 and 1100402 with its authored failure rollback; the intermediate 1100499 is already a synthetic fixture ID, not authenticated game content.

The test blocks the real quest executor with a bounded latch, queues the legitimate return, changes the synthetic player's current context, releases and waits. The actual GameMainQuest.rewindTo and GameQuest.rewind/clearProgress execute; start/save endpoints are recorded fixture substitutes. Five stale contexts used to restart the entering child, clear the ongoing child's state and save; all now preserve state without restart/save. Normal own loaded overworld recovery is unchanged. Only the callback checks current scene/world relation, host, id, SCENE_WORLD and LOADED before each candidate. No changes to the quest admission/conditions/handler, no forced completion or reward. Not an atomic transition lock nor a same-scene epoch identity guarantee; actual DB, real client and user save acceptance remain unverified.

## Actual matched results / Gerçek eşlenmiş sonuçlar

| Panel | Baseline | Candidate |
|---|---:|---:|
| Focused JUnit | 1/6 | 6/6 |
| Exact QA8 full panel + same six | 1041/1046 | 1046/1046 |

0 skipped/aborted, full engine time 9.390 s baseline, 8.054 s candidate. Same QA8 fidelity overlay, official v16 server jar and full unchanged selector/method lists; only the compiled QuestDungeonReturn class overrides on candidate. Repository default DungeonDrop test fixture copied, no game assets. Test class `emu.grasscutter.game.quest.DungeonReturnCurrentWorldTest`. Source SHA256 `37a63b34efdf73f832ed1637b0550c2eecc81ee541e4272d2c1614d83c62732d`; test `53303fe3eb7796bfaf2735c7f5e20068cf97b92eda687467611573e9cdad8982`; class `36160c705bcd1082a0adfa8f9f31316aa1acda2fe2cdf7705eeffb600797114b`.
