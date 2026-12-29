# Real fresh prologue boundary / Gerçek taze prolog sınırı

2026-12-29 · source-only experiment on `55d105f2d7f6c4fa8a4adad2bf1c8667a0d8b101` · **NOT RUN**, legacy strict walker unchanged. No local PC, game-client/resource downloads, live saves, paid services, production or main branch changes.

## Türkçe

Üst araştırmada gerçek sunucu post-auth login (160 gönderim), gerçek sahne zinciri (62 gönderim) ve **tohumlanmış** 30602 zindan giriş/trial avatar testi başarıyla ölçüldü. Bu, taze prologun doğal yürümesi değildir. Ayrı yeni gerçek auto-born izinde PostEnterScene sonrasında main351/sub35104 açıldı; bitirme şartı `QUEST_CONTENT_FINISH_PLOT [35104,0]`. Native açılışın gerçekten oynatıldığına ve bu şartın istemci tarafından gerçekten raporlandığına dair kanıt yok.

**Neden eski walker tekrar kullanılmadı?** StoryWalkFromChapterTest, `actLikeTheClient` ile trigger flag, unlocked waypoint, elde edilen item, dungeon completed durumunu yazıyor; ardından doğrudan `quests.triggerEvent` ile finish condition tetikliyor. Strict hedef gate'inde forced/unplayable ayrı tutulsa da bu önceki **simüle edilmiş** adımlardır; bu kanıtı gerçek handler-driven traversal diye yeniden adlandıramayız. Eski test olduğu gibi korundu.

**Plot koşulu için gerçek kod incelemesi:**
- HandlerAddQuestContentProgressReq, gelen contentType ve param'ı gerçek enum'dan çözüp `queueReportedProgress` çağırıyor. ENTER_MY_WORLD_SCENE için scene-id ve world ownership kontrolü var; diğer known tipler doğrudan quest event kuyruğuna gider. 35104 FINISH_PLOT değerini bu handler'a elden vermek bir gerçek paket işleyicisini çalıştırsa bile gerçekleşmemiş istemci olayını üretir. **Deneyde kullanılmadı.** Bu tek başına production bug iddiası değildir; gerçek client bildirimleri meşru kullanım olabilir.
- HandlerCutSceneFinishNotify ID ack eder, manual GM playback'i ayıklar, SceneScriptManager.finishCutscene ve TowerManager'a bildirir. FINISH_PLOT koşulunun istemcide oynanmış olduğunu kanıtlamaz. Gerçek 7.3 NpcTalk/scene/dungeon/plot istemci semantiği olmadan plot/cutscene ID tahmini yapılmaz.
- HandlerPostEnterSceneReq gerçek fresh BornIntroGate ile ilk PostEnterSceneRsp sonrasında prolog bootstrap'ı çalıştırır. Bu nedenle yalnız actual initial four-handler scene zinciri doğrulanmıştır, plot olayına geçilmemiştir.

### Yeni test-only fixture

`StoryWalkRealPrologueBoundaryFixture` normal test suite'ten ayrı tek kullanımlık main. Mevcut gerçek post-auth recording probe'u kullanır; SceneReady, SceneInitFinish, EnterSceneDone, PostEnterScene handler'larının gerçek server entry token ile gönderimlerini sırayla kontrol eder. LOADED ve gerçek post-entry ack gereklidir. Ardından 10 saniyeye kadar quest event queue drain ve gerçek sub35104 state gözlemi. Concurrent diğer tutorial/main quest'leri atlayıp prolog tamamlandı diye count etmez. Şunları asla çağırmaz: addQuest, onPlayerBorn, triggerEvent, quest.finish, markFinishedQuietly, inventory/level değişimi, plot progression handler, readiness reflection. Sonuç exit2 ve non-PASS:

| Status | Anlam |
|---|---|
| WAIT_FOR_BOOTSTRAP | 35104 henüz görülmedi (bounded polling sonu da non-pass) |
| BLOCKED_UNSUPPORTED_CLIENT_PLOT | 35104 açık, exact yalnız FINISH_PLOT [35104,0] |
| BLOCKED_UNRECOGNIZED_CONDITION | koşul değişmiş ya da farklı; otomasyon yok |
| BLOCKED_UNEXPECTED_QUEST_STATE | main/sub/state beklenmiyor |
| OBSERVED_NATURAL_SERVER_COMPLETION_UNVERIFIED | FINISHED gözlemlense bile native istemci/plot ve traversal doğrulanmadı |

Exit1: hata/guard/scene zinciri başarısız. Bu ilk boundary fixture hiçbir zaman exit0 veya story-complete raporu vermez. Log: `INITIAL_SCENE_HANDSHAKE_PASS` yalnız gerçek server serialization; final status, main/sub/state/condition numeric metadata, explicitQuestActions=0, forcedCompletions=0, seededSteps=0, actualClientVerified=false, actualAuthVerified=false, fullStoryVerified=false. Eski 57 simüle edilmiş strict completions'a eklenmez.

### Çalıştırma önkoşulları

