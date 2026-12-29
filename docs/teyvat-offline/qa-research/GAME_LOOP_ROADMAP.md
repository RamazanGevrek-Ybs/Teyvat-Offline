# Teyvat-Offline Game Loop Driven Development — Ana yol haritası / Master roadmap
**Updated:** 29 Dec 2026 16:09 TRT · **Target review:** 15 Jan 2027 · **Client:** 7.3.0 pinned.  
Main branch unchanged. Engineering goal, not a promise of completion: a natural, offline RPG loop **story → exploration → materials → domains → character development → endgame → rewards → further progress**, without boosted/cheat economy on the normal account. Current development phase: **1 — Story & natural progression**. Earlier research and P0–P4 remain preserved in [ROADMAP.md](ROADMAP.md) and the experiment branches. This file controls prioritization going forward.

## Evidence model / Ölçüm
For each region, mechanic, quest/boss/domain ID and scenario record separate: REAL_CLIENT_NATURAL_VERIFIED, SERVER_VERIFIED, SIMULATED, SKIPPED, FORCED, BLOCKED, NOT_TESTED. These are evidence categories, not cumulative progress; report denominators only from identified in-scope manifests, never infer full coverage from JUnit green, menu presence, or reached last quest. A JUnit run using seeded levels, direct event triggers or forced completion isn't natural progression. Use candidate/base versions, fixture hashes, skip reasons, reproducible log evidence and failure counts. No imaginary completion percentages. 
Critical P0 anywhere: crash, hard progression block, save damage, infinite loading, reward error/duplication, broken basic combat and security issue. Next-stage dependencies needed for story are pulled into Phase 1 rather than delayed. 
Time budget approximate: **60% story/Story Walk, 25% actual gameplay defects, 15% supporting automation**; change based on blockers. Prefer Story Walk, real server-side mechanism tests, then verified-schema headless contracts, then server-assisted short GUI and actual-client/manual acceptance. No full story by slow frame-by-frame GUI.

## Seven phases / Yedi aşama

| Phase | Scope / Kapsam | Verified today / Bugünkü kanıt | Open / next gate |
|---|---|---|---|
| 1. Story & natural progression / Hikâye | Main chains, starts/conditions, NPC, dialogue/cutscene, quest combat/puzzles/domains, scene transfer, rewards/save/relogin; character & world quests after main | Stage4 source suite 2,224 Java passed, 6 skipped; focused quest corrections documented, not regional natural coverage. 29 Dec actual client login and general scene transitions passed; no new story route claim. Strict Walk policy 45/45 isolated Java controls (integration not compiled by that agent). | Fresh prologue full discovery finished on separate Mongo: 5,841 simulated done, 50 forced, 76 unplayable, 75 waiting (2 unfinishable); no natural coverage. Weather area candidate actual application JUnit 13/15→15/15, fixture-hook candidate actual JUnit 2/2; rerun after baseline. Prioritized region queue below. Identify earliest common blockers, red/green, rerun checkpoint. |
| 2. Exploration / Keşif | chest/loot, spawn/respawn/elites/world bosses, waypoints/statues, oculi, puzzles/Seelie, gathering, regional exploration/challenges/rewards and natural AR | Real game UI portal and statue teleport passed in QA; prior and current drown/fall evidence documented separately. Spawn source work/test candidate, not global spawn coverage. | Chest/reward idempotence, actual enemy respawns, AR and regional mechanics. If required by story, pull into Phase 1. |
| 3. Domains & farming / Zindan ve farm | artifacts, talent books, weapon materials, story/weekly bosses, Ley Lines, Condensed Resin, entry/waves/time/outcome/retry/cost/claims | Existing server target tests include dungeon checkpoint and scene gates; no general completed real farm proof. | Actual challenge completion, reward/cost atomicity, repeatability and storage; prioritize story domains first, then progression dependencies. |
| 4. Character & combat / Karakter ve savaş | character/weapon levels, ascension, talents, artifacts/set bonus, constellations, passives, skills/bursts, elemental/Lunar, energy/damage/heal/shield, synergies/AI | Real movement and death UI; prior MaxHP zero and burstless energy isolated regressions. Columbina Lunar/skill live behavior unverified; normal combat death deferred. | First actual ordinary combat, basic damage/energy/kill/drop, role-specific reactions, upgrade and inventory consumption. |
| 5. F2P economy / Günlük ekonomi | commissions, natural resin and weekly resets, primogems, pity/character/weapon/Chronicle banner, shop, crafting/cooking, expeditions/reputation, legitimate repeatable content, offline calendar optional | Chronicle source fix 3 red→green; live target selection before fix showed wrong item type, retest pending. Resin grant timer defect candidate 4/6→6/6 real manager with doubles, no integrated live proof. Boosted QA profile is not economy evidence. | Natural clean account (separate), no free character/unlimited grant; deterministic reward ledger, resin/pity persistence, reset and repeatability. Pull only critical reward defects forward. |
| 6. Endgame / İleri içerikler | Spiral Abyss, Imaginarium Theater, Stygian Onslaught and other **version-verified** permanent challenges: eligibility, stages, spawns, selection, scoring, timer, stars, difficulty, rewards/rotations/retry/save | Launcher/official source claims may exist; no complete 7.3.0 endgame gameplay proof. No assertions based on menu. | Validate version availability from official sources/pinned config, then each complete challenge, correct rewards and repeatable reset; only after natural progression dependencies except P0. |
| 7. Stability & usability / Kararlılık | RAM/CPU/FPS/load, long session, offline launch, integrity, safe update/backups, launcher, regression | QA original and second private archive SHA/gzip validated; first restore 815 counts, real login, movement and teleports. Launcher compatibility patch worked in current session. Laptop one server/game; observed peak GPU 82°C and low available RAM; no FPS measured. | verified save re-login and durable semantic restore; loopback-only acceptance, thermal/resource guards, low-overhead QA, reproducible pinned installation/update. |

