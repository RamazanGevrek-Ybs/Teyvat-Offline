# Human QA session aggregate and actual-story evidence / Gerçek QA oturum analizi

29 Dec 2026. Read-only local QA folder inspection; no game/server launched, no logs/saves changed, no private raw log, credentials, account IDs, positions, payloads, chat or scene token values published. Scope: all 10 human-story QA session directories and their archived/live logs; separate earlier unsegmented playtest and automated Story Walk journals. Automated fixture server logs are not treated as additional human gameplay sessions.

## Türkçe

### 1. Oturum envanteri ve kanıt kalitesi

| Oturum (kronolojik takma ad) | Gözlenen süre sn | Start / Finish / Fail | Scene begin / tam sıra | Not |
|---|---:|---:|---:|---|
|S01|25.016|0/0/0|0/0|Startup, summary eksik|
|S02|20.011|0/0/0|0/0|Startup|
|S03|360.324|63/0/0|1/0|Giriş stall şüphesi|
|S04|150.136|1/0/0|1/0|Token reject, giriş stall|
|S05|45.028|0/0/0|0/0|Startup|
|S06|60.046|0/0/0|0/0|Startup|
|S07|55.035|0/0/0|0/0|Startup|
|S08|75.077|0/0/0|0/0|Launcher/login-config, summary eksik|
|S09|340.270|1/0/0|1/1|Native scene giriş geçti|
|S10|2837.522|338/168/4|26/26|Asıl uzun gerçek oturum|

Toplam 10 oturum, 4 trace-bearing, 6 yalnız telemetry. 803 telemetry satırı, 403 start (335 benzersiz main/sub), 168 finish (**167 benzersiz**, 41 farklı parent), 4 fail (4 benzersiz). 29 scene begin, 27 tam native sıra. 403 start, bitirilmiş görev sayısı değildir; startup sırasında da birçok görev açılır. Ayrı DB doğrulama klasörü oyun oturumu sayılmadı. Daha eski `server-live-qa` ayrı 34 start/17 unique, tamamı bu insan QA havuzuyla örtüşür; 0 finish trace, iki disconnect. Bu trace'in iki fiziksel bağlantısını ayrı session olarak saymadım.

Raw/diagnostic reconciliation: **1179/1179 exact numeric event tuple** ve **575/575 exact quest multiset** eşleşti, 0 raw-only ve 0 canonical-only. Raw files tekrar toplamına eklenmedi. Her trace-bearing session'da sequence gap/duplicate 0. Summary olan sekiz oturumda drop/truncation 0; summary olmayan ikisinde bu alan unknown. 2 otomatik incident 60s post ack gözlenmediği şüphesi; doğrulanmış yeni oyun hatası olarak sayılmaz.

### 2. S10 gerçek native gözlemler

- 47:17.522 gözlem penceresi (startup/boş kalma dahil, gerçek aktif oynama süresi değil).
- 338 start /335 benzersiz, 168 finish /167 benzersiz, 4 fail. 26 scene begin ve 26 post; 10 farklı scene. Her epoch'te ReadyReq/Rsp → InitReq/Rsp → DoneReq/Rsp → PostReq/Rsp alt sırası ve üç phase0/1/2 aynı server epoch, 26/26. Begin→native post min 0.985 s, median 5.021 s, max13.463 s (server gözlemi; UI loading time değildir).
- 78 actual native phase wire değerinde raw server değeri eşitliği **0/78**; 15 POST ve 7 DONE signed-negative wire. 31 DoneReq ama 26 DoneRsp, 5 Done token reject; tüm 26 geçiş tamamlandı. Duplicate reject gerçek mekanizmanın başarısızlığını otomatik kanıtlamaz. Scope QA sequence correlation, raw token authority değil.
- 43 NPC talk event ve 43 benzersiz talk ID; NpcTalkReq/Rsp 43/43. Dungeon handler result 5/5 success, 5 Req/Rsp; dungeon girişi içerik tamamlanması değildir.
- 579 seçili quest condition queued: FINISH_PLOT205, CLEAR_GROUP_MONSTER115, GADGET_STATE_CHANGE95, COMPLETE_TALK43, COMPLETE_ANY_TALK43, PRESENT_AT_SPECIFIC_SCENE26, LEAVE_SCENE20, LUA_NOTIFY17, ENTER_ROOM6, ENTER_DUNGEON5, ADD_QUEST_PROGRESS4. 4 global-var, 0 local-var gözlendi. Lua notify string key loglanmıyor; 17 queue sayısı Lua script başarı sayısı değildir. 38 AddQuestContentProgress Req/Rsp, 4 SelectWorktopOptionReq; payload/physical action tamamlanması çıkarılmaz. 0 explicit cutscene finish trace, 205 FINISH_PLOT **205 sahne filmi değildir**, normal quest finish followups dahildir.
- 3 user-requested manual QA grants (currency×2, adventure EXP×1); speed ve test grants nedeniyle hilesiz doğal progression sertifikası değildir. Raw quest states yalnız native server observer output; 167 benzersiz finish tüm ana hikâyeyi bitirme anlamına gelmez.

