# Nod-Krai VI–X / Columbina story: evidence and client verification plan

**Status: BLOCKED for end-to-end gameplay.** Source-only audit of checkpoint `62d678fb030e5f11e7d9eeabf2ffb57e197c4bd3` (7.3.0 server). No game client, unauthorized resource packs, proprietary scene scripts, account data, or player save was acquired. No quest was advanced, completed, or skipped as part of this audit. No new packet or gameplay behavior was imposed.

## 1. Reconcile the upstream reports

The repository contains dates that describe different revisions of the same problem:

| Source | What it actually establishes |
| --- | --- |
| `docs/dev/story-walk.md` and v7.3.0-4 changelog | Earlier automated walk stopped in parent 6027, subquest 602731, waiting for a client-driven quest variable; VII–X not reached then. |
| [Public Story Walk wiki](https://github.com/propanisen/Grasscutter/wiki/Story-walk-Archon-Quests) | Explicitly an older 7.2 run dated 2026-12-12, published 2026-12-14. The 602731 stop and subsequent unreached chapters match that historical diagnosis. It is not a fresh 7.3 result. |
| Later changelog (find 602731) | States that Act VI start rules, hidden-step ordering, and night Nasha Town entrance were repaired; walk reached the end of Nod-Krai Act X. |
| `docs/story.md`, 2026-12-26 | Reports VI–X completed in the automatic walk **with 16 skipped steps** (scene entry/client-driven variables). Upstream's in-game check reaches only 602703/602704, proving entrance to nighttime Nasha Town and initial talks, not the festival or the later acts. |

Do not rewrite history to claim the original 602731 stall is still the latest walk result. Equally, do not describe the later forced/skip-assisted walk as a complete real playthrough. The current per-step 7.3 report was not supplied; the exact skipped IDs among the 16 are unknown here. The historical wiki is useful for planning observations, not for declaring present failures.

## 2. Already existing source-level repair

- `archon_act_starts.json`: chapter 1606 head 6024, rank 28, after 1605. The source says the known chain suggests main quests 6024 → 6027 → 6028.
- `RestoredAcceptConditions.applyBypass` and `side_steps_derived.json`: 26 listed accept-condition substitutions. For example, step 602701 replaces its previous 602733 dependency with 602711 running; 602731 replaces its 602730 dependency with 602703 running; 602704 also starts while 602703 is running. The tested table leaves 602702 and 602703 untouched. These are accept-order substitutions, not proof of the steps' genuine finish predicates.
- `RestoredQuestExecs` and `restored_execs_manual.json`: adds the missing begin action at 602701 for scene 3 point 1814, entry for night Nasha Town (dungeon 1282). The source documents that 602705 locks the entry on completion. `ExecUnlockPoint` invokes normal point progression. Existing active saves may need observation because restored begin actions are not generally replayed; no blanket replay is proposed.
- Existing `SideStepsTableTest` and `RestoredQuestExecsTest` cover selected table entries. They do not prove interaction, dialogue, festival minigames or quest-variable transitions in the client.

## 3. Concrete source discrepancy: the QuestVar request/response bridge

The 7.3 schema checked into the pinned open-source project's source tree has these named fields:

| Message | Current opcode (source mapping) | Relevant fields |
| --- | ---: | --- |
| QuestUpdateQuestVarReq | 9637 | parent ID (field 1), child quest ID (3), repeated operation list (5), parent-var sequence (13) |
| QuestVarOp | nested | signed int32 value (12), bool is_add (4), uint32 index (5) |
| QuestUpdateQuestVarRsp | 7777 | child ID (1), parent ID (4), parent-var sequence (7), retcode (15) |
| QuestUpdateQuestVarNotify | 3506 | parent ID (1), repeated int32 values (13), parent-var sequence (15) |

`HandlerQuestUpdateQuestVarReq` still contains a 7.0-era comment saying the request carries only quest IDs. It actually parses the 7.3 generated request, resolves a main/child quest, returns a not-exist retcode when it cannot find a parent, otherwise sends a success response **without processing any operation**. `PacketQuestUpdateQuestVarRsp` writes IDs/retcode but no sequence; `PacketQuestUpdateQuestVarNotify` writes ID/values but no sequence. There is no dedicated test of these request/response semantics in the pinned source.

The older [Grasscutters/Grasscutter development handler](https://github.com/Grasscutters/Grasscutter/blob/development/src/main/java/emu/grasscutter/server/packet/recv/HandlerQuestUpdateQuestVarReq.java) is useful historical context: it loops operations and calls set/increment/decrement but lacks sequence validation; its negative-add branch even passes a negative number to a subtracting method. It must not be blindly restored for 7.3.

This is a definite schema-vs-handler discrepancy but **the exact 602731 operation, expected index/value, sequence ownership, replay rules and legitimate completion source are unverified**. Accepting arbitrary client operations could alter unrelated quest state; applying an additive request twice could corrupt progress. Do not copy the historical handler, make a guessed ACK sequence, force a variable, or spoof any client packet. Capture genuine local-client behavior before deciding a patch. A successful response is not proof that an operation was applied.

Other relevant source paths:

- `GameMainQuest.setQuestVar/incQuestVar/decQuestVar` mutate signed parent-scoped storage, enqueue accept/finish predicate notifications and send the current variable list. The general signed-variable/recheck fixes are handled separately in stage 4, not a special 602731 bypass.
- `ContentQuestVarEqual.matches` evaluates the actual parent variable and optionally checks event index and parent identity. `ConditionQuestVar*` handle start predicates. Real effective condition data for 602731 was not available here.
- Server quest/talk exec handlers can set, increase or decrease quest variables. `ExecBatchSetQuestVar` validates slots before writing and saves. They are legitimate authored paths; do not replace them with arbitrary packets.
- Lua `ScriptLib.GetHostQuestState/GetQuestState` read quest status. `AddQuestProgress` records a named progress counter and sends Lua-notify quest events. Group-variable API stores scene-group state separately; it is not evidence of a quest-var index/value. There was no quest-specific Lua script for this objective in permitted source input.

## 4. Later acts: plan by actual prerequisites

The current start table supplies Act VII head 6003 after 1606 and Act IX head 3034 after 1608, both rank 28. Its own Act VII source note says the morning time requirement is not enforced; a real playtest should still observe the normal time window. The older wiki identifies these chapter/main-quest groups (historical planning anchors only):

| Chapter | Known main quest IDs | Current evidence / next check |
| --- | --- | --- |
| 1606, VI | 6024, 6027, 6028 | Latest upstream live evidence stops at initial 602703/704. Test every required festival action, authentic variable progression and transition to 6028. |
| 1607, VII | 6003, 6022, 6023 | Latest walk reportedly reaches completion with skips across VI–X; real handoff from completed VI, time-window behavior, objective interactions remain untested here. |
| 1608, VIII | 6015, 6016, 6017 | Natural handoff per upstream reports; observe true start and finish of each main quest. |
| 1609, IX | 3034, 3035, 3036 | Start rule exists. Older wiki indicates missing-scene steps; current availability not inferred from historical counts. |
| 1611, X | 6034, 6035, 6036, 6038 | Historical wiki groups these mains here, and lists 6037 separately under chapter 6034. Do not assume chapter 1610 or force 6037 into the chain. Confirm current client/data. |

Blocked steps are reported individually, not smoothed into a chapter completion score.

## 5. Exact authorized local-client experiment (pending)

Prepare an isolated, backed-up test database and test account with a legitimately reached Act V completion, AR 28+, game/client version 7.3.0 and pinned server build. If a previously reached Act VI save is available, copy it into a separate test database only; compare fresh entry and loaded entry. Never modify the user's original save. No quest commands, artificial finish/skip, variable writes, reward grants, injected/replayed packets, or official-server interception.

### Scoped local trace

Use the existing server's decoded packet logger. Verify config structure locally and preserve original config. In the isolated test server only, temporarily set:
- `server.game.logPackets = "WHITELIST"`
- `server.game.isShowPacketPayload = true`
- `server.game.isShowPacketRawFields = true` if needed for unknown fields
- `server.debugWhitelist` initially `[9637,7777,3506,22427,22259,26297,179,20658,3146,26399,24530,28255,4107,8167]`

These are source-mapped QuestVar Req/Rsp/Notify, quest-state/progress reports, NPC-talk Req/Rsp, quest-content progress Req/Rsp, dungeon-enter Req/Rsp, scene-entry notify and completion Req/Rsp. If entry itself is blocked, additionally capture 282/22635 (DungeonEntryInfo), 9943/1371 (QuestTransmit), 4492/4095 and 29835/26449 (scene readiness/init). If a festival interaction has missing entities, inspect 22780/9256 and 23218/2136 for QuestCreate/DestroyEntity and 21946/28734 for QuestDestroyNpc. Opcode names in `PacketOpcodes.java` are source mappings; live wire verification is still required. Keep packet filters narrow; no login/token traffic, private communications, UIDs, authentication files or saves in public reports. Restore logging settings afterwards.

### Play and observe

1. Complete the prior act naturally. Record chapter/parent/child state and trigger time; 6024/6027/6028 must not appear completed out of order.
2. Enter night Nasha Town normally. Record point 1814/source scene and actual dungeon/loaded scene, existing group availability, transition and character-mode state. If scene/scripts unavailable, stop that path as **BLOCKED**, not skipped success.
3. Complete initial companion talks and approach the festival objectives. Public [guide](https://www.hoyodex.com/wiki/genshin-impact/the-night-the-moon-returns-home) describes several distinct festival booths and a concluding conversation, and a temporary Columbina-only story mode. Treat these as navigation hints, not authoritative variable IDs. Complete required activities one at a time and record each action's visible result and quest state.
4. Focus on 602731 while it is actually active. On the authorized local instance inspect **effective loaded finish condition** only for this step: type, variable index, target, comparison and logical combination. Compare actual before/after parent values read-only. Capture genuine request operation list in its original order with signed value, index, is_add flag, parent/child ids and sequence. Record response retcode/sequence and any subsequent notify. Redact identifiers unrelated to the quest.
5. Distinguish cases: **no request** (investigate interaction/minigame/dialogue/scene availability and authored exec); **request with no applied change** (bridge candidate above); **actual accepted stored value but objective not transitions** (condition/recheck candidate); **scene/script unavailable** (resource blocker, no bypass). Never fabricate the required index/value.
6. Repeat via same legitimate visible action only if game permits, observe natural duplicates/cancel behavior, relog using a backed-up test copy, and check counter persistence. No packet replay injection. Verify no duplicate action effects or rewards.
7. Concluding conversation, 602705 lock behavior, and 6028 transition must occur through normal client progress; check quest mode exits and original party returns. Confirm rewards once.
8. Continue VII–X using the table. In VII observe normal 08:00–12:00 window (see [public quest guide](https://wiki.hoyolab.com/pc/genshin/entry/9300?lang=en-us)). Record first missing scene/objective, exact quest ID and condition, data and version. Do not force or skip to reach later chapters.

The code already auto-skips some unplayable story content, and the automatic walk can force a step; if either occurs during a test, mark that item **AUTO-SKIPPED / NOT PLAYED**, preserve evidence and stop treating it as proof of playable progression. None of these statuses is PASS.

### Evidence required before a packet change

At minimum: one genuine successful interaction trace with nonempty QuestVarOp list, repeated/sequence behavior, exact effective finish predicate, observed no mutation, and evidence that the interaction itself authorizes the variable change. Then design narrow validation for a real active quest and exact parent ownership, valid index, signed addition semantics, sequence/replay behavior and persistence. Invalid-index, unknown, unrelated or stale requests must not advance state. A negative signed value is not itself invalid. Test legitimate operation, duplicate, malformed index, wrong parent, wrong/finished quest, restart/relog before any rollout. If this cannot be demonstrated, keep the bridge change blocked.

## 6. Deliverable and limits

19 source/table/schema assertions (14 pinned source-path SHA-256 values) were confirmed without game resources; their manifest is `NOD_KRAI_SOURCE_AUDIT.json`. No new Java functionality or tests for the speculative packet semantics were added. An existing general quest-variable condition bug is handled by the separate stage-4 task; it is not asserted to be the cause of 602731. No in-game validation, no unauthorized resources and no change to the project's default branch.
