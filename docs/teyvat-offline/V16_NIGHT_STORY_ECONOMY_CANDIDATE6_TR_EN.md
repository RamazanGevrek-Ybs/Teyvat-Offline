# v16 clean night story/economy candidate 6 — TR/EN

## TR — 30 Aralık 03:33 TRT
Kaynak 499967653cab07bc5ad4b34b3f5de120db48aa23; aday5 rapor e15ec15. Altı ayrı mekanizma, yedi üretim kaynak dosyası. GitHub 15/15 kaynak/test blob eşleşmesi.

| Mekanik | Kanıt | Geçerli panelde eski aday5 kırmızı vaka |
|---|---|---:|
| Gerçek quest alan açılışını Player save çağrısına ulaştırma (7212301 ve scalar), fog kontrolü aynı | f698575 | 2 |
| Balıkçılıkta eski/yok balık veya havuz için yem harcanması ve yanlış yakalama ödülü engeli | fa5361b | 4 |
| Sunak ödül geçmişi bozuksa harcama/ödül engellenir, geçerli dosya atomik yazılır | f6c82ef | 4 |
| Düşman drop yayımlama kısmi başarısızlıkta bütün batch'in tekrar ödül verilmesi engellenir | c97114c | 3 |
| Pazarlık: geçerli işlem retcode ve kayıt, bitmiş/gereksiz isteği tekrar uygulamama | 0c2c915 | 6 |
| Simya çoklu çıktı kapasite kabulü ve doğru miktar | d9dc89c | 2 |

Geçerli 7.3 panel aynı 570/591→**591/591**, 0 başarısız/atlanan/iptal; önceki 555 kontrol korunuyor. Arşiv 99 class-only sınıf, 506527 bayt; resmi v16 JAR ile birebir tekrar 591/591. Bu, bütün upstream testleri geçti demek değildir.

**Geniş ek deneme:** orijinal @Tag("pending73") OfferingRequestTest sınıfı tam seçildiğinde baz 570/631, aday 591/631; aynı 40 eski 7.2 wire/opcode testi her iki tarafta başarısız. Kodda eski 148/20556 vb ile güncel 7.3 sabitleri farklı; upstream kendi CI'dan pending73 sınıfını dışlıyor. 40 vaka silinmedi veya gevşetilmedi. Geçerli panelde aynı sınıfın iki 7.3 bağımsız yöntemi açıkça seçildi (TPS stamina restore, unknown opcode no-sniff). Yeni gerçek OfferingHelper API/ledger fixture 7 test ayrı dahil. Diğer bağımsız enemy-drop geniş panelindeki iki ek kaynak bağımlı kontrol de bulunamadı; bunlar başarı olarak sayılmıyor.

SHA256 artifact `95edee9c559b50ea84503970b16520dae18de4654ba5821fec62df4c9b52f3e3`; geçerli baz `13162572cbde74413553a75d6338b022df67b958837acd294cfd670eea757dd1`, aday `d0d077a9e7eef3853a308e1b5b985569945c7d8a36a738f56be09168de8d9f51`, archive `3a4be7f1b14a3fbe4246f0278759fc96bb2028539ae1623bc67b62c26e170ee2`; geniş baz `3bc57abb4e125a63f78bd49ec215790d1ccf3d7c24b1a9634cc6c7543bd5d843`, geniş aday `fcc6c258adad988f87bc1e2bc08ef0a8f275dee4513a64b38adf09cec960a772`.

Gerçek istemci, MongoDB, gerçek kaynakların authored balık/simya verileri, sunak değerleri ve partial drop recovery, exact taş ve eskort hâlâ ayrı native testler. Mevcut generic pazarlık bütçe, fiyat, mood-limit davranışı değiştirilmedi. Kalıcı hesap yok, aday kurulu değil, kullanıcının bilgisayarı/interneti/Colab/ücretli servis kullanılmadı.

## EN
Six selectively integrated fixes, exact blobs; matched supported panel 570/591→591/591, repeated on exact class-only archive. Expanded old @Tag pending73 OfferingRequestTest panel 570/631→591/631 with 40 identical pre-existing 7.2 wire failures; no tests removed or weakened. Two independent original controls intentionally retained. Two independent drop tests blocked by missing authored resources. No full-suite/native gameplay or MongoDB claim. No deployment, normal save or account edits.

