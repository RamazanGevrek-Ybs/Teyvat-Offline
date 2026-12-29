# Minimal v16 candidate + nearby grid / Dar v16 adayı + görüş gridi

Parent 8edc6c5, pristine official release SHA 63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5. One new production hunk in Scene.java, all available configured vision levels rather than fixed four; preserves upstream v16 Theater and prior legitimate paths. Independently verified original 5/6→6/6, expanded 51/51 [proof](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/5e008207dbc109e329d144bbaa18212e8aecb4cd/docs/teyvat-offline/qa-research/PRISTINE_V16_NEARBY_PORT_TR_EN.md). Native-derived 37303, 37603, 30303 controls added without altering production logic ([12/12 pristine evidence](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/f8c52bf175f182c1656b165f673347adbc1163e3/docs/teyvat-offline/QA_V16_NATIVE_FAILURE_PLOT_CONTRACT.md)).

Combined original JAR + exact compiled overlays and test-only classes, Java21 isolated cloud CPU: **86/86 passed, 0 failed, 0 skipped, 5071 ms**, 68 previous +6 grid +12 native-derived. No native client, full build, game resources or save accessed. The source/fixture evidence is not performance or story completion. Four new files exact remote readbacks. No deployment.

TR: Saf v16'nın görüş grid sınırında gerçek kaynak hatası bulundu ve tek döngüyle düzeltildi. 37303/37603/30303 mekanizmaları zaten orijinalde ilgili testlerden geçiyor, değiştirilmedi. Kombine test 86/86; doğrudan oyun oynanışını veya performansı kanıtlamaz. Eski dallar ve save korunur. Sırada başlangıç worktop seçenekleri ve diğer ayrı doğrulanmış portlar.

Test classes and evidence hashes:
```
emu.grasscutter.game.dungeons.DungeonPlayerReadyTest
emu.grasscutter.game.player.AvatarCustomizationAndPartyTest
emu.grasscutter.game.player.AvatarRosterRegressionTest
emu.grasscutter.game.player.RespawnPositionPlaytestRegressionTest
emu.grasscutter.game.player.TrialAvatarSelectionTest
emu.grasscutter.game.quest.Native37303GroupClearPredicateContractTest
emu.grasscutter.game.quest.NativeFailurePlotRollbackContractTest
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
emu.grasscutter.game.world.SceneNearbyVisionGroupsTest
emu.grasscutter.scripts.SceneGroupGridsTest
emu.grasscutter.server.packet.recv.OriginalV16ReferenceBehaviorTest
cf612073c7b25a085c8044c8e893cf0cd46086de4f220038973009e7f4ab51ef  v16-clean-minimal2/integrated.log
c7ff92d49a1fd3beb027a42ab630d0db3e91f16db573617dce44d3ff6c051272  pristine-v16-nearby/classes/emu/grasscutter/game/world/Scene.class
b318e8d9cd766fa34bc7989d6025751b183d70ba2644a69ff15d73a98739e506  pristine-v16-nearby/classes/emu/grasscutter/game/world/Scene$DamageListener.class
```
