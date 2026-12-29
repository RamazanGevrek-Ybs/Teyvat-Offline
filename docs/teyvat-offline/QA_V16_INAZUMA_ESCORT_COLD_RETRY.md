# Inazuma escort cold retry candidate / İnazuma soğuk eskort yeniden deneme adayı

30 Dec 2026 — **experimental, synthetic server regression only; native acceptance pending**. Base `9766cb65308e438502a4f640a2cb8f6edecf8251`. Final production `1c7124151a2efa5145397f7785d9055637e56e93`. Existing passive report `f62fa7678e960ebc50dc38db300dcdf09f78df01` documents actual upstream hazard and native trace plan. No user computer, DB, client, resource assets, network downloads, Colab, forced quest completion, live installation or main-branch change.

## Türkçe

### Neyi kanıtladık?

Önceki gerçek kullanıcı gözlemi: deneysel Pyro bariyer düzeltmesiyle bariyer kırıldı, yeniden girişte eskort balonu hareket etmedi. Bu tek başına worktop tombstone'unun kullanıcının kaydında bulunduğunu kanıtlamaz. Gerçek kullanıcı DB durumunu okumadık.

Upstream `KillEntityByConfigId`, normal worktop'u bile scriptDestroyedGadgets kalıcı listesine ekler. Soğuk scene/group restore kaydedilmiş suite/vars ile yeniden oluşur ve bu tombstone nedeniyle starter24005 spawn edilmez. Challenge, extra suite ve route hareketi runtime olduğundan yeni scene'de yok olabilir. Pasif önceki kaynak kanıtı ve gerçek restoreGroup spawn-filtresi fixture bunu gösterdi. Native görev ilerlemesi veya DB kalıcılığı henüz ölçülmedi.

Yetkili önceden çıkarılan sayısal metadata: scene3/group133209024, target201309, predecessor201308 FINISHED; Lua finish133209024, fail13320902401/NOT_FINISH_PLOT/TEAM_DEAD; rewind=true. Starter24005/gadget70360001, option7; controller24004/gadget70710438 persistent=true, route320900002 start_route=false. Fences24007/24031 gadget70710408 normal/nonpersistent. Suite1 gadget configs24004,24005,24007,24031,24039..24043; suite2 no gadgets/monsters; suite3 monsters24002/24020/24021/24022; suite4 monsters24016/24023/24024/24025/24026. Five authored vars all default1/no_refresh=false. GADGET_CREATE_24009 and SELECT_OPTION_24010 (option7) existing trigger path; no raw script or assets copied. Exact total suite count, actual route rows and actual challenge config15 type are NOT verified.

### Dar aday

Only DB retrieval of **the exact instance object** in a new SceneScriptManager marks the attempt. This one-shot marker is consumed on the existing restoreGroup saved-suite path. Warm range unload, retry calls without marker, a different instance, explicit suite override, pending suite switch, wrong scene/group or non-suite1 cannot authorize recovery. Host owner must match, single player only, quest enabled, active201309 with sole predecessor acceptance201308 FINISHED, parent active, rewind metadata, exact finish/fail conditions, all finish/fail arrays zero and no queued positive Lua progress key. Any current challenge object (even inactive) or any live group entity blocks. Actual runtime route320900002 must include reported endpoint24 with reach event; actual challengeData row15 must exist and select a supported upstream factory type; no guessed enum or fake route.

Metadata guard compares verified exact suite1 gadgets and wave monster sets, start/controller/fence identities, ordinary/nonpersistent flags, controller route flags, five var defaults/no_refresh, both starter triggers. It makes no assertion of total suite count beyond required known suites. Ambiguous persisted state fails closed: missing marker; extra or malformed vars; unknown in-group dead or script-destroyed gadget state; script-created objects; commission snapshot; non-default cached authored gadget state; malformed condition; unexpected immutable collection; null legacy dead marker. This is deliberately conservative: real valid-but-different authored or saved rows may make the candidate do nothing.

After all checks only:
1. Remove exact starter24005 script tombstone.
2. Clear ordinary dead markers only for the documented controller/starter/fences and nine wave monsters.
3. Reset only five authored attempt variables to default1.
4. Request existing async group save once, then original addGroupSuite/restoreScriptCreatedGadgets/GROUP_REFRESH path runs.

Unrelated dead markers, script tombstones, cached gadget states, quest state/progress, inventory/rewards and other groups remain untouched. No new save schema field / DB migration, no route/challenge/quest event fired, no direct completion. Actual normal worktop option7 still required. No fresh data loaded or game state artificially advanced. The actual save request is asynchronous upstream; fixture counts one call and does NOT prove Mongo write/readback.

### Gerçek test sonucu