### Reproduction selector inventory
```
--select-class emu.grasscutter.game.entity.ClientGadgetOwnerChainTest
--select-class emu.grasscutter.game.entity.ConfigRouteSwitchPublicationTest
--select-class emu.grasscutter.game.dungeons.DungeonPlayerReadyTest
--select-class emu.grasscutter.game.player.AvatarCustomizationAndPartyTest
--select-class emu.grasscutter.game.player.AvatarRosterRegressionTest
--select-class emu.grasscutter.game.player.RespawnPositionPlaytestRegressionTest
--select-class emu.grasscutter.game.player.TrialAvatarSelectionTest
--select-class emu.grasscutter.game.quest.Native37303GroupClearPredicateContractTest
--select-class emu.grasscutter.game.quest.NativeFailurePlotRollbackContractTest
--select-class emu.grasscutter.game.quest.QuestVariableFinishRecoveryTest
--select-class emu.grasscutter.game.quest.conditions.SignedQuestVariableConditionTest
--select-class emu.grasscutter.game.theater.TheaterEntityNamesTest
--select-class emu.grasscutter.game.theater.TheaterEventsTest
--select-class emu.grasscutter.game.theater.TheaterGuestsTest
--select-class emu.grasscutter.game.theater.TheaterRecordTest
--select-class emu.grasscutter.game.theater.TheaterReviewTest
--select-class emu.grasscutter.game.theater.TheaterRunTest
--select-class emu.grasscutter.game.theater.TheaterSeasonsTest
--select-class emu.grasscutter.game.theater.TheaterWavesTest
--select-class emu.grasscutter.game.world.SceneNearbyVisionGroupsTest
--select-class emu.grasscutter.scripts.SceneGroupGridsTest
--select-class emu.grasscutter.server.packet.recv.OriginalV16ReferenceBehaviorTest
--select-class emu.grasscutter.game.entity.gadget.GadgetWorktopNativeOptionsCrossVersionTest
--select-class emu.grasscutter.game.entity.gadget.GadgetWorktopNativeOptionsTest
--select-class emu.grasscutter.game.entity.gadget.GadgetWorktopConcurrencyTest
--select-class emu.grasscutter.scripts.serializer.LuaSerializerBooleanFieldTest
--select-class emu.grasscutter.game.quest.exec.RegisterDynamicGroupZeroFlagContractTest
--select-class emu.grasscutter.game.quest.NativeQuestContinuationTest
--select-class emu.grasscutter.game.quest.exec.ColdGroupRefreshDispatchTest
--select-class emu.grasscutter.game.entity.PlatformPointArrayInitialRouteTest
--select-class emu.grasscutter.game.entity.PlatformPointArrayTest
--select-class emu.grasscutter.game.entity.ConfigRouteDeadlineTest
--select-class emu.grasscutter.scripts.PendingSuiteRepeatStateTest
--select-class emu.grasscutter.game.dungeons.challenge.factory.MissingChallengeDataTest
--select-class emu.grasscutter.game.quest.NativeGiftClockReplayContractTest
--select-class emu.grasscutter.server.packet.recv.QuestEntityMissingMetadataTest
--select-class emu.grasscutter.game.world.GatherRefreshPrecedenceTest
--select-class emu.grasscutter.game.world.OpenWorldRefreshLookupTest
--select-class emu.grasscutter.game.world.LocalGatherCooldownMetadataTest
--select-class emu.grasscutter.game.quest.QuestAreaTriggerMetadataTest
--select-class emu.grasscutter.game.quest.QuestAreaMonsterFilterTest
--select-class emu.grasscutter.game.dailytask.DailyTaskTideRestoreTest
--select-class emu.grasscutter.game.dailytask.DailyTaskGroupLifecycleTest
--select-class emu.grasscutter.scripts.service.MonsterListenerDispatchTest
--select-class emu.grasscutter.game.quest.exec.QuestDynamicRegistrationPersistenceTest
--select-class emu.grasscutter.game.quest.exec.QuestUnlockAreasTest
--select-class emu.grasscutter.database.RewardGrantJournalTest
--select-class emu.grasscutter.game.combine.CombineRequestFailureTest
--select-class emu.grasscutter.game.dungeons.DomainClaimCompletionAuthorityTest
--select-class emu.grasscutter.game.dungeons.DomainClaimPaymentPreflightTest
--select-class emu.grasscutter.game.dungeons.DomainClaimPaymentSnapshotTest
--select-class emu.grasscutter.game.dungeons.DomainClaimRunIdentityTest
--select-class emu.grasscutter.game.dungeons.DomainDropRollerTest
--select-class emu.grasscutter.game.dungeons.DomainDropSafetyTest
--select-class emu.grasscutter.game.dungeons.DomainEntryInitializationTest
--select-class emu.grasscutter.game.dungeons.DungeonAndChallengeLifecycleTest
--select-class emu.grasscutter.game.dungeons.DungeonCheckpointRegressionTest
--select-class emu.grasscutter.game.dungeons.DungeonFirstPassTest
--select-class emu.grasscutter.game.dungeons.DungeonGroupClearTest
--select-class emu.grasscutter.game.dungeons.DungeonRestartExecutionV73Test
--select-class emu.grasscutter.game.dungeons.DungeonReviveTest
--select-class emu.grasscutter.game.dungeons.DungeonSettlementTest
--select-class emu.grasscutter.game.dungeons.WeeklyBossDropResolverTest
--select-class emu.grasscutter.game.dungeons.WeeklyBossPaymentTest
--select-class emu.grasscutter.game.entity.gadget.GadgetChestBossClaimTest
--select-class emu.grasscutter.game.entity.gadget.GatherInteractHelperTest
--select-class emu.grasscutter.game.entity.gadget.chest.WorldChestAutoCollectTest
--select-class emu.grasscutter.game.inventory.InventoryRewardAdmissionTest
--select-class emu.grasscutter.game.player.WeeklyBossClaimStateTest
--select-class emu.grasscutter.game.reward.RewardClaimFlowTest
--select-class emu.grasscutter.game.player.WeeklyBossCalendarGuardTest
--select-class emu.grasscutter.game.dungeons.WeeklyBossClaimCalendarIntegrationTest
--select-class emu.grasscutter.game.quest.exec.ExecDelAllSpecificPackItemTest
--select-class emu.grasscutter.game.quest.ExecInitTimeVarAuthoredTest
--select-class emu.grasscutter.game.entity.gadget.GatherPointMetadataGuardTest
--select-class emu.grasscutter.game.entity.gadget.GatherPointPersistenceTest
--select-class emu.grasscutter.game.quest.InventoryQuestAcceptanceEventTest
--select-class emu.grasscutter.game.quest.LoginRewindSceneProvenanceTest
--select-class emu.grasscutter.game.quest.exec.QuestGameTimeAuthoredFlagTest
--select-class emu.grasscutter.game.quest.exec.QuestRandomSuiteDispatchTest
--select-class emu.grasscutter.game.quest.HistoricalItemAcceptConditionTest
--select-class emu.grasscutter.game.player.LoginTransientWorldOriginTest
--select-class emu.grasscutter.game.entity.BurstlessAvatarEnergyGainTest
--select-class emu.grasscutter.game.hangout.HangoutRewardAdmissionTest
--select-class emu.grasscutter.game.quest.LiveActivityAcceptConditionTest
--select-class emu.grasscutter.server.packet.send.PortalSnapshotAdmissionTest
--select-class emu.grasscutter.game.managers.ResinRechargeAuthorityTest
--select-class emu.grasscutter.server.packet.recv.WeaponAscensionAuthorityTest
--select-class emu.grasscutter.game.dungeons.DungeonCheckpointMetadataTest
--select-class emu.grasscutter.game.managers.forging.ForgeOutputResourceGuardTest
--select-class emu.grasscutter.game.world.NpcActiveSuiteNotifyTest
--select-class emu.grasscutter.game.shop.ShopLedgerDeadlineTest
--select-class emu.grasscutter.game.quest.exec.UnregisterGroupReceiptTest
--select-class emu.grasscutter.game.managers.cooking.CompoundRecipeAuthorityTest
--select-class emu.grasscutter.game.world.ExploreClaimsPersistenceFailureTest
--select-class emu.grasscutter.game.world.ExploreClaimsTest
--select-class emu.grasscutter.game.entity.gadget.GenericGatherAdmissionTest
--select-class emu.grasscutter.server.packet.recv.ItemGivingRequestTest
--select-class emu.grasscutter.game.player.TemporarySceneTagReceiptTest
--select-class emu.grasscutter.game.player.TemporarySceneTagTest
--select-class emu.grasscutter.server.packet.recv.BargainOfferReceiptTest
--select-class emu.grasscutter.game.combine.CombineOutputAuthorityTest
--select-class emu.grasscutter.game.fishing.FishingDataTest
--select-class emu.grasscutter.game.fishing.FishingLiveCatchAuthorityTest
--select-class emu.grasscutter.game.drop.InvestigationDropPublicationTest
--select-class emu.grasscutter.game.entity.gadget.OfferingLedgerPersistenceTest
--select-class emu.grasscutter.game.quest.exec.QuestAreaSaveReceiptTest
--select-method emu.grasscutter.game.entity.gadget.OfferingRequestTest#tpsStaminaRestoresFromOfferingProgressWithoutStackingOrRefilling()
--select-method emu.grasscutter.game.entity.gadget.OfferingRequestTest#unknownOpcodesAreNeverSniffedAsOfferingRequests()
```
