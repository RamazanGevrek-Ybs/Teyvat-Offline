# Simple quest trial-avatar pre-login admission — TR / EN

## TR

**Durum:** gerçek Java quest trial grant/remove, TeamManager ve login flag/flush mekanizması doğrulandı. Gerçek oyuncu relog, authored Avatar/TrialAvatar equipment verisi ve istemci kabulü bekliyor. Kullanıcı bilgisayarı/yerel internet, Colab, oyun dosyası indirme, canlı account veya deployment yok. Önceki Story Walk'taki “Unable to add trial avatar to team” gözleminin gerçek istemcideki nedeni olduğu iddia edilmiyor.

Kaynak kanıtı: repository `restored_execs_6_5.json` subId 1203003 için `QUEST_EXEC_GRANT_TRIAL_AVATAR ["37","0"]`, 1203005 için `QUEST_EXEC_REMOVE_TRIAL_AVATAR ["37","0"]`. Test bunları gerçek JSON'dan okur; takım, parent ve avatar data synthetic fixture, gerçek trial37'nin hangi avatar/equipment olduğu ileri sürülmez.

Kök neden: simple ExecGrantTrialAvatar, TeamManager.addTrialAvatars ile roster setup yapar; addTrialAvatar hasSentLoginPackets=false ise false döndürür ve mevcut handler exception ile başarısız olur. Yani login öncesi eski normal takım değişebilir ama trial verilmez. Lock/mirror variant mevcut ayrı deferred mekanizmaya zaten sahip.

Aday: valid düşük kapsamlı simple grant, login öncesi **transient** parent object identity ve trial ID ile deduplicated kuyruğa alınır, roster/lock/packet değişmez. Mevcut Player login flag'i true olduktan sonra kullandığı flush fonksiyonu önce eski lock flush'ını olduğu gibi yürütür, ardından güncel aynı parent ve active state doğrulanmış simple grant'ları normal canlı add path'iyle uygular. Parent bitmiş/silinmiş/değişmişse, açık authored remove veya parent cleanup geldiyse grant uygulanmaz. Ayrı lock aktifse nominal trial zaten mevcut ise tekrar eklenmez; başka trial simple grant uygulanmaz (ambiguous lock/mirror semantiği çözülmedi). Login sonrası direct grant eski normal yol. Bu bir kalıcı pending queue, missed historical grant recovery veya geniş trial roster ownership çözümü değildir.

| JUnit | Önce | Sonra |
|---|---:|---:|
| 5 eski takım kontrolü +7 yeni | 6/12 | 12/12 |
| QA4 eski 910 + bu 12 | 916/922 | 922/922 |

Yeni testler: gerçek restore action, prelogin dedup ve roster mutasyonsuz bekleme, post-login normal trial (lock yok), erken scene entity yok, exact remove, cleanup/inactive parent, replacement parent, metadata yok, mevcut lock authoritative, canlı grant. Eski beş takım/level-tag testi aynen tutuldu ve standalone kaynak fixture annotation eklendi (ilk deneme fixture-init nedeniyle iki tarafta da başarısız; fixture düzeltilip tam eşlenmiş test tekrarı yapıldı). Synthetic trial/owned avatar ekipman verisi eksik olduğundan önceki fixture gibi bazı SceneTeamUpdate avatar weapon uyarıları vardır; test gerçek roster/admission/lifecycle içindir, equipment ve native gameplay kanıtı değildir. Tam aday 8.203s, 922 started/success, 0 skip/abort/fail.

## EN

**Status:** actual Java grant/remove/team lifecycle with genuine login-flag transition, not native client, installed avatar data or real save re-entry. Cloud-only and no deployment.

The restored source has exact grant and removal rows for trial 37 (1203003 and 1203005). The tests read them directly, but avatar/depot/equipment and parent identity are synthetic fixtures. The simple pre-login grant used to call roster setup before addTrialAvatar rejected the absent login packets. The candidate defers valid nonlocking grants without mutations, records current parent object plus trial ID in a transient deduplicated map, and applies the normal grant after login via the existing flush call. Existing lock processing remains first and unchanged. Explicit removal, parent cleanup, inactive or replacement parent prevents pending grant; an existing lock remains authoritative, with no competing simple grant or duplicate trial. Ambiguous mixed lock/simple semantics, equipment, persistent historical recovery and actual navigation are expressly unverified.

Focused class 6/12→12/12, matched QA4 previous 910 plus all twelve 916/922→922/922 in 8.203s. Full prior five team controls retained. No forced quest completion.

## Evidence

Base `d68cb50bfd9defda19744c8c572148197b867673` combined QA4; TeamManager exact current source blob `df16bebffaeddba4594457c3e8a4015673287ce4` (not pristine; preserves existing branch respawn changes). Official upstream JAR SHA256 `63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5`.

- TeamManager commit `52252b6b71ee7f6dbcce1e5a9f87de40c8cb5747`, SHA256 `d6371705704b1dba998c1c2b22068058aa71582755b8430a3057db90f2967a21`.
- Grant commit `c1e5b9d37c949c40e36993d9bfa15b97c6e31b2d`, SHA256 `59bc8f9566fb8f87fcf59048dd8104c2487ca087889ab506a5105c37acc8aa3d`.
- Remove commit `2b6301fb3786fa83d8dfbd682974d617446923ad`, SHA256 `ce0a34a8abb1ddbc4c168636e01031f96df666a5ba4f6b7af4f27c4e51626e6e`.
- Test commit `496bd5a1030c9fcb3732bd64a779b3c4c771e567`, SHA256 `5eb5946fe78a8aedb32cf341622a0d668b9d0a3ba54fefb53f0e4cb3c160ebc3`.
- Compiled SHA256 TeamManager `965a622f0d459f160209c841611490d4bf12bde0b66525761518639c05b1c1e5`, pending grant `7997e88bd69fc614e162e970be1114582fbff2baf349093d2bca130d2f3dd107`, existing lock `e5fba9a23c2df8079cf8062b771ef2af7617e6cdf920d0978c13a7d2ba423e01`, Grant `b4d5ef37cb77bd9fe44c3253a1e36be0d834989df0a82e50a72a37b650969f2e`, Remove `77560dedd30bafa98adc2d527d6e28a1d90bdd4611ce69e417140f889842fdb6`.

All four source/test readback byte-exact. Compile Java21 pinned Lombok and exact QA4 overlay; test selector `emu.grasscutter.game.quest.QuestTeamAndLevelTagTest` appended to prior QA4 class/method selectors, candidate classes preceding overlay. Existing repository-default DungeonDrop.json and ServerResourceFixture only; no game resources.
