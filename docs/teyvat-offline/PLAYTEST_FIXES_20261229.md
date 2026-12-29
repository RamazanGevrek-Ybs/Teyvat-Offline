# First live playtest fixes / İlk gerçek oyun testi düzeltmeleri

**Status: candidate only; client retest required / Durum: aday, gerçek istemci testi gerekli.**

Base stage-4 JAR `e55c950` SHA256 `aa666823836a2a6da80af549518da0371916e55850620af3cf03360cd31c010c`. Original playtest observation: `PT-003` and `PT-006` in `PLAYTEST_20261229.md`.

## Respawn / Yeniden doğma

TR: İlk heykelden sonra denizde boğulup yükleme ekranında kalan testte sunucu `LOADING` durumunu kaydetti. İki ayrı sunucu kusuru kontrollü testte yeniden üretildi: `RespawnPositionHelper` obfuscated heykel tipini güvenli nokta saymıyor; `TeamManager.respawnTeam` normal `Scene.respawnPlayer` yolunu kullanmadan `ENTER_SELF` ilk giriş türüne sahip doğrudan paketler gönderiyordu. Aday düzeltme heykelleri mevcut `StatueTalkQuests` tanımıyla tanır; yeniden doğmayı `World.transferPlayerToScene` üzerinden `ENTER_GOTO`, `Revival`, önceki sahne ve konumla yürütür. Teleport reddedilirse yapay LOADING durumuna geçmez. Mevcut dünya üyeliği ve varlıklar normal geçiş yolunda yönetilir.

EN: The first drowning test stalled in LOADING. Two reproducible server-side defects are addressed: obfuscated unlocked statues were excluded from respawn selection, and the direct initial-login-style `ENTER_SELF` revival bypassed the ordinary world re-entry lifecycle. The candidate reuses the existing statue classifier and ordinary `ENTER_GOTO`/`Revival` transfer, including previous scene and position, without manufacturing a loading state after a refused transfer.

**Unresolved:** `WorldPlayerReviveReq=343` is mapped; `WorldPlayerReviveRsp=-782` and `SceneEntityDrownRsp=-876` are unmapped and GameSession drops nonpositive opcodes. Upstream `a306e2f49bc4bcbb71c3ec03e0ab5504af9cbe85` still has these mappings. No numeric guesses, no disabled death protocol, no auto-completing quests. The missing response may independently block the real client. The exact cause of the real loading hang and the fix require client-side verification.

## Chronicle / Nostaljik Dilek

TR: Gerçek testte hedef karakterken 5 yıldızlı silah geldi. Yeni kod hedefin türünden başka 5 yıldız seçmez, kazanılan yazı-turada tam hedefi verir ve kayıp sonrası kader puanını korur; sonraki garantide sıfırlar. Sadece seçilmiş Chronicle yolu değişir, diğer bannerlar değişmez.

