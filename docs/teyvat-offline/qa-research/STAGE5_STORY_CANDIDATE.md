# Stage5 combined story candidate / Birleşik hikâye adayı
29 Dec 2026 16:39 TRT. Base playtest fixes 7e7c2f4 (includes prior actual manual drown/fall). Main branch unchanged; this is a separate candidate, **not deployed**. Source conflict scan: all six production paths had same pre-change blobs on playtest base and Stage4 (new weather helper absent both). Test paths same base or absent. Copied exact six already verified candidate source files from cold-group, retry-suite and weather branches; plus 21 test-only strict, snapshot, weather, group and four focused fixtures. 27/27 GitHub blob/content readback exact at 7bef913. No invalid-suite guard integrated yet (source-only proposal; separate actual JUnit pending).

| Production path | verified source ref | blob SHA |
|---|---|---|
| src/main/java/emu/grasscutter/game/quest/exec/ExecRefreshGroupMonster.java | 3ec57c0 | f72e0b3e28e21874e328a5ded73899e1ab1bbf91 |
| src/main/java/emu/grasscutter/game/quest/exec/ExecRefreshGroupSuite.java | ae9b663 | 09d5e63ff814a9178606cc3ad1a12a58ab522fae |
| src/main/java/emu/grasscutter/scripts/SceneScriptManager.java | ae9b663 | 3c42713709dd8c371143cc2adb4f76d1767f35b8 |
| src/main/java/emu/grasscutter/game/quest/QuestWeatherAreaSupport.java | 6f3092b | 6c229799cc2f59d60a17e94392ebd44253aec97f |
| src/main/java/emu/grasscutter/game/quest/QuestWeatherRestore.java | 6f3092b | 57b28054fb4c6b6d609a3cbd725d0e710d940a07 |
| src/main/java/emu/grasscutter/game/quest/exec/ExecSetWeatherGadget.java | 6f3092b | 091a4267d8f284e0ab994fab74ad9ddab74a39b9 |

## Actual application build
Authorized local separate candidate; all 27 source Git blob hashes matched. Six production sources compiled together against actual Stage4 fat JAR and playtest overlay. As in retry candidate, compile-only SceneScriptManager copy maps four existing Lombok val declarations to Java final var, no source logic change. 32 test Java sources compiled (21 integrated + 11 unchanged regression classes). JUnit **76/76 passed, 0 failed, 0 skipped** (1,114ms). Selected weather, notification, group clearing, group restore/suite persistence, script init/lifecycle/flow, strict fixture policy and snapshot tests. Full Gradle suite not repeated; on-device real client not tested. Optional four real resource fixture tests run separately (currently queued sequentially), not counted here. 
- JDK jar CLI absent; Python standard ZIP pack of exactly seven compiled .class entries, each read back byte equal, zip integrity good. Local artifact stage5-story-overlay.jar, 40,422 bytes, SHA256 `2938e03825c882fdb700a6e45f704e2f56964a893d5b6c25eb5e545068b4ac4d`. Candidate classpath before existing playtest overlay and Stage4 base; not installed or uploaded binaries.
- Desktop free disk ~89GiB and RAM available 4.2GiB before sequential fixtures, Tctl52.6°C. User authorized project machine; no other account/PC files or network download. Only separate synthetic DB per real fixture, single heavy JVM, thermal start guard 85C, 3min fixture timeout.