## Region queue / Bölge sırası, Phase 1
1. Mondstadt — baseline discovery run from prologue started; real natural regional coverage **unknown**. Next: earliest unplayable/forced/stuck main IDs, shared mechanics, checkpoint and focused regression.
2. Liyue — NOT MEASURED by current live/Story Walk run; queue after baseline taxonomy and Mondstadt blockers, independent chapter checkpoint if supported; no spoilers.
3. Inazuma — same status.
4. Sumeru — same status.
5. Fontaine — same status.
6. Natlan — same status.
7. Nod-Krai — older source audit had explicit skips and unresolved client-variable behavior; no new live verification. Separate IDs/known gaps; don't merge old report scopes.
8. Snezhnaya — verify which content is actually present/available in 7.3.0; no invented roadmap coverage. 
When region mapping cannot be established from authorized pinned metadata, label UNKNOWN rather than assign based on numeric ID or narrative assumptions. Full discovery can continue beyond blockers (separate forensic mode); strict targeted acceptance prohibits forced success. Track automatic versus genuine, and untested separately.

## P0–P4 mapping and next work
| Prior ID | Game Loop phase | Current status / exact next |
|---|---|---|
| QA-00 | enabling, all | research and verdict prototype verified, no extra generic research. |
| QA-01 | 1/7, P0 | synthetic fixture guard 19/19; real isolated Story Walk Mongo 27031 now created. actual snapshot verification pending. Never drop/replace existing saves. |
| QA-02 | 1/7, P0 | 29/29 trace parser, actual manual/automated scene packets; full revival capture pending (auto click failed before request). |
| QA-03 | 1, P0 | journal auditor 19/19; strict policy 45/45. Full discovery prologue baseline completed, actual resources; journal verdict BLOCKED_OR_SKIPPED. Then exact strict targets on same source. |
| QA-04 | 1/7, P0 | re-evaluate progress blockers from first actual journal; ordinary death and restart pending. |
| QA-05 | 1/3/4, P1 | only verified schema/actual handler tests for a blocker; no guessed fields or packet numbers. |
| QA-06 | enabling, P1 | 9/9 visual dry-run synthetic and 19/19 guarded X11 controls; actual limited keyboard/mouse gameplay passed; not all UI controls robust. Only use when needed. |
| QA-07 | 1, P1 | extract common mechanic scope and focused regressions from actual journal. |
| GAME-01 | 2/5, P1 (critical P0) | daily/spawn and resin timer candidate; test integrated when necessary, not replace story work. |
| GAME-02 | 3/4, P1 | battle/Lunar, enemy/quest combat as dependency. |
| GAME-03 | 5, P2 | Chronicle source case and natural profile; no boosted normal gameplay. |
| QA-08 | 1/7, P2 | immutable chapter/quest snapshots, compare old/new same fixture; baseline snapshot unique, restore safety and provenance pending. |
| PERF-01 | 7, P3 | actual PC memory/thermal measurements, no unsupported FPS; one heavy workload at once. |
| QA-09 | enabling, P4 | adaptive vision only if valuable for blocked scenarios; no full automation investment for its own sake. |

