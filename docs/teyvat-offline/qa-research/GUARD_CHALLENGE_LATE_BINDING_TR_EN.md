# Guard challenge late entity binding — TR / EN

## TR

**Durum:** gerçek Java EntityGadget.damage→callback→GuardTrigger→WorldChallenge mekanizması doğrulandı; gerçek istemci, kurulu sahne Lua verileri ve oyuncu save'i bekliyor. Kullanıcı bilgisayarı/internet kredisi, Colab, oyun dosyası indirme ve canlı kurulum yok. Bu, Inazuma balonunun gerçek kök nedeni olarak sunulmuyor.

Kaynak: `KillAndGuardChallengeFactoryHandler` örneği challenge 188, group 234101003, guard config 3030; upstream DungeonAndChallengeLifecycleTest aynı grup/ID'leri kullanıyor. Yeni fixture aynı mekanizma ve kimlikler ile tamamen sentetik gadget/HP/sahne verisi kullanır. Gerçek authored scriptte late spawn olduğuna dair veri yok, bu nedenle sonuç sunucu lifecycle kapsamındadır.

`GuardTrigger.onBegin` korunan gadget'ı bir defa arar. Başlangıçta henüz spawn olmamışsa `WorldChallenge.getGuardEntityHpPercent` 100 döndürür; sonraki gerçek damage eventi doğru gadget'a gelse bile binding kurulmaz. Sonuç: HP gerçekte azalır veya sıfırlanır, HUD %100 kalır ve challenge fail tetiklenmez.

Aday: sadece korunan gadget henüz bağlanmadıysa gerçek hasar callback'i, challenge sahnesinin canlı entity registry'sinde tam aynı nesne ve tam authored group/config için **tek** eşleşme ise bağlanır. Mevcut bağlı nesne başka entity'yle değiştirilmez. Yanlış group/config, stale/unregistered nesne ve duplicate belirsizliği yok sayılır. Canlı normal guard davranışı aynı; ilk hasar ölümcülse de fail. Pozitif challenge başarısı/quest completion, model HP, spawn veya Lua mekanikleri değiştirilmedi; late binding sadece gerçek hasar callback'inde.

| JUnit | Önce | Sonra |
|---|---:|---:|
| Yeni 6 gerçek hasar ve kontrol | 3/6 | 6/6 |
| Aynı 555 eski +6 | 558/561 | 561/561 |

Gerçek EntityGadget.damage 1000→500 HP, baseline null guard ve HUD [100]; aday [100,50,0], 1 gerçek DungeonChallengeFinishNotify ve failure. İlk late hit lethal, duplicate→unique, yanlış group/config, stale unregistered ve normal guard kontrolleri uygulandı. Scene TestWorld.TestScene fiziksel kill işlemini sayan fixture, gerçek WorldChallenge.finish/fail ve native ChallengeDataNotify decode kullanıldı. Sadece stale unregistered negative kontrol doğrudan callback ile sentetik. Scripted scene/client, true load order, Mongo ve kullanıcı save'i test edilmedi. Tam aday 5.329 saniye, 561 started/success, 0 skip/abort/fail.

## EN

**Status:** actual Java damage lifecycle differential, not installed authored script or real client acceptance. No user PC, Internet quota, game downloads, Colab, account or deployment.

The source factory documents challenge 188 / group 234101003 / guard config 3030, also exercised by the previous upstream lifecycle test. Synthetic metadata replicates this mechanism without asserting that an installed mission spawns its guard late. If the protected gadget is absent during onBegin, the old trigger never binds it, so even actual damage leaves the HUD at 100 and the challenge cannot fail on its death.

The narrow candidate binds only an unbound guard from a real registered entity damage callback, with exact scene identity, group/config and a unique current entity match. It never replaces an already bound entity, never chooses from duplicate late-spawn candidates, and does not change quest completion, successful challenge settlement, scripts or spawning. Focused actual Java tests 3/6→6/6; identical 555 existing plus six new 558/561→561/561, 5.329s. Tests include real damage, native HP HUD updates, failure packet, wrong group/config, duplicate resolution, synthetic stale callback and previous normal guard behavior. Actual player/DB/client acceptance remains pending.

## Exact evidence

Clean base `8c1c5714a8dfaffd9b14928fc7d207dd891dd0f7`; GuardTrigger source blob `c6b1e025b49a7dde95d5a3a8220ec944bbecf922` identical pristine `277606a80aa9816413410ce2c2fc96864e98065c`. Production `1386b102338ef727b225e0226e9c5a6587f15d1c`, test `96b9bb298280d0b2b9ae25640b07ee44b37d0b9e`, exact source/test readback. 
- Source SHA256 `b1fffe8ef3749c54c15c4877c094a076fa6da467505e46f78abc13e6dd22d61c`.
- Test SHA256 `bbdc97f6e02e18a103e1d1df3f17aa9adcbac25d7a9d68740684f5526a2d6313`.
- Compiled class SHA256 `26f76accb25f4f09fed7a99ad79509a3131cd7686df445fadf97eca4e6b289b3`.
Compile with Java21 exact candidate5 overlay and pinned official JAR SHA256 `63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5`. JUnit selector `emu.grasscutter.game.dungeons.GuardChallengeLateBindingTest` and existing 555 prior selectors; candidate class directory precedes overlay. Same existing repository DungeonDrop.json test-default fixture, no game resource download.