Pinned v16 official JAR, Java21/Lombok1.18.48/JUnit6.1.3. Matched classpath includes latest existing 178 focused clean+rock+entity-metadata guards. Additional 7 existing upstream ordinary spawn and persistent script death controls, 25 new escort contract tests. Baseline **208/210** (two deliberate positive restore expectations fail), candidate **210/210**, 0 skipped/fails, engine4.514s vs baseline4.301s. Exact selectors and hashes recorded. Initial synthetic test used wrong JSON spelling paramStr; original source uses param_str, guard correctly refused. Corrected synthetic input only and reran; production guard not relaxed.

Positive fixture uses actual SceneScriptManager.restoreGroup/addGroupSuite/getGadgetsInGroupSuite filter, synthetic prior tombstone and relevant known shape, capture at createGadget boundary (not instantiated native gadget) and async save boundary (no actual DB). Existing cold marker hook called explicitly in fixture; baseline lacks it and returns normal old behavior. Actual production sets hook only after DB retrieval. Starter creation request changes absent→present; all five vars reset, unrelated synthetic marker99999 survives; existing quest remains UNFINISHED, finish array stays0, challenge null, only original GROUP_REFRESH observer event, exactly one save call. Reusing old marker blocked. Negative controls cover warm restore, wrong owner/quest/predecessor/instance, current challenge, live group entity, positive Lua progress/fail progress, missing/unsupported challenge data, missing route/endpoint, unknown var/death/tombstone/cached state, authored no_refresh, script-created state, commission snapshot, null/malformed/immutable state. Synthetic row15 type and route point geometry are fixture-only; actual type/route availability unknown. No actual user save, full Gradle build, native Lua execution, route progression, DB reentry or challenge completion proof.

Four-class delta compiled `qa-inazuma-escort-cold-retry-EXPERIMENTAL-overlay.jar`, 40,551 bytes, SHA256 `039fc410dd03ba94bf73f9281ee851e93e8ce54b2c34362f5a75736b91fead1e`. Source/manifest/selector/test/log hashes stored. Manager retains existing pending-suite comparator from base. Passive escort trace remains separate and must be merged at source, never blindly overlaid over this manager. No current deployment.

### Native kabul kuyruğu

1. Backed-up isolated QA save only, 1x, passive trace before changing save: actual cold group state, quest and predecessor, vars/tombstone/live challenge/route data/actual row15 type check.
2. If evidence matches, separately stage/review combined candidate and replay actual cold entrance; starter visible + option7 from authored GADGET_CREATE, no automatic quest finish, no unexpected reset outside this encounter. If guard refuses, record exact reason and do not bypass.
3. User manually starts real option7; confirm genuine challenge666, controller route execution, obstacle stops, actual kills/fences, legitimate native terminal event. Test timeout/death and relog at partial obstacle status; verify unrelated persistent puzzles/save and write/readback.
4. Only then claim native repair, not by spawning a worktop request in fixture alone.

## English

The prior observed stationary balloon after relog is **not** proof of a tombstoned starter in the user's DB. The source-confirmed persisted script-destruction hazard and genuine production spawn-filter fixture motivate an explicitly narrow experimental cold retry candidate. The guard requires an exact newly DB-loaded instance, active quest/authored predecessor and zero pending progress, no live challenge/group, correct owner/single-player runtime, known source metadata, existing route endpoint24 and supported actual challenge config15. It clears only the reviewed starter marker, quest-owned ordinary death markers and five known attempt variables, then requests existing asynchronous group save and leaves original restoration to run. The player must actually start option7. Unknown state refuses recovery; no automatic finish, fake callback, quest mutation or unrelated state clearing. Synthetic data uses only known numeric IDs + invented fixture geometry, challenge type and extra generic gadget IDs; no game assets.

The identical matched focused regression **208/210→210/210**, all 178 existing controls plus seven upstream persistence controls and 25 escort tests, proves only the conditional restoration decision, exact state scope and safe refusal. No Mongo durability, actual client, route travel or whole story completion demonstrated. Pending real isolated native proof is required before deploying to any user save.

## Files
- `src/main/java/emu/grasscutter/game/world/InazumaEscortRetrySupport.java`
- `src/main/java/emu/grasscutter/game/world/SceneGroupInstance.java`
- `src/main/java/emu/grasscutter/scripts/SceneScriptManager.java`
- `src/test/java/emu/grasscutter/scripts/EscortColdRetryContractTest.java`
- `docs/teyvat-offline/qa-evidence/ESCORT_COLD_RETRY_MANIFEST.json`, `ESCORT_COLD_RETRY_SELECTORS.txt`.

Reproduce with Java21 source/target21 and pinned official fat JAR SHA256 `63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5`, existing exact current clean+rock/quest-entity guard classpaths, Lombok processor, JUnit standalone, existing upstream TestWorld and ServerResourceFixture. Candidate classes before base in candidate run, base before candidate in baseline run. Select exact list in evidence TXT. No resource download. Test result files retained in private cloud, hashes in manifest; no raw logs or personal data published.