## Current pinned candidates/evidence
- [Stage4](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/e55c9509305496423c4fd40478ddc8929515aaab): previous 2,224 server tests; [playtest fixes](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488), 33/33 focused server tests and earlier manual drowning/fall.
- [Strict Story Walk](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/ebd7f271742ed721dbfcd79ecb8eb6bf2a8adf18): Java policy 45/45, full integration not yet verified.
- [Resin timer candidate](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/2e4ec6df9c2df24231d3ddc64f3b49180ec1c4cf): 4/6 to 6/6 real class with doubles; full app not verified.
- [Guarded X11](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/181b82c0ac775fe867dd5d255ffa2853894dd16f): 19/19 stub/CLI tests; root actual UI via ordinary X11 commands distinct evidence. More in current checkpoint.
- Baseline Story Walk runs existing stage4 test source + base e55c950 fat JAR + verified candidate overlay, JUnit 6.1.3 pinned. Separate local QA physical DB port 27031, prologue start, versioned snapshot and private log. Do not expose narrative or game assets.

## Operating instructions / İşleyiş
At each session read latest roadmap, checkpoints, user instructions; select highest current phase P0/P1 viable problem. Reproduce before code change; minimum scope and controls; run targeted and periodic full discovery; separate verified candidate and branch, source/test check and GitHub readback. Record coverage, blocked and new blocker; if unable, move to alternate useful task. Plain Turkish and English technical notes, no story spoilers. Use cloud/local as appropriate, user authorizes project work including local control/test; no paid/Colab, no other personal/project files, no security bypass, no new client version. Original Columbina archive immutable and private; isolated fixture copies only. Never post game assets, private saves, narrative/quest dialogue, raw private logs. Use safe least privileges and resource limits. 

## Latest checkpoint / Güncel kanıt (15:18 TRT)
- [Actual Story Walk running checkpoint](STORY_WALK_BASELINE_20261229_RUNNING.md), [live QA automation](LIVE_UI_AUTOMATION_20261229.md), [real metadata inventory](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/a70f3799be7831bc931d0a32b42eb97a6188c730). Data pack 4,576 distinct main files / 34,556 distinct sub IDs, chapter endpoints 326/326 present where both declared; 37 empty main files. Region mapping and natural denominator unknown.
- [Weather shared mechanism candidate](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/6f3092b666aca5ca4d6a860f59e5f260a637fdbb/docs/teyvat-offline/qa-research/STORY_WEATHER_REAL_JUNIT.md): actual application 13/15→15/15. No deployed client or actual scene visual proof. Prior separate source contract 13/17→17/17.
- [Trial fixture provenance candidate](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/57b30b5235a037c0e5d7ae0be8ed78c8fd35df33/docs/teyvat-offline/QA_STORY_TRIAL_FIXTURE_REAL_JUNIT.md): full eight changed test sources compiled on real fat JAR; registered handler + policy 2/2 actual JUnit (62 nested assertions); records BLOCKED_FIXTURE without false login or production change. Next same authorized baseline replay, not a live trial avatar fix.
- Real baseline completed 15:37, 4.1GiB memory available, no game client. Snapshot readback matches all 5,967 ordered journal records; archive SHA/gzip/dry-run passed. Real restored login and region-specific natural coverage remain unverified.

## 16:09 TRT — Completed discovery benchmark / Tamamlanan keşif referansı
[Final bilingual numeric report](STORY_WALK_BASELINE_20261229_FINAL.md), verified by journal auditor: BLOCKED_OR_SKIPPED, 5,841 simulated done, 50 forced, 76 unplayable, 75 waiting (including 2 unfinishable), 43 async fixture warnings; 833 main maps, 745 reported finished. No natural regional percentage. Next: explicit chapter mapping and earliest Mondstadt blocker, strict fixture provenance and snapshot integration, focused same-fixture replay. Original Columbina archive SHA rechecked. No raw narrative uploaded.

## 16:12 TRT — Mondstadt P1 target and data restore
[Explicit chapter join and first four combat blockers](MONDSTADT_GROUP_CLEAR_BASELINE.md): chapters 1001–1003, 256 simulated done and 4 forced (all QUEST_CONTENT_CLEAR_GROUP_MONSTER). No missing group-script file in local resources; runtime spawning, waves and combat remain unverified. First target 37303, strict early endpoint 31101; no force. Actual archive restore in isolated fresh namespace passed 10 collections / 7,994 identical documents; Player.onLoad/replay still pending. Parallel source-only work: fixture+immutable snapshot integration, group-clear evidence-oriented targeted tests. Candidate strict fresh-prologue replay being launched locally in separate 27033; no real save touched.
