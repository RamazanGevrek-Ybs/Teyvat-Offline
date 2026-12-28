# Stage 4: Story Walk environment and resource authorization audit (EN)

**Status: BLOCKED on real resource authorization/provenance; full Story Walk not executed.** Source/docs, public release metadata and publisher compatibility documentation reviewed on 28 December 2026. No client, game assets, resource pack, leaked script, key, private save, user computer, paid service or Colab was used. No heavy build was started for this audit. Unit/synthetic tests from earlier phases remain separate evidence.

## 1. Exact source and resource revision

| Item | Observed reference | What is established |
|---|---|---|
| Grasscutter upstream server | `v7.3.0-15`, `d39e7352260b8962eec408096401da895a0aa840` | Pinned source revision used for this audit. Applicable source licence in [LICENSE](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/LICENSE): GPLv3. |
| Resource repository metadata | Main ref `1e8446f7083940bdb4bc3eaf4ce08623e99c695b`, observed 2026-12-28 via [ref API](https://api.github.com/repos/propanisen/Grasscutter-Resource/git/ref/heads/main) | HEAD observation only, **not** proof that this was the pack used for an earlier upstream walk, or that it is authorized or compatible end to end. |
| Resource baseline claimed by publisher | 7.2 base + 7.3 Excel/quest/monster/character/weapon updates | No new scene scripts reported in that 7.3 update; new text maps only Chinese. |
| Earlier imported open-world groups | Upstream provenance note names revision `aab9c5df` (2026-12-13), 11,474 scene/Lua files across 6,934 groups, and additional group entries | Publisher states many groups lack logic/triggers; no claim these repair missing story scenes. This is metadata, not imported content. |
| Historical Story Walk | Upstream documentation, no immutable resource revision or database/build version recorded for the full reported run | Not reproducible bit-for-bit from the docs; cannot call today's observed resource HEAD the historical baseline. |

Resource README, MIT licence and provenance document were read at the observed exact resource SHA, with byte-equivalent documentation retrieved at main. The complete resource tree was **not** cloned or downloaded. For source-version facts see [resource README](https://github.com/propanisen/Grasscutter-Resource/blob/1e8446f7083940bdb4bc3eaf4ce08623e99c695b/README.md), [licence](https://github.com/propanisen/Grasscutter-Resource/blob/1e8446f7083940bdb4bc3eaf4ce08623e99c695b/LICENSE), and [import provenance note](https://github.com/propanisen/Grasscutter-Resource/blob/1e8446f7083940bdb4bc3eaf4ce08623e99c695b/docs/open-shen-scripts.md). These links identify documentation, not a recommendation to fetch data.

## 2. Rights and provenance gate

- Server repository README/licence explicitly identify GPLv3. The POM publishing block in [build.gradle](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/build.gradle) still lists Apache 2.0; that metadata discrepancy is not a new permission grant. Retain the upstream licence and attribution for code contributions.
- Resource repository claims MIT for its remaining materials and AGPLv3 for its imported scripts, while explicitly acknowledging that underlying game data belongs to the respective owners. The published 7.2 update manifest records some files as verbatim copies. A third-party software licence does **not** prove the uploader was authorized to license publisher-owned game data or non-public server scripts.
- [Official Genshin terms](https://genshin.hoyoverse.com/en/company/terms) describe game content, source and data as protected and impose restrictions on unauthorized copying/use. Owning a legitimate client is not itself evidence of a licence to extract or reuse non-public server content. Noncommercial / fan-project status alone does not establish a grant. This is an engineering authorization gate, not a legal determination.
- No evidence was found that the full mixed resource corpus has a publisher grant covering our use. No leaked or unverified files have been obtained, and no direct leaked-source link is included.
- **Decision:** no resource-pack download, no extraction from the client, no copying game strings/scenes/scripts/keys, no mirror. Require independently documented lawful provenance and permission for the actual candidate resource set. If there is no lawful complete compatible set, the integrated full Story Walk stays blocked indefinitely; continued source-only work with original synthetic fixtures is possible.

## 3. What the two tests actually require

Pinned source references:

- [StoryWalkTest.java](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/src/test/java/emu/grasscutter/game/quest/StoryWalkTest.java)
- [StoryWalkFromChapterTest.java](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/src/test/java/emu/grasscutter/game/quest/StoryWalkFromChapterTest.java)
- [StoryWalkSnapshot.java](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/src/test/java/emu/grasscutter/game/quest/StoryWalkSnapshot.java)
- [ServerResourceFixture.java](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/src/test/java/emu/grasscutter/ServerResourceFixture.java)
- [ResourceLoader.java](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/src/main/java/emu/grasscutter/data/ResourceLoader.java)

Both classes carry the JUnit `integration` tag and deliberately require their respective environment variable; running the ordinary source-only CI profile excluding integration cannot exercise them. Unlike a full real gameplay server, they create a test server/player and use a mocked/recorded world transfer and client notifications. They still call the actual database initializer, `ResourceLoader.loadAll()` and reward configuration loader. The fake player starts with UID 990000001. No game client is required for these integration tests; it is required for a separate real gameplay test.

The shared unit-test fixture creates *empty* `BinOutput` and `ExcelBinOutput` directories just to satisfy static startup checks. They are **not** a resource pack. Presence of directories alone is not proof that required data exists. Source loading expects, among others:

- `ExcelBinOutput/` with annotated game tables, including `QuestExcelConfigData.json`, `ChapterExcelConfigData.json`, `PersonalLineExcelConfigData.json` and `GivingExcelConfigData.json`; plus character/inventory/reward/world tables consumed by the real loaders.
- `BinOutput/Quest/` per-main-quest data, scene points, ability/character/talent and other configs used by initialization.
- `Scripts/`, `ScriptSceneData/`, `Server/` where compatible authorized content is available for actual scene-script, spawn and related runtime logic; `TextMap/` for display strings. Missing folders can be warnings, but this cannot prove usable/full coverage. The pinned server v7.3.0-13+ reads spawn/chest/drop data from the pack, so older incompatible folders are not sufficient.
- Normal tracked source-side data and restored/derived quest rule files are independent of a full real resource set. Do not fabricate empty or proxy data to claim a real story pass. Do not acquire or include any non-public keys/scripts.

`ResourceLoader` can log table/quest load errors without aborting every initialization path. Inspect actual loader errors and counts; a startup message or empty fixture is not acceptance evidence. There is no documented exhaustive file allowlist or complete official schema for all parts.

### JVM / Gradle / database

- JDK 21 (not merely JRE), Gradle wrapper 9.9.3, distribution SHA-256 `4f2135b741f272acc88c168a52202a0a63fceee0cd61ee753da79694cd2b1e4b` per [wrapper properties](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/gradle/wrapper/gradle-wrapper.properties). Gradle test heap max 4 GB; compile fork max 6 GB according to pinned build. Use cloud only with measured headroom; do not move this heavy build to the user's 8 GB machine.
- Pinned Gradle dependency Morphia 2.5.3; official Maven [core POM](https://repo.maven.apache.org/maven2/dev/morphia/morphia/morphia-core/2.5.3/morphia-core-2.5.3.pom) and [parent POM](https://repo.maven.apache.org/maven2/dev/morphia/morphia/morphia/2.5.3/morphia-2.5.3.pom) specify the MongoDB sync driver family 5.7.0. This is declared dependency metadata, not a resolved dependency-tree runtime measurement in this phase.
- [MongoDB official Java driver compatibility table](https://www.mongodb.com/docs/drivers/compatibility/?driver-language=java&java-driver-framework=java-sync) lists this driver family as compatible with Server 7.0 and 8.0 and Java 21. It does not certify Grasscutter gameplay or application schema.
- Upstream launcher's 8.0 target is the primary future local runtime. Prior cloud tests ([save-safety evidence](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/experiment/save-safety/docs/SAVE_SAFETY_EN.md)) actually verified isolated backup/restore with MongoDB **7.0.24**, Database Tools 100.12.2 and PyMongo 4.13.2; MongoDB **8.0.13** failed startup in that sandbox due to unavailable CPU sysfs metadata required by tcmalloc. This is a cloud limitation, **not** a finding that MongoDB 8 is incompatible with the app or Linux Mint.
- 7.0.24 is a reasonable, separately labelled disposable cloud Story Walk candidate if lawful resources become available. It has **not** yet been used for a real Story Walk in this experiment. Preserve exact result/environment differences, do not imply 8.0 validation, and never change or downgrade a live MongoDB. The prior backup tool requires the exact MongoDB build version from the manifest for its restore-test.

### Isolation matters even though tests have random database names

Both tests replace collection names in `databaseInfo.game/server` with a random `grasscutter_storywalk_<uuid>` but preserve the configured connection URI, initialize the DB and **drop that database in teardown**. They are not read-only. Always use a dedicated throwaway loopback MongoDB process and fresh directory/unused port, **never** an existing player database or the user's default service. Set both configured URIs to that specific endpoint before the test; verify the process/endpoint and that no other user databases exist. Use a disposable source checkout/config, not game/server installation paths. Do not rely on random naming as the isolation boundary.

For chapter/resume tests an additional namespace `grasscutter_storywalk_snapshot_<name>` persists on the same configured game URI. Save/copy explicitly drops the destination and rewrites it; the same snapshot name is destructive to the previous snapshot. Use fresh names (1–40 alphanumeric/underscore/hyphen) and preserve old attempts. The internal snapshot copies document data, not a verified complete production backup: it does not copy every collection's options/indexes as an exact dump/restore would. Save is performed before the final errors assertion; a saved snapshot alone is therefore not evidence that the test passed. Never use it for player production saves.

## 4. Commands for a future authorized cloud walk — not executed

All gates below must be satisfied first. Use a disposable checkout of an exact recorded code commit, fresh local MongoDB test instance and private config with both database URIs pointing to an explicitly chosen free loopback port. Configure `folderStructure.resources` to the audited lawful set; never point the test's working directory or output at an existing live save. Record resource version/provenance, file/hash manifest identity (privately without publishing assets), JDK/Gradle, resolved Mongo driver, MongoDB build/FCV, source commit, run timestamp. Verify enough free disk/RAM for Gradle/JVM and DB.

Preflight check whether the *already authorized* resource root actually contains required tables and directory families, not just empty fixture directories. Verify resource manifests and rights outside this command. Read only the specific authorized files needed; do not search the user's device or extract missing resources. Missing/unknown provenance, empty tables, mismatched revision or unsuitable DB endpoint => **stop full walk** and continue synthetic tests only.

Gradle wrapper distribution and dependencies must already be available and verified from authorized sources. Add `--offline` only when the required build cache is ready; the wrapper can fetch its distribution if missing, and Gradle's flag is not a network sandbox. Use limited workers, JDK 21 and a clean/fresh test checkout; check fresh XML/report timestamps so stale cache results cannot masquerade as the run. Do not pass `-PexcludeTags=integration` for these commands.

Baseline from prologue, upstream's documented entry point:

```sh
GRASSCUTTER_STORY_TEST=1 sh ./gradlew test -PskipHandbook=1 \
  --tests '*StoryWalkTest' --no-daemon --max-workers=2
```

Expected report: `build/story-walk.txt`. Preserve stdout/stderr and the JUnit XML locally; do not publish raw resources, private logs, snapshot DB or game data.

Separate journal run from prologue (fresh snapshot name only if desired):

```sh
GRASSCUTTER_STORY_FROM=prologue GRASSCUTTER_STORY_SAVE=stage4_prologue_a \
  sh ./gradlew test -PskipHandbook=1 --tests '*StoryWalkFromChapterTest' \
  --no-daemon --max-workers=2
```

Expected `build/story-walk-from.txt` and `build/story-walk-from.json`; preserve them privately before the next run because these names are overwritten. Only after the previous run and full report are verified, optionally resume to a **different** snapshot name:

```sh
GRASSCUTTER_STORY_FROM=snapshot:stage4_prologue_a GRASSCUTTER_STORY_SAVE=stage4_resume_b \
  sh ./gradlew test -PskipHandbook=1 --tests '*StoryWalkFromChapterTest' \
  --no-daemon --max-workers=2
```

A numeric `GRASSCUTTER_STORY_FROM=1001-1306,2031` is an upstream documented example of a **completed-chapter seed**, not a command to naturally play those chapters. It sets AR 40 and marks earlier main quests completed; missing items/unlocks can itself cause a stop. It is a diagnostic shortcut, **never** a natural progression baseline. Do not use it for the user's campaign.

## 5. Interpretation and tomorrow's decision

- Both tests iterate a maximum of 6,000 rounds. Fights/scene-dependent steps may be finished by the test's force pathway and recorded as skipped; item hand-ins/AR gains may be simulated. They cannot verify rendered cutscenes, NPC interactions as shown, combat, trial characters, scene scripts executing as in the client, or timing.
- `StoryWalkTest` final JUnit assertions are that collected action errors are empty and Prologue main quest finished. **Green JUnit is not a whole-story assertion.** `StoryWalkFromChapterTest` final assertion checks errors only. Its journal distinguishes `done`, `seeded`, `forced` and `unplayable` (also automatically skipped steps known to the server). Even `done` means server-side simulated progress, not actual gameplay.
- Upstream [story status dated 2026-12-26](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/story.md) reports in-client progress through Liyue Act III, and a broader automatic chapter walk with skips. [Developer walk notes](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-walk.md) report about 6,900 steps/AR51 in a walk, but also an earlier Nod-Krai Act VI stoppage (602731) and not-yet-reached later acts. These documentation statements differ in scope/date, and the exact runtime input revision is not recorded. Do not merge their counts into a measured current baseline. Newer scenes' original server scripts may be absent even in public packs, so an authorized client alone would not supply them.
- For any actual run, report source/resource/runtime IDs, actual test XML counts (passed/failed/skipped), chapter-specific completed-main IDs, waiting/unfinishable steps, errors, end reason, and separate simulated-completion categories from the journal. Count force/seed/unplayable separately; never claim their gameplay completed. Report naturally observed gameplay only in a distinct future user-authorized test, without admin/quest-skip actions.
- There is no full real Story Walk baseline for Teyvat-Offline at this checkpoint: **not run / resource authorization blocked**. No artificial resource fixture, forced-completion count or earlier unit-test suite can stand in for it.

**Priority for tomorrow:** verify documented lawful resource provenance and compatibility first. If the gate passes, execute the safe sandbox-only baseline and journal procedure above, preserving exact outputs and comparison evidence. If not, continue original synthetic story state machine, spawn/quest/regression and save-safety tests; preserve the blocker explicitly. Separately assess the user's legitimate client/runtime and offline lifecycle only with their approval, following the previous [offline deployment plan](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/docs/linux-mint-offline-install/docs/teyvat-offline/LINUX_MINT_INSTALL_EN.md) and [operational procedure](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/experiment/offline-diagnostics-v3/docs/teyvat-offline/OFFLINE_OPERATIONS_EN.md). No unsupported claim of complete offline RPG readiness.
