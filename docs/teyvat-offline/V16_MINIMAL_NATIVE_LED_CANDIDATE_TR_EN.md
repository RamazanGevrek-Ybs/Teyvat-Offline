# Minimal upstream-first combined candidate / Saf v16 asgari birleşik aday

**Not deployed, no client acceptance / Kurulmadı, gerçek istemci kabulü yok.**
Original v16 277606a exact release JAR SHA256 63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5. Exactly five production source paths: signed variable comparator BaseConditionQuestVar, GameMainQuest current variable completion, QuestManager saved-var recheck (not other inventory/global changes), TeamManager native respawn transfer + RespawnPositionHelper statue recognition. The latter preserves all other v16 TeamManager code. Original ContentEnterDungeon, SceneInitFinish/EnterSceneDone/PostEnterScene handlers, DomainDungeonHelper room support and Theater remain intact.

## Evidence / Kanıt
- Signed variables [1/4→4/4](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/bc20604816951815a033b6328d3e865fe735781f/docs/teyvat-offline/V16_SIGNED_QUEST_VAR_TR_EN.md), original positive control PASS.
- Current variable [1/5→5/5](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/613bb7c0bfafd8aed47e8d12bfcf952be0ff082e/docs/teyvat-offline/V16_CURRENT_QUEST_VAR_FINISH_TR_EN.md), original talk-only control PASS.
- Respawn [1/3→3/3, expanded 59/59](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/186fea769a3ed1ce55ee160a7c9179742b65c8f8/docs/teyvat-offline/qa-research/PRISTINE_V16_RESPAWN_PORT_TR_EN.md).
- Combined exact compiled classes before the unchanged official v16 JAR; one JUnit process, Java21 cloud, **68/68 passed, zero failed/skipped**, 4,253 ms. 59 previous focused controls +4+5. No full Gradle build, client or authorized local game resources loaded; test-only isolated runtime and synthetic fixtures. Previous native death/respawn evidence belongs to prior candidate, not this combined build.
- Individual source and test remote blob readbacks verified. Existing tests not removed. No binary, logs, personal save, resources or client uploaded.
- [Native aggregate 10 sessions](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/f8b455ebdfc41f793b5c16b6bd3daf2b571274c8/docs/teyvat-offline/QA_HUMAN_SESSION_AGGREGATE.md); next focus is actual 37603 failure recovery and 37303 group-clear plus source-proven fixes on v16. No forced finish, raw token equality or strict old point checks reintroduced.
- Scope of test classes and compiled SHA256 (relative cloud artifact names only):
```
emu.grasscutter.game.dungeons.DungeonPlayerReadyTest
emu.grasscutter.game.player.AvatarCustomizationAndPartyTest
emu.grasscutter.game.player.AvatarRosterRegressionTest
emu.grasscutter.game.player.RespawnPositionPlaytestRegressionTest
emu.grasscutter.game.player.TrialAvatarSelectionTest
emu.grasscutter.game.quest.QuestVariableFinishRecoveryTest
emu.grasscutter.game.quest.conditions.SignedQuestVariableConditionTest
emu.grasscutter.game.theater.TheaterEntityNamesTest
emu.grasscutter.game.theater.TheaterEventsTest
emu.grasscutter.game.theater.TheaterGuestsTest
emu.grasscutter.game.theater.TheaterRecordTest
emu.grasscutter.game.theater.TheaterReviewTest
emu.grasscutter.game.theater.TheaterRunTest
emu.grasscutter.game.theater.TheaterSeasonsTest
emu.grasscutter.game.theater.TheaterWavesTest
emu.grasscutter.server.packet.recv.OriginalV16ReferenceBehaviorTest
542dd1cf3a379926e2c00dba6f191322aa7d4e25c880b05fa56d78de5c5771c4  pristine-v16-respawn/classes/emu/grasscutter/game/player/RespawnPositionHelper.class
a0622cce1b612dbe0a4107e4cef0d1ce68c0cf95859612ec35d8380a5a0f1407  pristine-v16-respawn/classes/emu/grasscutter/game/player/TeamManager$PendingQuestTeamLock.class
ef1c7eaa1af312b686f5421f977207d1b42dcecd658a9de81a8da57f8ded4fa2  pristine-v16-respawn/classes/emu/grasscutter/game/player/TeamManager.class
45b99ea3d2991760d755e54b3dddc99d236e9dd8ae3eb6e3d1eb7e45969670df  v16-signed-var/pclasses/emu/grasscutter/game/quest/conditions/BaseConditionQuestVar.class
f604f98a111cf96088f561037f36c069cad77d346f5f3e8608ca567df4b23604  v16-var-current/pclasses/emu/grasscutter/game/quest/GameMainQuest.class
af1c7fde92896c73909d6efbf0a4edc4ea3e08141fb7d65d2834a5e513ce852d  v16-var-current/pclasses/emu/grasscutter/game/quest/QuestManager$1.class
3a15aad88513bc5b5441393880d08556e31cdbc7f7de181fcf9bdb1ccdc599ff  v16-var-current/pclasses/emu/grasscutter/game/quest/QuestManager$BatchClose.class
31b351867b95e6df7e14acf29db0d7d22b99f2fbca3aee8f4bf10b617984dfdc  v16-var-current/pclasses/emu/grasscutter/game/quest/QuestManager$QuestEventsPendingException.class
997fee5f8c4385aea5d49252e4a394387408f0493059d0d4ffa8de086fcc20ef  v16-var-current/pclasses/emu/grasscutter/game/quest/QuestManager.class

```
TR: Saf orijinal sürüm üzerinde bağımsız kanıtlanan üç küçük düzeltme birleştirildi. Üretim kodunda sadece beş dosya değişti, orijinal sahne/zindan kabul davranışı aynen korundu. 68/68 test geçmesi tam hikâyenin oynanabilir olduğu anlamına gelmez; gerçek istemci doğrulaması sonraki toplu kabul testinde. Eski save ve branşlar korunmuştur.