Pinli gerçek kaynaklar, Stage5c build/fat JAR, ayrı JVM/dizin ve temiz plugin/config; yetkili kaynaklar ve test için disposable Mongo gerekli. Şu env/config guard'ları reservation ve server bootstrap'tan önce kontrol edilir:
- `GRASSCUTTER_REAL_PROLOGUE_BOUNDARY=1`, `GRASSCUTTER_STORY_POST_AUTH_PROBE=1`; `GRASSCUTTER_STORY_STRICT_DB_PORT=<özel port>`, iki DB URI tam `mongodb://127.0.0.1:<port>`.
- `GRASSCUTTER_REAL_PROLOGUE_HTTP_PORT=<nondefault>`, `GRASSCUTTER_REAL_PROLOGUE_GAME_PORT=<nondefault>`; portlar birbirinden/Mongo'dan farklı; HTTP/game bind 127.0.0.1; hybrid mode, web console ve game console kapalı, native intro kapalı, questing açık, payload logging kapalı (probe kontrolü).
- İki datastore config collection aynı `grasscutter_storywalk_<32hex>` yeni ad, immutable reservation sahibi. Mevcut koleksiyon varsa FAIL. Test kendisi DB silmez veya snapshot üzerine yazmaz. Ayrı süreç harici zaman aşımıyla kapatılmalı; shutdown hook normal temiz kapanış. Kaynak/konfigürasyon/DB izolasyonu dışarıdan da doğrulanmalı.
- Main: `emu.grasscutter.game.quest.StoryWalkRealPrologueBoundaryFixture`. Focused policy test `./gradlew test --tests '*StoryWalkRealPrologueBoundaryPolicyTest'` (6 vaka; uygulama DB'si yok). **Bu dalda gerçek derleme veya çalışma yapılmadı**; parent'ın daha önce gerçek scene handshake ölçümü reuse için kaynak kanıtıdır, bu yeni wrapper'ın ölçümü değildir.

### Bir sonraki adım

Gerçek client 35104 açılış bitişi gözlemi/izinli kaydı olmadan plot olayı göndermemek; önce bu runner gerçek sınıflarla compile ve actual isolated run (beklenen non-pass boundary). Sonra yalnız doğrulanmış native client trace veya gerçek gerçekleştirilmiş handler girdisi için sınırlı adapter; her yeni adımın input kaynak/kanıt, actual server result ve client acceptance düzeyini ayrı kaydet. 30602 tohumlu testi natural zincire ekleme.

## English

The parent measured an actual post-auth login, scene entry, and **seeded** 30602 dungeon/trial grant. The fresh auto-born trace subsequently exposed AQ35104 with FINISH_PLOT [35104,0] after the real scene entry. The legacy walker injects conditions and mutates progress, so it remains an explicitly simulated fallback, not reused as natural handler traversal.

The new isolated main fixture validates explicit loopback non-default ports, hybrid/auto-born quest config, fresh walk namespace and immutable reservation before real bootstrap. It reuses the tested real login transport and the four real scene-entry handlers with the actual entry token. After actual LOADED/acknowledgement, it observes only real quest state for at most ten seconds. No quest creation, direct event injection, state manipulation, plot completion report or skip occurs. The actual AddQuestContentProgressReq handler queues a reported content enum/param (special own-world scene condition aside); sending a synthetic FINISH_PLOT would be a fabricated client event, despite invoking real code. CutSceneFinishNotify acknowledges script cutscene handling but does not establish the rendered plot or FINISH_PLOT acceptance.

Boundary statuses are all non-pass, exit2; errors exit1. It never claims full story or real client/auth. A naturally observed FINISHED state is still not rendered traversal evidence. Prior simulated strict counts and seeded trial evidence remain separate. Six pure policy tests are provided; actual compilation/run of this wrapper is pending. Dedicated resources, DB, JVM and explicit environment gates are documented above. No production or legacy source changes.

## Source references
- [Prior real seeded trial evidence](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/55d105f2d7f6c4fa8a4adad2bf1c8667a0d8b101/docs/teyvat-offline/qa-research/REAL_POST_AUTH_SCENE_DUNGEON_TRIAL.md)
- [Legacy walker](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/55d105f2d7f6c4fa8a4adad2bf1c8667a0d8b101/src/test/java/emu/grasscutter/game/quest/StoryWalkFromChapterTest.java)
- [HandlerAddQuestContentProgressReq](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/55d105f2d7f6c4fa8a4adad2bf1c8667a0d8b101/src/main/java/emu/grasscutter/server/packet/recv/HandlerAddQuestContentProgressReq.java)
- [HandlerCutSceneFinishNotify](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/55d105f2d7f6c4fa8a4adad2bf1c8667a0d8b101/src/main/java/emu/grasscutter/server/packet/recv/HandlerCutSceneFinishNotify.java)
- [HandlerPostEnterSceneReq](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/55d105f2d7f6c4fa8a4adad2bf1c8667a0d8b101/src/main/java/emu/grasscutter/server/packet/recv/HandlerPostEnterSceneReq.java)

## Actual isolated run, 29 Dec 17:45 TRT
All four exact GitHub blobs copied/readback and compiled against Stage5c (latest recording probe). 6/6 policy JUnit; actual fresh owned loopback server boot and real post-auth scene handlers delivered 62 sends with acknowledged scene3. No quest seed, forced action or explicit quest action. Actual naturally started main351 sub35104 remains UNFINISHED with QUEST_CONTENT_FINISH_PLOT [35104,0]. Status BLOCKED_UNSUPPORTED_CLIENT_PLOT, intended exit2 (not a pass and not a server exception). Actual native client/authentication/full story not verified. Shutdown isolated fresh Mongo; no user save or client modification. Missing Thai textmap warning did not prevent this boundary. No synthetic client plot completion sent. Client wrapper documentation notes third-party launcher/security configuration constraints; no attempt to bypass security or alter the installed client to obtain this acceptance.
