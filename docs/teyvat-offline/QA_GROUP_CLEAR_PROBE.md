# Group-clear server fixture probe / Grup temizleme sunucu fixture ölçümü

**Branch:** experiment/qa-group-clear-probe-20261229 · **Base:** 7e7c2f4e77f041f3d554a6ede55d79d0f0b01488 · Test-only focused candidate, no production changes or user-save access.

## Türkçe

### Kaynak kanıtı

Koordinatörün ayrı gerçek discovery baseline koşusu 5967 tamamlanmış step ve şu dört force-finish'i bildirdi: sub 37303/group 133001305; 38002/133003151; 39703/133002233; 38802/133004015. Hepsi CLEAR_GROUP_MONSTER. Yerel izinli kaynak incelemesine göre dört group scene 3'te bulunuyor; iki basit, iki suite/wave zinciri. Bu araştırmada bu kaynak dosyaları indirilmedi/okunmadı ve hiçbirinin gerçek oyunda bozuk olduğu gösterilmedi.

- [ContentClearGroupMonster](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/main/java/emu/grasscutter/game/quest/content/ContentClearGroupMonster.java) exact group event param'ını kontrol edip script-manager clear predicate'e bakar. Yalnız belirli başka quest ID'leri için activeSuite>=2 özel şartı vardır; bu dört hedefe kopyalanmayacak.
- [SceneScriptManager.java L1862–1875](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/main/java/emu/grasscutter/scripts/SceneScriptManager.java#L1862-L1875): group instance/Lua yoksa false; loaded group authored monster listesi boşsa veya her authored config'in yaşayan eşleşmesi yoksa true. Boş/default veya henüz spawn olmamış loaded group da raw true dönebilir. Bu yüzden matching event + true predicate tek başına gerçek bir öldürme kanıtı değildir. `Scene.getEntityByConfigId` ilk eşleşmeyi alır, duplicate entity'ler olursa false-clear riski incelenebilir fakat bu dört vakada duplicate veya başka bir canlı hata kanıtı yok.
- [Scene.killEntity L787–835](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/main/java/emu/grasscutter/game/world/Scene.java#L787-L835) drop ve entity removal sonra target.onDeath çalıştırır. [EntityMonster.onDeath L419–483](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/main/java/emu/grasscutter/game/entity/EntityMonster.java#L419-L483) init uygun ise Lua death event future'ını bekler; sonrasında matching group ile gerçek quest event kuyruğu oluşur. [QuestManager.flushPendingEvents L937–957](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/main/java/emu/grasscutter/game/quest/QuestManager.java#L937-L957) explicit barrier sağlar; bütün gecikmeli Lua timer'larının settle olduğunu tek başına garanti etmez.
- Story Walk doğrudan finish koşulu event'ini enjekte eder. TestWorld transfer success taklidi ve default action path gerçek düşman spawn/ölüm oluşturmaz. Bu dört `forced` sonucu önce test-fixture kapsam eksiği olarak ayrılmalı. Production clear predicate değişikliği ancak gerçek yanlış-clear veya yanlış-block kanıtıyla ayrı branch'te ele alınmalı.

### Spawn ön koşulları ve teşhis

1. Scene identity ve owner'ın gerçek fixture scene üyeliği. Script init asenkron: [SceneScriptManager.init/whenInitialized](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/main/java/emu/grasscutter/scripts/SceneScriptManager.java#L783-L831). `isInitAttempted=false` ise bekleyen initialization, true/false ise yok/başarısız. Timed callback/barrier, no guessed sleep-only PASS.
2. Authored group scene block metadata içinde bulunabilir olmalı; [getGroupById L683–704](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/main/java/emu/grasscutter/scripts/SceneScriptManager.java#L683-L704) gerektiğinde block load, Scene.onLoadGroup/onRegisterGroups **yapar**. Salt read-only gözlemde bunu çağırma; [getGroupInstanceById L742–744](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/main/java/emu/grasscutter/scripts/SceneScriptManager.java#L742-L744) mevcut map'i okur. Normal yükleme için gerçek fixture pozisyon/entry/scene tick veya source'da bulunan **mevcut** quest-owned suite action kullanılmalı. `Scene.loadGroupForQuest` ([L1797–1813](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/main/java/emu/grasscutter/game/world/Scene.java#L1797-L1813)) script init, group, instance ve authored suite ister.
3. [ExecRefreshGroupSuite](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/main/java/emu/grasscutter/game/quest/exec/ExecRefreshGroupSuite.java) actual group/suite çiftleri parse eder; yalnız yetkili quest metadata'dan alınan değerlerle test setup oluşturulmalı. [refreshGroup L353–430](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/main/java/emu/grasscutter/scripts/SceneScriptManager.java#L353-L430) active/target suite, ban_refresh, previous removal, new suite, variables ve triggers içerir. Başlangıçta boş suite varsa otomatik final sayma veya suite numarası tahmin etme.
4. [getMonstersInGroupSuite L996–1021](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/main/java/emu/grasscutter/scripts/SceneScriptManager.java#L996-L1021) existing entity, ban_refresh/dead cache, quest-area monster filter ve createMonster data koşulları var. [addExtraGroupSuite L1033–1057](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/main/java/emu/grasscutter/scripts/SceneScriptManager.java#L1033-L1057) extra suite trigger spawn'ına farklı filtre uygular. Her witness öncesi active suite authored config listesi, gerçek EntityMonster map, dead set, raw predicate; wave after Lua trigger'ın yeni monsters/suite'i ayrıca izlenmeli. Authored config listesi entity spawn kanıtı değildir.

### Yeni test probe

`GroupClearServerFixtureProbe.observe(scene, groupId)` **salt read-only**, group load/refresh yok. Snapshot scene/group IDs, init, loaded group instance, metadata, active suite, authored IDs, gerçek living/dead EntityMonster ID->config map, recorded dead config IDs ve raw server predicate. `classifyBefore` ayrı blocker döndürür: init pending/missing, group unloaded, metadata/suite missing, empty/unspawned, unauthored living config, predicate unknown veya living-but-clear contradiction. Ready sadece test fixture hazırlığı, oyun PASS değil.

`killOneInIsolatedFixture(scene, fixture, quest, groupId, entityId, terminalWaveOracle)`: açık `GRASSCUTTER_GROUP_DEATH_PROBE=1`, socket-free tek Player/host, exact Scene class (TestWorld.TestScene kill override reddedilir), aynı scene/quest owner, tek matching CLEAR_GROUP_MONSTER condition, quest UNFINISHED, actual living target required. Bu yalnız ayrı disposable server fixture'ında çalıştırılır. Gerçek `scene.killEntity(target,0)` kullanır, action event/quest state/HP veya group vars enjekte etmez; QuestManager barrier'ını bekler. Ray-collision/normal savaş değil **server death fixture**. `terminalWaveOracle` bağımsız authorized script/quest wave condition evidence'dan gelmeli; boş entity listesi değildir. Unknown oracle `()->false` ile block. Yeni scene snapshot değişirse terminal PASS korunmaz. Partial remain + quest finished = fail premature; terminal proven + predicate true + active→finished ve öldürülen actual entity yok/dead = PASS_SERVER_DEATH_TRANSITION. Scene unload/ambiguous terminal = BLOCKED. Her callback koşusu aynı disposable fixture thread ve no concurrent refresh koşulunda; gerçek UI/persistence veya combat skill ispatı değil.

**Önerilen real fixture** (koordinatörün authorized local engine setup'ında, bu branch otomatik çağırmaz):
```java
var snapshot = GroupClearServerFixtureProbe.observe(scene, targetGroup);
var state = GroupClearProbePolicy.classifyBefore(snapshot);
// Only in disposable test process: start normal quest event/entry, establish actual spawned group.
var id = snapshot.livingMonsterEntities().keySet().iterator().next();
var transition = GroupClearServerFixtureProbe.killOneInIsolatedFixture(
    scene, fixture, activeQuest, targetGroup, id,
    () -> /* independently observed terminal-wave condition from licensed local metadata */ false);
```
Do not select an entity until readiness confirmed. Replace false oracle ONLY with separately observed terminal wave evidence (e.g. authored terminal script condition and no scheduled next wave). Control cases: wrong group/ID must be rejected **before** kill; unloaded/empty raw true must be BLOCKED; partial wave remains live and objective active; actual last death may pass only if independent terminal and actual quest transition. No bypass/forced quest completion.

### Kanıt / Test

Cloud Java 21.0.13.1 compiler module ile **28/28** synthetic evidence-policy assertion çalıştırıldı (wrong group, empty/unloaded, partial wave, terminal wave and positive/negative control). Bunlar engine/scene gameplay tests değil. Beş Java source parse-only ve static boundary-order kontrolü geçti; full dependency/type compilation absent, legitimate local scene fixture/JUnit execution not done. `ClearGroupMonsterEventBoundaryTest` gerçek pinned content guard üzerinden sentetik ID mismatch/match JUnit test source; henüz çalıştırılmadı. Actual probe requires local pinned dependencies and authorized scene resources; no resource or client download. Raw logs under `qa-group-clear-evidence/`.

```sh
mkdir -p build/group-probe
javac -d build/group-probe src/test/java/emu/grasscutter/game/quest/{GroupClearProbePolicy,GroupClearProbePolicyChecks}.java
java -cp build/group-probe emu.grasscutter.game.quest.GroupClearProbePolicyChecks
# Full pinned dependencies only:
./gradlew test -PskipHandbook=1 --tests '*GroupClearProbePolicyTest' --tests '*ClearGroupMonsterEventBoundaryTest'
```
Adapter is a reusable test-only API, no automatic resource load or test DB creation. Use only authorized disposable test fixture; copy no player save. Current four cases remain UNVERIFIED_LIVE until separate engine fixture passes and ultimately real client acceptance.

## English

The four forced clear-group IDs in the real discovery run indicate missing **test coverage**, not proven gameplay bugs. Source confirms clear content checks matching group id and current group's authored monsters against living scene map; raw true on an empty loaded group is not observed combat or death evidence. Scene.killEntity removes the real entity then calls EntityMonster.onDeath, which runs Lua death callbacks and enqueues the actual quest event. The existing Story Walk directly injects finish-condition events, with fake transfers; it doesn't guarantee actual group loaded/spawned.

The explicit spawn prerequisites above trace script initialization, block/instance and quest-owned suite loading, active suite and ban_refresh/dead/filter conditions, scripted extra waves and actual scene entities. Use only authorized authored metadata and existing normal quest/entry behavior, never guessed suite or event values.

New reusable probe reads real scene/group/monster snapshots without forcing a load, validates exact socket-free single-player isolated test fixture, and optionally calls the actual Scene.killEntity death path for one selected living authored entity. It rejects wrong group, absent or unloaded groups, no spawned monster, unknown wave, or fake test kill override. It requires actual event barrier plus an independently confirmed terminal wave and actual quest transition to classify PASS_SERVER_DEATH_TRANSITION; partial wave remains a partial result. This is server-only fixture death, not proof of GUI combat or story completeness. No forced finish, no direct quest event, no injected state, no production modification.

28/28 synthetic policy assertions ran on cloud OpenJDK 21, five files parsed. Actual source handler JUnit and full adapter type compile/run are pending in pinned dependency environment. No user PC/save/client or game data touched in this task. Controls and exact invocation above.
