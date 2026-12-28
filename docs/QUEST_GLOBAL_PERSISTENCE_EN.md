# Quest global variable persistence boundary

Reference: stage3 candidate `62d678fb030e5f11e7d9eeabf2ffb57e197c4bd3`. Scope: shared authored quest/talk global-variable state; no game assets, live account, resource pack, user computer or real MongoDB used.

## Before

- `Player` is the Morphia `players` entity and owns `questGlobalVariables`; `GameMainQuest` is the distinct `quests` entity.
- `QuestManager.setQuestGlobalVarValue`, `incQuestGlobalVarValue`, `decQuestGlobalVarValue` update the player's map and call `triggerQuestGlobalVarAction`, which publishes content/condition events and `PacketQuestGlobalVarNotify`. The three mutation paths did not request a Player save.
- Authored quest dispatch reaches these methods via `game.quest.exec.ExecSet/Inc/DecQuestGlobalVar` (the set handler also supports lists). Authored talk finish actions reach them via `game.talk.exec.ExecSet/Inc/DecQuestGlobalVar`.
- `GameQuest.save()` reaches the parent quest document; `TalkManager.saveTalkToQuest()` likewise saves the parent quest. Neither constitutes a write request for the player's global-variable map. Therefore an authored action could publish progression with no corresponding Player write request until some unrelated later player save or autosave.

## After

Only the three mutation paths call a small helper that requests `Player.save()` before forwarding their existing notifications and event logic. Value calculations, protocol, existing event order relative to one another and default-variable read behavior are unchanged. Public `triggerQuestGlobalVarAction` stays untouched because callers such as `OfferingHelper` may own their own persistence boundary.

`Player.save()` schedules the existing asynchronous database write; it is not a synchronous durability or atomicity guarantee. The repair does not claim that a process crash cannot occur between queueing and Mongo acknowledgement, nor that separate quest and player documents are transactional. No real cross-version save was tested.

## Deterministic regression

`QuestGlobalVarPersistenceTest` exercises the actual quest and talk action dispatchers on a synthetic Player subclass. The recording Player captures requested save-time map snapshots and parses actual outgoing `QuestGlobalVarNotify` protobufs. Tests cover list-based quest SET, talk INC, quest DEC and a default read negative control. The assertion requires save-before-notify for each mutation and exact unchanged global-variable values; the read alone must not request a save or notification.

**Actual RED/GREEN results (2026-12-28, cloud Java tests):** old code 1/4 passed, three failures exactly expected, all reporting empty save-request snapshots despite changed variables. After the helper, 4/4 passed (zero skipped/errors). The root ran this class alongside other stage4 changes/tests; the reported 4/4 is this class's own JUnit XML, not a claim that the entire combined run or game is green.

Reproduce:
```sh
./gradlew test -PskipHandbook=1 -PexcludeTags=integration,pending73 \
  --tests '*QuestGlobalVarPersistenceTest'
```

Follow-up real-game validation requires an authorized client, a disposable restored save and actual Mongo persistence observations. Finish an authored global-variable action, verify the Player document and related quest progress after writer drain, cleanly restart and verify the same value/reward eligibility. Crash-injection and cross-release migration are separate unverified tests.
