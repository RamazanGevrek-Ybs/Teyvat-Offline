# V16 — Kalıcı doğal ekonomi adaylarının entegrasyonu / Permanent natural economy integration

**Durum / Status:** ayrı, çalıştırılmamış entegrasyon adayı; canlı sunucu veya gerçek kayıt değişmedi. Yalnız kod birleştirme, CPU Java overlay derlemesi ve sentetik/yerel testler. 
**Merge:** `94c6e669248fd2c5ce7f3b51cb0f300724554c45` tree `fb170c4f952694693092fb4d660df770f87c1c0f`.

Gerçek dört-parent merge; ortak temel `f27b9f6769d808198a71df1ea378cda5771936e6` ve üç bağımsız adayın orijinal commit geçmişleri:
- Lonca / Guild `afdd71de4da6ef4adcbbe3e615c87cd953272482`
- Welkin `4b706f628bd636139b5c455c3a8b9ed5ae816708`
- Mondstadt commissions `5981346045bf7ce15782fcddfae4f5092baaf8e7`

29 değişen dosyanın tek örtüşmesi Player.java. Welkin kaynak blob'u bozulmadan aynı dosyada activities-ready arkasına tek lonca giriş çağrısı eklendi. Inventory.java değişmedi; gerçek native inventory admission API'si kullanıldı. DailyTaskManager, paket bildirimleri, ayrı Mongo helper ve Welkin scheduler değişiklikleri kendi kaynak blob'larıyla birleştirildi. Ana profil, banner, BP, istemci ve diğer kodlar bu merge kapsamı dışında. Tek bir test veya kaynak değiştirilerek sonucu yeşile çevirme yapılmadı.

## Güvenlik / Safety
- `TEYVAT_NATURAL_GUILD_ENABLED` ve `TEYVAT_OFFLINE_WELKIN_EXPERIMENT` açıkça 1 olmadan ilgili deneysel akışlar kapalı; permanent profile şartı ayrıca devam ediyor.
- Mondstadt `certifiedNaturalCommissionIds()` halen boş `Set.of()`; dört doğal istemci sertifikası olmadan board veya ödül yayınlanmıyor. Test kimlikleri üretime taşınmadı.
- Guild ayrı day/week koleksiyonu, Welkin tek player belgesi; beklenen crash/reload ve yedek/restore kanıtı henüz yok. Test kullanıcılarının DB mapping değişimleri yalnız sentetik bellekte.
- Ücretli hizmet, Colab, kullanıcı bilgisayarı, oyun dosyası, gerçek kayıt/şifre hiç kullanılmadı. Sunucuya deploy edilmedi.

## Ölçüm / Evidence
17 gerçek Java üretim kaynağı, aynı v16 resmi fat JAR, permanent policy ve Lombok 1.18.48 ile tek derlemede 37 class dosyasına derlendi. Aday Player ve DatabaseHelper aynı derlemede; ilgili çağrılar typecheck edildi. Yeni özellik birliği 35/35 (lonca 16 + Welkin 8 + Mondstadt 11), ayrı Welkin opt-in gate 1/1. Geniş birleşik panel 236 testte 220 başarılı, 16 eski `PlayerLevelRewardClaimTest` protokol beklentisi hatası. Aynı 16 hata f27 referansında (aday dosyalar yokken) 0/16 ve tam aynı test kimlikleriyle yeniden üretildi. Güncel ayrı v7.3 PlayerLevelRewardClaimV73Test dahil geçerli 27 test sınıfı yeniden çalıştırıldı: **220/220 başarı, 0 başarısız, 0 skip**. Eski testler silinmedi/değiştirilmedi; eski protokol paneli ayrı blocker olarak kaydedildi. GitHub exact source/report readback 29/29 ve Git dört-parent doğrulaması başarılı.

Gerçek Mongo yok; istemci, kayıt dayanıklılığı, yedek üstünde geri yükleme, gün/hafta rollover ve bütün özelliklerin opt-in canlı birleşimi test edilmedi. Bu entegrasyon yalnız adaydır. Gerçek native acceptance tamamlanana kadar off/empty gate değişmemelidir.

## English summary
This is a genuine merge with four parents, preserving the shared permanent-profile base and all three independently reviewed feature histories. Exactly one overlap (Player.java) was resolved by retaining the Welkin implementation and inserting the one guild login hook after activities-ready. No Inventory source edits; native admission calls were compiled against the server API. Both explicit experimental flags remain default-off, and the certified Mondstadt set remains empty. 17 production sources compiled to 37 classes; 35/35 feature tests, 1/1 separate Welkin opt-in gate, and 220/220 current v7.3 focused union tests. The full 236-test diagnostic included 16 identical legacy rank-protocol failures reproduced against the base, not caused by this integration; no tests were removed from the repository. All 29 merged file contents were read back exactly and the four parents verified. No real Mongo, real game client, production save, or local user device activity occurred. No deployment.

