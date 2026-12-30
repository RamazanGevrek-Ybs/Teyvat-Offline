# Cold monster refresh: wait for scene initialization — TR / EN

## TR

**Durum:** gerçek Java ExecRefreshGroupMonster, scene scheduler ve mevcut refreshGroupMonster dispatch yolu eşlenmiş olarak doğrulandı. Gerçek istemci, kurulu sahne Lua, combat/spawn ve save kabulü bekliyor. Bu yeni çalışmada kullanıcı cihazı, oyun kaynağı, internet kotası, Colab, ücretli servis veya deployment yok.

Tarihsel kaynak kanıtı: önceki gerçek yerel QA'da 38801 finishExec REFRESH_GROUP_MONSTER, scene3/group133004015, ardından 38802 gerçek üç ölümle tamamlanabilmişti (önceki dar cold-load düzeltmesi 9d73fd3, rapor 70dfa9c). Bu yeni fixture yalnız aynı teknik group kimliğini kullanıyor; eski oyun verisini tekrar okumuyor, gerçek üç düşmanı simüle etmiyor. Parent/child state tamamen test fixture, gerçek quest completion veya native replay değildir.

QA5 mevcut `ExecRefreshGroupMonster` cold authored group'u yükleyebiliyor, fakat scene scripts henüz init değilse hiçbir iş yapılmadan false döndürüyor. QuestSystem bu one-shot eylemi yeniden sıraya almıyor. Burada ayrım: scene metadata henüz hazır değil ve sonradan hazır olabilir; gerçekten bilinmeyen grup ise yine reddedilir.

Aday sadece ExecRefreshGroupMonster: scripts hazır ise mevcut loader/refresh yolunu koru. Hazır değilse ve güncel world/scene registry, gerçek parent identity ve quest state mevcutsa readiness callback kabul et. Readiness true olsa bile loader thread üzerinde mutation yok; aynı scene scheduler üzerinde bir tick, sonra aynı scene/world/parent/quest state ve scripts canlı/ready doğrula. Sonrasında eski loader→instance→refresh. Değişmiş parent, rollback state, ayrılmış scene, değişmiş world, destroyed scene veya init false ise işlem yok. Başarılı deferred dönüş sadece kabul edilmiş bekleme; gerçek refresh tamamlandı iddiası değil. Eşit state'e dönen karmaşık rollback generation, süreçler arası recovery ve native client test edilmedi; boss caller/SceneScriptManager değişmedi.

| JUnit | Önce | Sonra |
|---|---:|---:|
| 7 eski cold +7 yeni readiness | 9/14 | 14/14 |
| QA5 fidelity önceki 948 +7 | 950/955 | 955/955 |

Gerçek Java ExecRefreshGroupMonster, gerçek ServerTaskScheduler ve gerçek SceneScriptManager.refreshGroupMonster yürütülüyor; init ve group metadata loader kontrollü synthetic test double, monster haritası bilinçli olarak boş. Hiçbir sahte düşman/quest event/combat completion yok. Ready grup anında eski yol; cold grup initialization'dan önce lookup yok, callback'te mutation yok, scheduler'da tam bir lookup→refresh→empty-add. Negatif lifecycle kontrolleri geçer. Tam aday 10.035s, 955 started/success, 0 skip/abort/fail. İlk broad çalıştırmada QA5'in yeni testclasses dizini eksik olduğundan discovery başarısız ve 0 test başladı; tam classpath eklenip aynı selector seti ile iki taraf yeniden çalıştırıldı, test çıkarılmadı.

## EN

**Status:** actual Java deferred action/scheduler/refresh dispatch, not native client or combat acceptance. No user PC, game assets/downloads, Colab, real account or deployment.

Earlier authorized actual local QA established the 38801 finish action for group 133004015 and the subsequent 38802 clear (historical fixes 9d73fd3 and 70dfa9c). That prior evidence identifies the target only; the new fixture is deliberately resource-free, with an empty monster map and synthetic parent/child state. No combat, quest completion or native re-entry claim.

The existing cold-group correction can resolve a group after initialization, but returns false when the target scene's scripts have not yet initialized. The candidate defers only an owned current scene and parent with a valid quest state, waits for real scheduler execution after readiness and rechecks world, scene, parent identity, state and live scripts before invoking the unchanged loader/refresh path. Unknown group or stale lifecycle receives no refresh. Existing boss callers and warm/cold-ready behavior are preserved. No across-restart recovery or same-state-after-rewind generation guarantee is asserted.

Focused 9/14→14/14 (all seven earlier tests retained); matched QA5's 948 previous +7 new 950/955→955/955, 10.035 seconds, zero skip/abort/fail. The actual server handler and scheduler are exercised with synthetic metadata, not a game client.

## Reproduction / exact hashes

Base `ba364128bdb65678dd460a1c1612396f025ebb51` QA5 fidelity overlay SHA256 `49d9e00a2ef275c7953f985eec21548c374281a2f317692aac4c5b8641d28753`. Existing source blob `f72e0b3e28e21874e328a5ded73899e1ab1bbf91` verified exact, not pristine (retains existing cold-load fix).

- Production commit `0436e1907c573026a9613cd57ac275775ee54acf`, source SHA256 `639c41696feb98e2ce4242080000ca650a5f520b84e5167443d9234635357dc3`.
- Test commit `8423109fa7f74e0ffabf274dc6b9907f0268e41e`, source SHA256 `81b5c79115d702058bd5fcda461546ce6065c56c6954cc0e2cbebb239d11e092`.
- Compiled class SHA256 `2d54831c4f93369fe3263dfb724fdc60069997126e55cba0a12db1d4eb48ed4a`. Source/test exact readback.
- Compile Java21 from original source package hierarchy against exact QA5 overlay + official JAR SHA256 `63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5`; use QA5 own testclasses **plus** its stored prior fixture classpath. Add selector `emu.grasscutter.game.quest.exec.ColdMonsterInitDeferTest` to existing 948 class/method selectors; candidate class directory before overlay. Existing server-default DungeonDrop.json fixture and same config, no game resource download.