EN: A five-star weapon was obtained with a selected character path. The official rule requires same-type five-star alternatives (https://genshin.hoyoverse.com/en/news/detail/122695). The candidate restricts loss to distinct offered items of the target category, awards the exact selected item on a won coinflip or Fate Point guarantee, and keeps ordinary banners unchanged. A fixture has no same-type alternative => selected target only, never an invalid cross-category item. Live draw and persistence remain unverified.

## Test evidence / Kanıt

- Baseline targeted Java: **28 pass, 5 fail (33)**. Candidate: **33 pass, 0 fail**. Five red cases: character-won target, character-lost pool, weapon-lost pool, obfuscated statue destination, canonical revival transfer. 27 existing targeted tests and the locked-statue control passed in both.
- Includes existing death-animation, teleport loading, dungeon checkpoint, scene entry/loading gates, Chronicle and rotation tests. Not a full Gradle suite: network dependency resolution was unavailable from Java in the cloud. Used SHA-verified stage-4 fat JAR plus Java 21 and JUnit 6.1.3/Lombok 1.18.48 to compile and test only the changed classes against the exact same base. Raw logs: `playtest-evidence/baseline-targeted.log`, `playtest-evidence/candidate-targeted.log`.
- Overlay JAR SHA256 `1769edf7afa7d7f7c9186ca7edb74d50d737c4579ab8574ba58ce963b1713a54` (8 compiled classes, ~52 KiB). Use classpath order `overlay.jar:base.jar`; the base is preserved. No assets or save included.

## Live acceptance / Gerçek istemci kabulü

Only a restored copy of test save, separate DB; keep the original 7.3.0 client and save untouched. For each: record timestamp, location, death type, health, request, scene state, visible result, save after reconnect. Enable whitelist-only packet names, not payloads, for `SceneEntityDrownReq`, `WorldPlayerReviveReq`, `AvatarDieAnimationEndReq/Rsp`, `WorldPlayerDieNotify`, `PlayerEnterSceneNotify`, `EnterSceneReadyReq/Rsp`, `EnterScenePeerNotify`, `SceneInitFinishReq/Rsp`, `EnterSceneDoneReq/Rsp`, `PostEnterSceneReq/Rsp`; no guessed opcode. If any missing response appears essential, preserve evidence and investigate authorized protocol references rather than assigning guesses.

1. Drown after unlocking the first statue, allow character to refill at a legitimate respawn point, no forced quest completion; loading ends, movement and combat work.
2. Combat death with one living avatar, then whole-party wipe (separately); death UI and respawn work, correct health and active avatar.
3. Fall death from ordinary terrain; no lingering fall or dead state.
4. Normal same-section and remote waypoint teleport; scene transfer and entity reappearance work. Dungeon entry/exit if reached, without advancing story by cheat.
5. Exit and reconnect: position/quest/avatar inventory persisted; compare new copied save against checkpoint.
6. Chronicle target character and weapon loss/win cases on boosted copy only; Fate Point reset and history.

Do not mark PT-003 fixed unless the real client leaves the loading screen and passes these retests. No public upload of game assets or private save. No client or upstream update.

## Isolated live candidate deployment / Ayrı canlı aday kurulumu (14:21 TRT)

- Original post-Columbina test archive SHA checked after graceful logout; 160 wish history records, 10 avatar documents and 29 quest documents. Original client DLL restored to initial SHA after exit. Original server shut down gracefully.
- Base JAR and 53,114-byte overlay verified against pinned hashes on the laptop. Overlay itself passed the same 33-targeted-test run in classpath-first order. `mongorestore` restored **815 documents, zero failed**, into a physically separate DB directory and namespace `teyvat_live_qa` on loopback port 27029. Original DB port 27028 not used by QA. Candidate started with the overlay first, port 8088 TCP and 22101 UDP bound only to loopback; version/status endpoint 7.3.0 returned success. No save or game assets uploaded.
- Packet logging is restricted to the known revival/scene transition opcode whitelist, with all payload logging disabled. Live drowning reproduction requested from player; all five live acceptance scenarios still pending at deployment. If it fails, inspect actual trace; no guessed mapping.

## Live result 1 / Gerçek test 1 — drowning PASS (14:24 TRT)

Player repeated drowning beside the first statue and confirmed that they respawned at the statue with zero loading hang. Actual QA server trace confirms `AvatarDieAnimationEndReq` -> `WorldPlayerDieNotify` -> `AvatarDieAnimationEndRsp` at 14:24:00; `WorldPlayerReviveReq (343)` at 14:24:05 -> `PlayerEnterSceneNotify`; `EnterSceneReadyReq/Rsp`, `SceneInitFinishReq/Rsp`, `EnterSceneDoneReq/Rsp` completed at 14:24:06–07; `PostEnterSceneReq/Rsp` at 14:24:08; statue healing for four active avatars at 14:24:09. Thus the first observed failure is reproducibly recovered under the canonical re-entry candidate, with real scene handshake completion about three seconds after revive request. Both negative response opcodes remain unknown and no mapping was added; this successful path shows they did not prevent this particular run. Component-level contribution is not yet isolated by a live ablation. Normal combat death, falling, teleport, repeated drowning and reconnect integrity are still pending; no full resolution declared.

## Live result 2 / Gerçek test 2 — fall death PASS (14:27 TRT)

Player confirmed a fall from height resulted in death and successful revival at the statue. Earlier individual death animation at 14:26:30; at 14:27:21 the server received `AvatarDieAnimationEndReq`, sent `WorldPlayerDieNotify` and answered `AvatarDieAnimationEndRsp`. `WorldPlayerReviveReq` and `PlayerEnterSceneNotify` followed at 14:27:23, `EnterSceneDoneReq/Rsp` at 14:27:24, and `PostEnterSceneReq/Rsp` plus statue healing at 14:27:25. Actual scene entry completed within approximately two seconds of the revival request. Normal combat death, teleport regression and reconnect integrity remain pending.

Yüksekten düşerek ölümde oyuncu heykelde yeniden doğduğunu doğruladı. Gerçek sunucu kaydında yeniden doğma isteği ile sahneye girişin tamamlanması arasında yaklaşık iki saniye var. Boğulma ve düşme geçti; düşman kaynaklı ölüm, ışınlanma ve yeniden giriş henüz tamamlanmış sayılmıyor.

## Session pause / Test oturumu duraklatıldı (14:29 TRT)

At the player's request, stop further manual acceptance tests and wait for new instructions. Combat death could not be exercised because the player did not encounter an enemy; **DEFERRED / NOT TESTED**, not a PASS or a failure. Drowning and fall death each passed on the real 7.3.0 client, with matching scene completion and statue healing traces. Teleport regression after revival, reconnect/save persistence, repeated drowning, dungeon transitions and Chronicle live acceptance remain pending. The targeted server suite remains 33/33; this is not full gameplay acceptance. No additional deployment or save modification is made during this pause.

Oyuncunun isteğiyle canlı testler duraklatıldı. Düşman bulunamadığından normal savaş ölümü **ERTELENDİ / TEST EDİLMEDİ**; başarılı olarak sayılmıyor. Gerçek istemcide boğulma ve yüksekten düşerek ölüm başarılı, sunucu kayıtlarıyla doğrulandı. Yeniden doğma sonrası ışınlanma, yeniden giriş/kayıt bütünlüğü, tekrar boğulma, zindan geçişi ve canlı Chronicle testi bekliyor. Hedefli otomatik testler 33/33; tüm oyun için kabul anlamına gelmez. Yeni talimat gelene kadar ek kurulum veya kayıt değişikliği yapılmayacak.