### Compiled top-level source classes (17)
- emu.grasscutter.database.DatabaseHelper
- emu.grasscutter.game.combine.CombineManger
- emu.grasscutter.game.dailytask.DailyTaskManager
- emu.grasscutter.game.dungeons.DomainStatueDropService
- emu.grasscutter.game.entity.EntityMonster
- emu.grasscutter.game.entity.gadget.GadgetChest
- emu.grasscutter.game.entity.gadget.GadgetGatherObject
- emu.grasscutter.game.entity.gadget.GadgetGatherPoint
- emu.grasscutter.game.entity.gadget.chest.WorldChestLootHelper
- emu.grasscutter.game.guild.NaturalGuildLedger
- emu.grasscutter.game.guild.NaturalGuildMissions
- emu.grasscutter.game.guild.NaturalGuildMongoStore
- emu.grasscutter.game.player.OfflineWelkinPolicy
- emu.grasscutter.game.player.Player
- emu.grasscutter.server.packet.send.PacketDailyTaskDataNotify
- emu.grasscutter.server.packet.send.PacketWorldOwnerDailyTaskNotify
- emu.grasscutter.task.tasks.MoonCard

### Broad test selectors (28 including legacy compatibility diagnostics)
- emu.grasscutter.database.RewardGrantJournalTest
- emu.grasscutter.game.achievement.AchievementRewardClaimTest
- emu.grasscutter.game.combine.CombineRequestFailureTest
- emu.grasscutter.game.dailytask.DailyTaskEligibilityTest
- emu.grasscutter.game.dailytask.DailyTaskRewardRecoveryTest
- emu.grasscutter.game.dailytask.NaturalMondstadtCommissionTest
- emu.grasscutter.game.dungeons.DomainClaimPaymentPreflightTest
- emu.grasscutter.game.dungeons.DomainClaimPaymentSnapshotTest
- emu.grasscutter.game.dungeons.DomainClaimRunIdentityTest
- emu.grasscutter.game.dungeons.DomainDropSafetyTest
- emu.grasscutter.game.entity.gadget.GadgetChestBossClaimTest
- emu.grasscutter.game.entity.gadget.GatherInteractHelperTest
- emu.grasscutter.game.entity.gadget.chest.WorldChestAutoCollectTest
- emu.grasscutter.game.gacha.GachaRotationTest
- emu.grasscutter.game.guild.NaturalGuildLedgerTest
- emu.grasscutter.game.inventory.InventoryRewardAdmissionTest
- emu.grasscutter.game.managers.blossom.BlossomGraphTest
- emu.grasscutter.game.player.ExpGainDisplayTest
- emu.grasscutter.game.player.OfflineWelkinGateTest
- emu.grasscutter.game.player.OfflineWelkinTest
- emu.grasscutter.game.player.PersistentBenefitsTest
- emu.grasscutter.game.player.PlayerProgressManagerOpenStateTest
- emu.grasscutter.game.player.PlayerProgressManagerTransPointStateTest
- emu.grasscutter.game.player.WorldLevelAscensionTest
- emu.grasscutter.game.reward.RewardClaimFlowTest
- emu.grasscutter.server.packet.recv.AvatarExpeditionStartTest
- emu.grasscutter.server.packet.recv.PlayerLevelRewardClaimTest
- emu.grasscutter.server.packet.recv.PlayerLevelRewardClaimV73Test

### Raw test counts

`union-default.log`

```text
Test run finished after 3178 ms
[        35 tests found           ]
[         0 tests skipped         ]
[        35 tests started         ]
[        35 tests successful      ]
[         0 tests failed          ]
```

`union-welkin-optin.log`

```text
Test run finished after 2053 ms
[         1 tests found           ]
[         0 tests skipped         ]
[         1 tests started         ]
[         1 tests successful      ]
[         0 tests failed          ]
```

`union-full.log`

```text
Test run finished after 5555 ms
[       236 tests found           ]
[         0 tests skipped         ]
[       236 tests started         ]
[       220 tests successful      ]
[        16 tests failed          ]
```

`legacy-rank-baseline.log`

```text
Test run finished after 2115 ms
[        16 tests found           ]
[         0 tests skipped         ]
[        16 tests started         ]
[         0 tests successful      ]
[        16 tests failed          ]
```

`union-v73.log`

```text
Test run finished after 3862 ms
[       220 tests found           ]
[         0 tests skipped         ]
[       220 tests started         ]
[       220 tests successful      ]
[         0 tests failed          ]
```