## Test provenance
- `src/test/java/emu/grasscutter/game/quest/GroupClearProbePolicy.java` c25202e / `39367f9b6df426a4e6868890988993e7892c344b`
- `src/test/java/emu/grasscutter/game/quest/GroupClearServerFixtureProbe.java` c25202e / `bab8d05155b6eece1860cd3bf4dc731d549cb1af`
- `src/test/java/emu/grasscutter/game/quest/GroupClearProbePolicyChecks.java` c25202e / `40143597d6be8ceb55b5b47cc8c2c3349a1349f1`
- `src/test/java/emu/grasscutter/game/quest/GroupClearProbePolicyTest.java` c25202e / `81ea60a5d78db3f9f2bc218f39780a3c3a0ed299`
- `src/test/java/emu/grasscutter/game/quest/content/ClearGroupMonsterEventBoundaryTest.java` c25202e / `e5e5425b0eb820e2dfd581d2d318467ba16cc5ac`
- `src/test/java/emu/grasscutter/game/quest/MondstadtGroupClearRealFixtureTest.java` c25202e / `dd3f85e7875f5f4a40a3b0faeaca082aaa27de83`
- `src/test/java/emu/grasscutter/game/quest/MondstadtNotifyGroupRealFixtureTest.java` c25202e / `3597d83c8649f183372602af7e305a41fc00041f`
- `src/test/java/emu/grasscutter/game/quest/MondstadtMultiMonsterRealFixtureTest.java` 3ec57c0 / `e256eb8504ef7e413584a219070c51788ca71c15`
- `src/test/java/emu/grasscutter/game/quest/MondstadtSuiteRealFixtureTest.java` ae9b663 / `f37db1132623df4f967a206c799d901a92731c26`
- `src/test/java/emu/grasscutter/game/quest/QuestWeatherAreaOnlyTest.java` 6f3092b / `7f1b15e46edce3f0f2d40a1f602e2a7645cdbab3`
- `src/test/java/emu/grasscutter/game/quest/StoryWalkSnapshot.java` b953add / `fb5991cccfbdcdbecf4d71ecbfcbfe91e9643576`
- `src/test/java/emu/grasscutter/game/quest/StoryWalkSnapshotTest.java` b953add / `cb2aef717251c22a7f28abc5774c37cec1f7511b`
- `src/test/java/emu/grasscutter/game/quest/StoryWalkFromChapterTest.java` b953add / `651720c195933eb0b482062a0fe9c916a05c02ee`
- `src/test/java/emu/grasscutter/game/quest/StoryWalkTest.java` b953add / `5326b4c72bb282d3dc9469fb8585ba7e5b93e3c7`
- `src/test/java/emu/grasscutter/game/quest/StoryWalkStrictPolicy.java` b953add / `9ffa5f38721b5bbee9db3412832e7c53dcec351b`
- `src/test/java/emu/grasscutter/game/quest/StoryWalkStrictPolicyChecks.java` b953add / `b48fae9e01ffec37c3674d761ac99abe428d2f73`
- `src/test/java/emu/grasscutter/game/quest/StoryWalkStrictPolicyTest.java` b953add / `72849828108306d56140107e3f3fe1d2ba9fd326`
- `src/test/java/emu/grasscutter/game/quest/StoryWalkFixtureActions.java` b953add / `0272dfa23f35e04fbe78a23826641f64ee164854`
- `src/test/java/emu/grasscutter/game/quest/StoryWalkFixtureTrialGrantHook.java` b953add / `a5122b44d6f9e548d60cae95ec3ae09a60321482`
- `src/test/java/emu/grasscutter/game/quest/StoryWalkFixtureTrialGrantHookTest.java` b953add / `fb4f48ba2a47376cf303a40b618ec13ea395cad1`
- `src/test/java/emu/grasscutter/game/quest/StoryWalkSnapshotRealMongoTest.java` b953add / `308c3ad4ee031179c39ba17375d86ee601d03b8c`

**TR:** Üç doğrulanmış hikâye düzeltmesi (hava alanı, henüz yüklenmemiş savaş grubu, başarısız savaşın yeniden başlaması) önceki boğulma/Chronicle adayının üzerine ayrı aday dalda birleştirildi. 27 dosyanın birebir geri okuması ve 76 gerçek uygulama JUnit testi geçti. Yerel JAR sadece aday klasöründe, gerçek oyun kurulumuna dokunulmadı. Dört gerçek kaynaklı sunucu fixture'ı aynı birleşik adayla sırayla yeniden doğrulanıyor. Doğal hikâye yüzdesi veya gerçek istemci kabulü yok.

## Actual merged real-resource fixture acceptance / Birleşik gerçek kaynaklı fixture doğrulaması
16:40 TRT: four sequential independent physical test Mongo instances, exact merged 40,422B overlay before playtest overlay and base. 37303 1/1 (16,075ms), 38802 1/1 (14,110ms), 39703 1/1 (15,182ms), 38002 1/1 (16,601ms). All exit0; wrong target and partial/death controls unchanged, cold spawn/retry controls passed, actual scene gate also passed. **4/4** real server fixtures separately from 76/76 focused app tests. No natural client story progression proved. Temperature sampled after last JVM Tctl76.9°C, available RAM4.1GiB, all test Mongo processes stopped. This candidate is technically validated at this scope but not live deployed; 30602 strict login fixture remains a real client acceptance item. Next Liyue main-story forced target analysis and grouped proof, not full synthetic replay on every fix.