### 3. Önceki iki kendi getirdiğimiz regresyon ve kalan bulgular

**R1 raw-token eşitlik gate:** İlk S03/S04 gerçek girişler post gözlemine ulaşmadı (S03'te 63 start, 0 finish; S04 bir token rejection); 60s suspects. Ayrı kaynak/fiili düzeltme ile S09 native sıra1/1, S10 26/26. S10 0/78 raw equality, 22 signed-negative wire: ilk katı eşitlik varsayımı bu istemci davranışına uymuyor. Yalnız izole connected QA sequence compatibility doğrulanmış; genel protokol authority iddiası yok.

**R2 katı dungeon-point match:** S10 target 2010101 start t+2538.629s. Gerçek dungeon result1009/point113 success t+2577.917s; native ENTER_DUNGEON queue [1009,113] t+2583.437s ve scene20023 post t+2583.439s. Authored eski point22 ile strict match uyuşmadığından 2010101 bekliyor, door worktop5003 açılmıyor (ayrı operator kaynak/fiili incelemesi). Bu trace'te scene20023'te bir SelectWorktopOptionReq gözlenmedi; blocker kaynağı için ayrı mekanizma kanıtı gerekir. 5/5 dungeon admission ''tüm dungeon quest tamamlandı'' değildir. Sonraki fixture exact accepted entry point + authored quest mapping + actual door interaction/finish, guessed point veya force yok.

Startup: 10 human server logunda dispatch/game startup mesajı var; 6 telemetry-only oturum gerçek native bağlantı kanıtı taşımıyor. S08 login config request var ama game trace yok; launcher retry nedeni kanıtlanmadı. S01 bir missing Thai TextMap dosya exception, 10/10 language fallback warning; S03 iki PacketGetActivityInfoRsp NPE aynı stack. Final S10 61 WARN, 0 ERROR-level; 44 Scene tick telemetry, 10 SceneBlock, 2 Sofia, 1 Language, 1 SceneScriptManager entity creation failure, 3 ScriptLib (CreateGadget failure bir, CreateMonsterFaceAvatar unimplemented iki). Bunlar otomatik olarak story blocker sayılmaz. Final unhandled-packets 15 satır, archived 4; packet names list log formatında kısmi; her satır eşsiz defect değildir. Düşük kaynak: S10 max sampled CPU93.5°C, min available RAM232MiB. FPS yok; throttling nedenselliği çıkarılamaz.

Mongo: 10 human oturumunun hepsi + ayrı DB check shutdown-complete mesajı1, Mongo E/F severity0. Server loglarında explicit save failure pattern yok. Bu, clean process close gözlemidir; write durability veya gerçek save readback doğrulaması değildir. Existing save'lere dokunulmadı.

### 4. Hız (1x/2x/5x)

S09 2 request (2x/1x); S10 44 request (1x20,2x10,5x12 queued;2x2 blocked_not_scene_ready); toplam46 request, 44 console queued. Kaydedilen native verification metadata'da 2x confirmed; previous overlay 5x user-confirmed; reset console acknowledged ama native 1x↔2x reset confirmation false. Her request'in gerçek hızda uygulandığı ölçülmedi. Bu yüzden 1x'e göre "x kat" veya saat tasarrufu çıkarılamaz; speed runs farklı görevler, oyun durumu ve donanım koşulları. 47 dakika penceresi tüm speed profile karışımıdır.

### 5. Story Walk karşılaştırması ve üç somut native edge

Ayrı numeric-only journal export: baseline5967 (5841 simulated done,76 unplayable,50 forced), pass2 5965 (5839/76/50), strict partial57 done. Bu simulated jurnal gerçek GUI değildir. Main operator crosswalk: her iki discovery variant 167 native unique finish içinde 164 simulated done,1 forced37303,2 absence30303/37603; strict partial57/57 intersection. Aşağıdaki kanıtlar numeric-only local QuestExcel condition/type satırları + actual human session trace, Lua text yok.

- 37303: authored accept37302 FINISHED, CLEAR_GROUP_MONSTER133001305. Start t+2078.629s, finish t+2223.629s (145s); 37304 start aynı saniye, matching clear queue t+2224.319s ve finish followup t+2224.321s. Quest trace precision saniye olduğu için aynı saniye causal ordering kesin değildir. Native group-clear evidence kuvvetli; no matching auto-skip/GM finish marker found. Üç manual grant daha erken; assisted session olduğu için hilesiz combat proof değil, actual kill packet loglanmadı. Bu hedef için gerçek group clear fixture artık insan gözlemiyle de tutarlı.
- 30303: authored accept30302 FINISHED, COMPLETE_TALK30303; native NpcTalkReq/talk30303 ve COMPLETE_ANY_TALK+COMPLETE_TALK aynı saniye, finish unlock exec. Discovery'de yokluğu real dialogue handling edge; native talk fixture yararlı.
- 37603: authored accept37602 FAILED, FINISH_PLOT [0,0], finish rollback37601. S10 37602 fail→37603 start+finish→37601 start aynı saniye; client AddQuestContentProgress ve FINISH_PLOT[0,0] + followup37603. Bu absence failure-recovery branch, eksik ana hikâye bitişi değildir. Sonraki true native fixture fail→client report→rollback, gereksiz force yok.

## English

All ten human QA sessions, including archived sessions, were independently reconciled against raw numeric/quest traces. There were four trace-bearing sessions; six telemetry-only startup/launcher sessions are not gameplay passes. The long final session recorded **167 unique finished subquests (168 events), 335 unique starts (338 events), four failures, 26/26 complete ordered native scene epochs**, 43 unique NPC talks and five accepted dungeon-entry results. Across all ten: 403 start events /335 unique, 168 finish /167 unique, four failures, 29 begin /27 complete. Exact raw reconciliation is 1,179/1,179 numeric events and 575/575 quest observations. Earlier unsegmented playtest has 34 starts/17 unique, all overlapping the human pool, excluded from session totals.

S10 begin-to-native-post median 5.021s; all 78 observed phase wire values differed from raw server values, 22 were signed negative. Five duplicate/rejected Done requests did not stop completed scene sequences. This supports the isolated sequence-correlation fix for the first self-induced raw-token equality regression; it does not establish universal token authority or UI success. The second self-induced regression concerns a verified accepted dungeon1009 point113 / scene20023 versus old authored point22 for quest2010101; the native admission succeeded but its quest/door chain remained blocked as separately verified by the main operator. A worktop packet was not observed in that scene, so do not claim actual door interaction.

S10 emitted 579 selected queued conditions (types in JSON); these are queues, not successful Lua actions or physical kills. There were 17 Lua notify queues, 4 global-variable changes, 43 NPC talks, 5 successful dungeon handler results. Three authorized QA grants occurred; speed evidence is mixed. Requests do not prove applied speed: 46 requests across two sessions, 44 console queued and two blocked. Separate metadata confirms native2x and earlier-overlay user-confirmed5x, but reset native confirmation absent. No valid comparative 1x throughput or FPS measurement. All ten Mongo session logs have shutdown-complete and no E/F severity; this is not save durability/readback. Startup anomalies and NPEs, entity/gadget warnings, launcher retries and raw log/summary gaps are preserved as observations, not automatically gameplay defects.

The numeric-only discovery journal and human aggregate can be joined without story text. Discovery "done" is simulated, not client completion. 37303 (forced in discovery) has native matching group-clear observation; 30303 absent in discovery is real talk evidence; 37603 absent is a failure-report/rollback branch, not an omitted mainline completion. The two manual grants types plus EXP and mixed speed prevent a clean natural-run claim. No game files or user saves modified.

## Reproduce

`python3 -B tools/qa/aggregate_human_sessions.py <human-story-qa-root> --early-quest-trace <earlier-quest-trace>` emits sanitized JSON only. No output write unless caller redirects. `python3 -B tools/qa/test_aggregate_human_sessions.py` nine synthetic in-memory controls passed (0.001s on local fixture; no game/network/file writes). Raw numeric fields are only compared internally; session alias and integer quest IDs are output. Story Walk export is numeric-only projection with source SHA256 and original label/count; includes baseline, pass2 and strict partial, no text/waiting descriptions.
