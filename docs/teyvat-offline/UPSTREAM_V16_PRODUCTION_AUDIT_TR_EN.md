# Upstream-first production audit / Önce upstream üretim kodu denetimi

2026-12-29, 22:33 TRT. **First-pass source review, not a certified release.** Saf upstream [v7.3.0-16](https://github.com/propanisen/Grasscutter/tree/277606a80aa9816413410ce2c2fc96864e98065c) reference isolated in [reference branch](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/reference/upstream-v7.3.0-16-pristine). All former branches and saves remain intact. No deployment.

## Sonuç / Findings
- **İki gerçek istemci regresyonu bizim eklediğimiz kısıtlamalardan kaynaklandı.** Ham sahne token eşitliği native 7.3 bildirimlerini reddetti; Dungeon 1009 girişinde gerçek nokta113 ile görev verisindeki22 uyuşmadığından 2010101 tamamlanmadı. Saf v16 Dungeon ID'yi karşılaştırır; nokta kontrolü yok. Both source comparisons and native observations overturn prior synthetic-only guard assumptions.
- Stage5d wrong-point fixture 500209 had valid evidence of a mismatch, not proof that point equality is a universal invariant. Do not substitute a special-case allowlist for upstream compatibility. Stage5g–i synthetic stale-token controls likewise cannot certify raw wire semantics. Retain test history, remove these guards from the clean candidate unless separately proven necessary against v16 and native cases.
- **Third source-level risk:** Theater merge removed original v16 `SCENE_ROOM` branch in DomainDungeonHelper. The original v16 supports quest dungeon entry from both rooms and dungeons. This is not yet a native-confirmed failure. Keep upstream room logic in any clean integration.
- Confirmed useful real-play changes: drowning and fall respawn and later enemy death/respawn witnessed by player, not proof of all deaths. Preserve minimal statue/ordinary-transfer fix candidate; retest v16 and do not overwrite Theater changes.
- Audit scope: 49 QA production Java paths vs v15 (40 shared Stage5j), plus four distinct Theater integration production paths vs v16 = **53 unique production paths**. Seven QA files also changed upstream from v15→16. All compared blobs recorded. No unmodified upstream Theater classes attributed to our changes.
- Previous test results remain valid for their exact candidate and fixture, not proof of native correctness. No overall story completion percentage.
- **Sınıflandırma:** KEEP_RETEST: 17; HOLD: 16; ROLLBACK_REWORK: 9; KEEP_NATIVE: 2; MIXED_KEEP_TRACE: 2; MIXED_KEEP_RETEST: 2; TRACE_ONLY: 5. Mixed entries require hunk-by-hunk separation. HOLD does not mean a bug is disproved; only no automatic port. KEEP_RETEST is not release approval.

## Per-file inventory / Dosya bazında envanter
| Production path relative to emu/grasscutter | Initial decision | Change and existing evidence |
|---|---|---|
| `game/ability/AbilityMaxHpRatioHelper.java` | KEEP_RETEST | Ölü avatarın max HP değişiminden canlanmasını önle / keep dead HP zero; Stage3 baseline 1/3→3/3; ability isolated tests. |
| `game/ability/PredicateEvaluator.java` | KEEP_RETEST | Takım global değeri açıkça sıfırken avatar değerine düşme / avoid stale fallback; ColumbinaTeamGlobalValueTest; no native Lunar proof. |
| `game/dailytask/DailyTask.java` | HOLD | Geçersiz günlük görev ödül kimliğine karşı koruma / invalid reward guard; Stage3 daily fixtures; verify actual v16 board and reward. |
| `game/dailytask/DailyTaskManager.java` | HOLD | Eksik üretimde önceki board'u koru / preserve board on incomplete generation; DailyTaskEligibilityTest, DailyTaskLoginSyncTest; no day-boundary native run. |
| `game/dungeons/DungeonManager.java` | ROLLBACK_REWORK | Dungeon point/entry provenance; strict coupling / nokta otoritesi; Stage5d 15/15 seeded tests; real QA broken 2010101, do not port coupling blindly. |
| `game/dungeons/DungeonSystem.java` | ROLLBACK_REWORK | Nokta ve token taşıyan dungeon entry / point propagation; Same Stage5d coupling; original native flow must remain. |
| `game/entity/EntityGadget.java` | KEEP_RETEST | Authored worktop init options; only one-time application; Stage5e actual server chain 0/1→1/1; 3 invalid options, missing suites still blocked. |
| `game/entity/gadget/GadgetWorktop.java` | KEEP_RETEST | Worktop initial options wiring; Same Stage5e actual server fixture. |
| `game/gacha/GachaBanner.java` | HOLD | Chronicle chosen pool/type support; ChronicleSelectedPoolRegressionTest; observed wish is not controlled proof. |
| `game/gacha/GachaSystem.java` | HOLD | Chronicle pity/fate and selected pool; Same; no native baseline or normal economy validation. |
| `game/inventory/Inventory.java` | KEEP_RETEST / upstream conflict | Inventory changes trigger live quest accept; Stage4 combined 25/25, preserve v16 inventory changes and port exact hunk only. |
| `game/managers/ResinManager.java` | HOLD | Credit only actual resin interval grants; Stage3 server fixture, no native timing proof. |
| `game/managers/energy/EnergyManager.java` | KEEP_RETEST | Burstless depot energy NPE prevention; Stage3 baseline 1/4→4/4; no actual combat proof. |
| `game/player/Player.java` | KEEP_RETEST / upstream conflict | One-shot missing region trigger recovery; scope to authored group; QuestRegionTriggerRecoveryTest, revalidate exact v16 hunk; avoid replaying authored events. |
| `game/player/RespawnPositionHelper.java` | KEEP_NATIVE | Unlocked statue recognized by existing classification; Manual drown/fall recovery; RespawnPositionPlaytestRegressionTest. |
| `game/player/TeamManager.java` | KEEP_NATIVE / upstream conflict | Respawn via ordinary world transfer instead of initial entry; Manual drown/fall and later enemy death/respawn; preserve v16 Theater/team changes. |
| `game/quest/GameMainQuest.java` | MIXED_KEEP_TRACE | Live signed quest-var evaluation and parent scoping; QA trace; Stage4 red 0/4→4/4; preserve minimal fix separately from trace. |
| `game/quest/QuestManager.java` | MIXED_KEEP_TRACE | Item accept, async save request, deferred recheck; QA trace; Stage4 target 25/25, save baseline 1/4→4/4; save request not crash durability. |
| `game/quest/QuestWeatherAreaSupport.java` | HOLD | Weather area lookup without gadget; Stage5 76/76; actual source fixture candidate, native not demonstrated. |
| `game/quest/QuestWeatherRestore.java` | HOLD | Weather restoration uses area source; Stage5 76/76; re-evaluate against v16 weather. |
| `game/quest/RequiredStoryChapterSupport.java` | HOLD | Declared chapter begin-quest validation; Source fixture only; avoid introducing new progression gates. |
| `game/quest/conditions/BaseConditionQuestVar.java` | KEEP_RETEST | Negative quest variables are values rather than parent/missing sentinel; Stage4 red 0/3→3/3. |
| `game/quest/content/ContentEnterDungeon.java` | ROLLBACK_REWORK | Strict dungeon point mismatch rejects real correct entry; QA special-case patch; Native QA dungeon1009 actual113 vs authored22; door remained shut. v16 checks dungeon ID only. Stage5d wrong-point fixture is not adequate to justify regression. |
| `game/quest/exec/ExecRefreshGroupMonster.java` | KEEP_RETEST | Load authored cold monster group before refresh; Stage5 real fixture and 76/76 panel; port minimal. |
| `game/quest/exec/ExecRefreshGroupSuite.java` | KEEP_RETEST | Same-quest rollback retry for banned refresh only; Stage5b actual 39703 retry/control 1/1. |
| `game/quest/exec/ExecRegisterDynamicGroupOnly.java` | KEEP_RETEST | Handle optional literal zero dynamic-group argument; Stage5c actual 200922 0/1→1/1; parser 3/4→4/4. |
| `game/quest/exec/ExecSetWeatherGadget.java` | HOLD | Weather exec area-only lookup support; Stage5 weather panel; no native proof. |
| `game/world/InvestigationCooldown.java` | HOLD | Atomic cooldown timestamp expiry; InvestigationCooldownTest; validate v16 and persistence before port. |
| `game/world/InvestigationKillStore.java` | HOLD | Atomic legacy investigation save; InvestigationKillStoreTest; keep backup tooling, require crash/recovery controls. |
| `game/world/InvestigationSpawnHelper.java` | HOLD | Investigation target respawn/reward deduction/time refresh; InvestigationTargetRewardRoutingTest; revalidate current original. |
| `game/world/Scene.java` | MIXED_KEEP_RETEST / upstream conflict | Iterate all available grid levels; separate fallback spawn cleanup; Stage5f exact real authored level4 case, 3/4→4/4; fallback spawn unconfirmed. v16 overlap. |
| `game/world/World.java` | KEEP_RETEST / upstream conflict | Missing scene-root metadata refuses safely before world transfer; Stage5j real 20378 NPE→clean refusal + positive control; missing content remains missing. v16 overlap. |
| `scripts/SceneScriptManager.java` | MIXED_KEEP_RETEST / upstream conflict | Pending suite target ID, same retry, invalid suite ack and region event isolation; multiple independent hunks; Stage5b/c actual group/retry fixtures; invalid suite guard not native; preserve v16 changes; split each hunk. |
| `scripts/data/SceneGadget.java` | KEEP_RETEST | Import authored scene gadget options; Stage5e actual 0/1→1/1. |
| `scripts/serializer/LuaSerializer.java` | KEEP_RETEST | Lua strict authored integer option list; Stage5e actual 0/1→1/1. |
| `server/born/BornIntroGate.java` | KEEP_RETEST | Early activity manager null protection helper; Fresh QA startup observed null before init; six focused controls. Native phase affected by token regression so recheck pristine startup. |
| `server/game/GameSession.java` | TRACE_ONLY | Opt-in session lifecycle trace; Preserve standalone diagnostic, check disabled-mode equality. |
| `server/packet/recv/HandlerAddQuestContentProgressReq.java` | ROLLBACK_REWORK | Require post-ack presence for reported quest progress; Stage5i synthetic seeded early-packet fixture, not native ordering. Hold strict gate with scene authority cluster until real v16 failure. |
| `server/packet/recv/HandlerCutSceneFinishNotify.java` | TRACE_ONLY | Cutscene finish trace only; Do not forge scene events or log dialogue. |
| `server/packet/recv/HandlerEnterSceneDoneReq.java` | ROLLBACK_REWORK / upstream conflict | Raw token equality/order for enter done; QA fallback; Real native transform contradicts raw equality; Stage5h synthetic is inadequate. v16 overlap: preserve original. |
| `server/packet/recv/HandlerGetActivityInfoReq.java` | KEEP_RETEST | Early activity query response when manager absent; Fresh QA NPE, six grouped controls; retest pristine v16. |
| `server/packet/recv/HandlerNpcTalkReq.java` | TRACE_ONLY | NPC event trace; No behavior change desired. |
| `server/packet/recv/HandlerPlayerEnterDungeonReq.java` | TRACE_ONLY | Dungeon entry tracing; Preserve opt-in trace, no extra gates. |
| `server/packet/recv/HandlerPostEnterSceneReq.java` | ROLLBACK_REWORK | Raw scene post token guard / inferred native compatibility; Observed loading stall; 57/57 earlier phase token correspondences are evidence, not authority to impose strict validation. |
| `server/packet/recv/HandlerSceneInitFinishReq.java` | ROLLBACK_REWORK | Raw init-finish token equality; Observed native transform mismatch; retain regression tests without changing original semantics. |
| `server/packet/send/PacketDailyTaskDataNotify.java` | HOLD | Empty/stale daily board notification; DailyTaskLoginSyncTest; native day-change not proven. |
| `server/packet/send/PacketGetActivityInfoRsp.java` | KEEP_RETEST | Early activity response null-safe serialization; Fresh QA early NPE; confirm pristine behavior. |
| `utils/QaEventTrace.java` | TRACE_ONLY | Opt-in bounded structured QA events; Retain sanitized logs, ensure diagnostic off means no production behavior change. |
| `utils/QaNativeSceneSequence.java` | ROLLBACK_REWORK | Temporary native token sequence compensator for own strict guards; Retain as test evidence, not a new production authority. |
| `config/ConfigContainer.java` | HOLD | Explicit opt-in legacy Toy Medal migration UID config; Keep separate Theater candidate; default preserve balance; no native migration run. |
| `game/dungeons/DomainDungeonHelper.java` | ROLLBACK_REWORK | Merge removes upstream SCENE_ROOM dungeon entry support; Source diff shows v16 room support removed during integration; serious regression risk, not native reproduced. Restore upstream exactly in any rebase. |
| `game/theater/TheaterManager.java` | HOLD | Theater migration no unconditional old medal wipe; Keep separate save-protection hypothesis; actual legitimate balance migration needs test. |
| `game/theater/TheaterMedalMigration.java` | HOLD | Migration requires reviewed UID and exact historical state; Separate Theater regression tests; not part of story candidate. |

[Machine-readable full blob IDs and evidence](UPSTREAM_V16_PRODUCTION_AUDIT.json).

## Rebuild gate / Yeni aday kabul ölçütü
1. Start clean v16 (never force-push existing branches or deploy to normal game). Run original release/fixture baseline. Extract minimal changes from upstream-relative diff; preserve original behavior where no defect is reproduced.
2. P0: test original dungeon matching (native observed dungeon1009, authored22 actual113); originally valid room and dungeon paths; actual trigger chain remains expected. Keep fixture proving wrong entry separately, without general point gate. Test original init/done/post order using sanitized observed event shape, not guessed packet IDs or manufactured completion.
3. Reapply native-supported respawn only if v16 still reproduces; preserve original v16 TeamManager/Player/World/Scene/Inventory/SceneScriptManager/HandlerEnterSceneDoneReq edits. Reapply isolated source-proven signed variables, worktop initial options, cold-group, grid range, dynamic arg handling and clean missing-metadata refusal individually with red/green/control.
4. Test/diagnosis only branches and opt-in logging remain. No game assets, raw private logs, save data or binary uploads. No actual client restart until separately needed.
5. Use aggregate native QA telemetry (not raw private data) to identify valid order/range and automate regression fixtures. Distinguish normal 1x, accelerated, mixed/unknown and simulated. No inferred completion.
6. Continue to next story blocker after each safe candidate checkpoint; upstream updates tracked independently. No broad rewrite. No training or paid resources.

## Evidence references
- [Prior Stage4](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/community/story-candidate-stage4-20261228/docs/teyvat-offline/STAGE4_CANDIDATE.md)
- [Live respawn candidate](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/community/playtest-fixes-20261229/docs/teyvat-offline/PLAYTEST_FIXES_20261229.md)
- [Stage5d](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/community/story-candidate-stage5j-20261229/docs/teyvat-offline/qa-research/STAGE5D_DUNGEON_POINT_CANDIDATE.md), [Stage5e](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/community/story-candidate-stage5j-20261229/docs/teyvat-offline/qa-research/STAGE5E_AUTHORED_WORKTOP_CANDIDATE.md), [Stage5f](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/community/story-candidate-stage5j-20261229/docs/teyvat-offline/qa-research/STAGE5F_NEARBY_VISION_CANDIDATE.md), [Stage5j](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/community/story-candidate-stage5j-20261229/docs/teyvat-offline/qa-research/STAGE5J_MISSING_DUNGEON_METADATA_GUARD.md).
- [QA-only door patch retained as historical experimental candidate](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/commit/89b276c979666a6ec53be9cd0bbf0c84ed14bbcb). Not a clean-v16 fix or native accepted.
- Complete log analysis and independent pristine-source tests pending in separate branches. No raw log publication.
