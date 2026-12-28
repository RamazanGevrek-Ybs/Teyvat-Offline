# Regional story evidence board — 7.3.0

**Baseline:** Grasscutter 7.3.0-15, pinned upstream `d39e7352260b8962eec408096401da895a0aa840`. Fork candidate `62d678fb030e5f11e7d9eeabf2ffb57e197c4bd3`. Date: 28 December 2026.

Eight regions and three separately tracked categories (Archon, Story, World). This is a **documented evidence inventory**, not a complete quest database or new full Story Walk. All eight regions' own client and full-walk status remain NOT_TESTED. The full walk is blocked here because verified authorized scene data and real runtime prerequisites have not been established. No proprietary/client data, user's computer, or paid resources were used.

The regional World category includes **explicitly marked world-system context**, not only World Quests; e.g., chest, puzzle, fishing or weather evidence does not count as completed quests. The machine-readable JSON labels these scope kinds separately. IDs appear only where pinned docs name them; no missing IDs are inferred from names. Counts belong to the documented scope, not a claim of regional completion.

**Actual fork evidence:** Stage3 Java 2,210 pass / 0 fail / 6 skipped (2,216 total), Python 67/67, including the story report's synthetic tests (0/2 before, 2/2 after). The fixed report distinguishes assisted/skipped/forced/unrecorded completion. None of these tests is a game playthrough.

| Status | Meaning |
|---|---|
| NOT_TESTED | No evidence at this scope, or our client/walk remains untested. |
| BLOCKED | Explicit missing data, script or observed blocker; does not necessarily block an entire region. |
| SKIPPED | Reported bypass or skipped step/fight; not natural completion. |
| FORCED | Explicit forced completion, e.g. command; not played. |
| SOURCE_FIXED | Source implementation or correction exists; no claim of live verification for that item. |
| AUTOMATED_VERIFIED | Server-side walk or scoped automatic test reported; not proof of visual/fight correctness. |
| CLIENT_VERIFIED | **Upstream maintainer** reports actual client operation for explicitly scoped item. Not an independent fork result. |

The origin column identifies `UPSTREAM_REPORTED`, `FORK_SYNTHETIC`, and `NO_REGIONAL_EVIDENCE`. P0 is the next-client critical path; P1 next relevant checks; P2 later region/dependency checks. No progress percentages: incomplete and differently scoped denominators make such a percentage invalid.

## Read carefully: conflicting snapshots

- Pinned story.md (2026-12-26) and changelog report Nod-Krai VI–X server traversal with skips. Older dev/story-walk.md states a stop at 602731 and unreached VII–X. Treat the former as newer upstream reporting, keep historical caveat, and require a fresh authorized, versioned walk for current certainty.
- status.md reports **149** broken World Quests not offered. dev/quest-data-gaps.md separately reports **345** excluded/125 retained of **470** broken World Quests in a 7.2 scan. Do not derive an improvement count by subtracting these, or treat either as a regional denominator.
- 7.2 scan totals: Archon 303 mains (106 with unplayable steps, 1,114 unplayable steps); Story 467 mains (102 affected, 684 unplayable); World 3,118 mains (470 affected, 1,826 unplayable). Latest status describes 49 Story Key quests in automatic menu/walk tests, 18 Tribal Chronicles acts in server tests, 102 Hangout endings in server tests. These are global counts with scope limits.
- One hidden unplayable step reported between Prologue and Sumeru Act V is cross-region, not one gap per region. Resource scan counts for later acts are not unique by region and must not be added indiscriminately.
- Snezhnaya main quest IDs 7025, 7026, 7027, 7029 are explicitly not part of the Act VI chain even though carrying its chapter ID; they are not started by that act. No completion or blockage is inferred.
- The furthest continuous upstream real playthrough is *The Fond Farewell* (Liyue Act III). The named 18 completed story/side quests are kept in [JSON](REGIONAL_PROGRESS.json); where documentation does not establish a regional/type label, it is left unassigned.


Evidence inventory: 8 / 24 / 71. Regions / category panels / evidence items (not completed quest counts).

Status counts: 
AUTOMATED_VERIFIED=11, BLOCKED=9, CLIENT_VERIFIED=17, FORCED=1, NOT_TESTED=15, SKIPPED=8, SOURCE_FIXED=10.

## Mondstadt

### Archon Quests

| Priority | Status / origin | Scope | Source |
|---|---|---|---|
| P0 | CLIENT_VERIFIED / UPSTREAM_REPORTED | Upstream finished Prologue I–III on a new account with workarounds. Not our run; story-fight climbing and seal behavior still incomplete. | [story](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/story.md) [playtest](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-playtest.md) |
| P0 | AUTOMATED_VERIFIED / UPSTREAM_REPORTED | Upstream server walk reached ends of Acts I, II and III. | [walk](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-walk.md) |
| P0 | SKIPPED / UPSTREAM_REPORTED | Walk bypassed two fights in Act II and two in Act III; mechanism not established by the summary. | [walk](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-walk.md) |
| P0 | BLOCKED / UPSTREAM_REPORTED | Story Dvalin climbing failed; aim at the weak spot with a bow is an upstream workaround. Seal lights vanish on distant walk, linger after use; battle timer absent. IDs: gadget 42901069. Whether story climbing should be allowed at all is not yet established. Weekly boss climbing was tested; do not treat it as the story fight. | [story](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/story.md) [playtest](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-playtest.md) |
| P2 | BLOCKED / UPSTREAM_REPORTED | Later Mondstadt chapter 1004 at AR40: resource scan reports 8/9 main quests and 64/97 steps unplayable. IDs: chapter 1004. | [gaps](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/quest-data-gaps.md) |

### Story Quests

| Priority | Status / origin | Scope | Source |
|---|---|---|---|
| P1 | AUTOMATED_VERIFIED / UPSTREAM_REPORTED | Amber and Razor Story Quests reached the end by server walk. | [walk](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-walk.md) |
| P1 | SKIPPED / UPSTREAM_REPORTED | Four fights in the combined Amber/Razor walk were skipped. | [walk](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-walk.md) |
| P1 | CLIENT_VERIFIED / UPSTREAM_REPORTED | Upstream finished Kaeya-related content and glider quest sequence named in story.md. Only named quests, not all regional Story Quests. | [story](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/story.md) [playtest](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-playtest.md) |

### World Quests and explicitly scoped world context

| Priority | Status / origin | Scope | Source |
|---|---|---|---|
| P1 | CLIENT_VERIFIED / UPSTREAM_REPORTED | In the Aftermath finished after destructible roadblocks and totems were fixed (historical playtest). | [story](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/story.md) [playtest](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-playtest.md) |
| P1 | CLIENT_VERIFIED / UPSTREAM_REPORTED | **World-system context (not quest completion):** Mondstadt reputation quests/level rewards/residents' requests tested; oculi collecting/offering tested in Mondstadt. | [status](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/status.md) [changelog](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/CHANGELOG.md) |
| P1 | NOT_TESTED / NO_REGIONAL_EVIDENCE | **Coverage gap:** No comprehensive regional World Quest walk or all-world-group client proof here. | [status](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/status.md) [stage3_story](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/62d678fb030e5f11e7d9eeabf2ffb57e197c4bd3/docs/teyvat-offline/STORY_AUDIT.md) |

## Liyue

### Archon Quests

| Priority | Status / origin | Scope | Source |
|---|---|---|---|
| P0 | CLIENT_VERIFIED / UPSTREAM_REPORTED | Upstream finished Chapter I Acts I–III through The Fond Farewell, including three Guizhong Ballistas in Turning Point. | [story](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/story.md) [status](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/status.md) |
| P1 | AUTOMATED_VERIFIED / UPSTREAM_REPORTED | Upstream walk reached Chapter I Acts I–III, Chapter I Act IV, Liyue Chapter II Act IV (Jade Chamber Rising) and listed interlude ends. | [walk](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-walk.md) |
| P1 | SKIPPED / UPSTREAM_REPORTED | Walk skipped one fight in Act I, one in Act II, three in Act III. | [walk](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-walk.md) |
| P1 | BLOCKED / UPSTREAM_REPORTED | Rex Lapis' body remains on Yujing Terrace after The Fond Farewell; upstream identifies client-side rendering, not a server group. | [story](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/story.md) |

### Story Quests

| Priority | Status / origin | Scope | Source |
|---|---|---|---|
| P1 | CLIENT_VERIFIED / UPSTREAM_REPORTED | Xiangling's Cooking Showdown is on the upstream finished-story/side list; ingredient handoff tested. Name-specific, may travel across regions; no entire Liyue Story Quest coverage claim. | [story](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/story.md) [changelog](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/CHANGELOG.md) |
| P2 | NOT_TESTED / NO_REGIONAL_EVIDENCE | No full Liyue Story Quest coverage map documented by the pinned sources. | [story](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/story.md) [walk](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-walk.md) |

### World Quests and explicitly scoped world context

| Priority | Status / origin | Scope | Source |
|---|---|---|---|
| P1 | CLIENT_VERIFIED / UPSTREAM_REPORTED | **World-system context (not quest completion):** Liyue Jueyun Karst crane statue puzzle and Luhua Pool fishing spot tested; crafting at Liyue Harbor tested. | [status](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/status.md) [changelog](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/CHANGELOG.md) |
| P1 | NOT_TESTED / NO_REGIONAL_EVIDENCE | **Coverage gap:** Specific named world/side quests were finished upstream; no complete regional World Quest proof or regional numeric coverage. | [story](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/story.md) [status](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/status.md) |

## Inazuma

### Archon Quests

| Priority | Status / origin | Scope | Source |
|---|---|---|---|
| P0 | AUTOMATED_VERIFIED / UPSTREAM_REPORTED | Upstream walk reached Chapter II Acts I–III; once Act I ends Ayaka/Yoimiya free Story Quest handoffs are meant to enable Act II. No natural client completion reported for Acts I–III. | [walk](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-walk.md) [changelog](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/CHANGELOG.md) |
| P0 | SKIPPED / UPSTREAM_REPORTED | Server walk skipped one fight in Act I, two in Act III. | [walk](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-walk.md) |
| P0 | SOURCE_FIXED / UPSTREAM_REPORTED | RequiredStoryChapterSupport starts required free Story Quests rather than consuming Story Keys; source fix reported in v7.2.0-2. | [changelog](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/CHANGELOG.md) [stage3_story](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/62d678fb030e5f11e7d9eeabf2ffb57e197c4bd3/docs/teyvat-offline/STORY_AUDIT.md) |
| P0 | NOT_TESTED / NO_REGIONAL_EVIDENCE | Live Act I→Ayaka/Yoimiya→Act II/III transitions, relog and combat must be tested. | [story](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/story.md) [stage3_story](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/62d678fb030e5f11e7d9eeabf2ffb57e197c4bd3/docs/teyvat-offline/STORY_AUDIT.md) |

### Story Quests

| Priority | Status / origin | Scope | Source |
|---|---|---|---|
| P0 | AUTOMATED_VERIFIED / UPSTREAM_REPORTED | Ayaka and Yoimiya first Story Quests reach their ends in upstream walk. | [walk](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-walk.md) |
| P0 | SOURCE_FIXED / FORK_SYNTHETIC | Fork Stage3 source/synthetic chapter-boundary support; no regional client verification. | [stage3_tests](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/62d678fb030e5f11e7d9eeabf2ffb57e197c4bd3/docs/teyvat-offline/STAGE3_TESTS.json) [stage3_story](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/62d678fb030e5f11e7d9eeabf2ffb57e197c4bd3/docs/teyvat-offline/STORY_AUDIT.md) [stage3_candidate](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/62d678fb030e5f11e7d9eeabf2ffb57e197c4bd3/docs/teyvat-offline/STAGE3_CANDIDATE.md) |

### World Quests and explicitly scoped world context

| Priority | Status / origin | Scope | Source |
|---|---|---|---|
| P1 | CLIENT_VERIFIED / UPSTREAM_REPORTED | **World-system context (not quest completion):** One Inazuma Electroseelie followed to its chest; Tsurumi fog tested. | [changelog](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/CHANGELOG.md) |
| P1 | SOURCE_FIXED / UPSTREAM_REPORTED | **World-system context (not quest completion):** Upstream source fix for previously empty script-driven places includes Inazuma/Enkanomiya; regional count not available. 377 across several regions, not 377 in Inazuma; the changelog says progression not client-tested. | [changelog](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/CHANGELOG.md) |
| P2 | NOT_TESTED / NO_REGIONAL_EVIDENCE | **Coverage gap:** Full regional World Quest coverage unavailable. | [status](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/status.md) |

## Sumeru

### Archon Quests

| Priority | Status / origin | Scope | Source |
|---|---|---|---|
| P1 | AUTOMATED_VERIFIED / UPSTREAM_REPORTED | Upstream walk reached ends of Chapter III Acts I–V and reported completion of Caribert/Inversion of Genesis as server traversal. Full live run stops at Liyue; later traversal includes unplayable steps. | [walk](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-walk.md) [story](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/story.md) |
| P1 | BLOCKED / UPSTREAM_REPORTED | Caribert Destined Encounter missing sphere group and empty house; scene-only content unavailable. IDs: subquest 800907; subquest 800911; scene 20180; group 133302739. | [gaps](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/quest-data-gaps.md) [playtest](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-playtest.md) |
| P1 | SKIPPED / UPSTREAM_REPORTED | Caribert test account continued with chat-announced scene skips. Cutscene-to-cavern 801214 rule also skips; not yet played there. IDs: subquest 800909, 801018, 801214. | [story](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/story.md) [playtest](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-playtest.md) [gaps](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/quest-data-gaps.md) |
| P1 | FORCED / UPSTREAM_REPORTED | Two historical Caribert steps completed by quest finish while rules were being developed; not natural completion. IDs: subquest 800909, 800917. | [playtest](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-playtest.md) |
| P1 | SOURCE_FIXED / UPSTREAM_REPORTED | Inversion of Genesis deadlock at 303125 repaired; 303102 merchant talk tested separately upstream. Resource scan still reports 3/69 unplayable steps. IDs: chapter 1307; subquest 303125, 303102, 303103, 303123, 303124. | [gaps](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/quest-data-gaps.md) [walk](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-walk.md) |

### Story Quests

| Priority | Status / origin | Scope | Source |
|---|---|---|---|
| P2 | NOT_TESTED / NO_REGIONAL_EVIDENCE | Global Story Quest menu/walk evidence exists; no Sumeru-specific complete character Story Quest list established in pinned docs. | [status](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/status.md) [story](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/story.md) |

### World Quests and explicitly scoped world context

| Priority | Status / origin | Scope | Source |
|---|---|---|---|
| P1 | CLIENT_VERIFIED / UPSTREAM_REPORTED | **World-system context (not quest completion):** Withering Zone guardians/tumor/chest tested upstream; hitting branches not yet tested. | [changelog](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/CHANGELOG.md) |
| P2 | SOURCE_FIXED / UPSTREAM_REPORTED | **World-system context (not quest completion):** Previously empty script places (shared 377) and missing start actions fixed in source in Sumeru; beam emitters and regional broad coverage not tested. | [changelog](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/CHANGELOG.md) |
| P2 | NOT_TESTED / NO_REGIONAL_EVIDENCE | **Coverage gap:** No complete Sumeru World Quest count or natural playthrough evidence here. | [gaps](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/quest-data-gaps.md) [status](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/status.md) |

## Fontaine

### Archon Quests

| Priority | Status / origin | Scope | Source |
|---|---|---|---|
| P1 | AUTOMATED_VERIFIED / UPSTREAM_REPORTED | Upstream server walk reached Chapter IV Acts I–VI ends; chapters 1403–1405 and 1406 named. IDs: chapter 1403, 1404, 1405, 1406. | [walk](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-walk.md) [story](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/story.md) |
| P1 | BLOCKED / UPSTREAM_REPORTED | Fontaine resource scan 137/458 unplayable steps (20/29 mains); missing scene scripts cannot be installed from client data. | [gaps](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/quest-data-gaps.md) [story](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/story.md) |
| P1 | SOURCE_FIXED / UPSTREAM_REPORTED | Act I deadlocks 400518/400618 and Act II 400223 repaired in source; hidden quest 74668 starts when a Fontaine statue is unlocked. IDs: subquest 400518, 400618, 400223; quest 74668. No client test reported for diving unlock. | [gaps](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/quest-data-gaps.md) [walk](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-walk.md) [changelog](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/CHANGELOG.md) |

### Story Quests

| Priority | Status / origin | Scope | Source |
|---|---|---|---|
| P2 | NOT_TESTED / NO_REGIONAL_EVIDENCE | Newer Story Quests from around 4.0 may have no goal at some steps; no Fontaine-specific client completion coverage. | [status](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/status.md) |

### World Quests and explicitly scoped world context

| Priority | Status / origin | Scope | Source |
|---|---|---|---|
| P2 | CLIENT_VERIFIED / UPSTREAM_REPORTED | **World-system context (not quest completion):** Upstream Fontaine music records and no-respawn behavior tested. | [changelog](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/CHANGELOG.md) |
| P2 | SOURCE_FIXED / UPSTREAM_REPORTED | **World-system context (not quest completion):** Shared newer-region chest/oculi duplication and placement corrections include Fontaine; no Fontaine-wide client check. | [changelog](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/CHANGELOG.md) |
| P2 | BLOCKED / UPSTREAM_REPORTED | **World-system context (not quest completion):** Fishing status says data has no spots from Fontaine onward; don't invent spots or classify all quests by that gap. | [status](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/status.md) |
| P2 | NOT_TESTED / NO_REGIONAL_EVIDENCE | **Coverage gap:** No complete Fontaine World Quest evidence. | [status](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/status.md) |

## Natlan

### Archon Quests

| Priority | Status / origin | Scope | Source |
|---|---|---|---|
| P2 | SKIPPED / UPSTREAM_REPORTED | Server walk Chapter V 1500–1506 reached endpoint with many script-related skips; no live completion. IDs: chapter 1500, 1501, 1502, 1503, 1504, 1505, 1506. | [walk](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-walk.md) [story](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/story.md) |
| P2 | BLOCKED / UPSTREAM_REPORTED | Resource scan 234/531 unplayable steps, 23/33 mains affected. | [gaps](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/quest-data-gaps.md) [story](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/story.md) |

### Story Quests

| Priority | Status / origin | Scope | Source |
|---|---|---|---|
| P2 | AUTOMATED_VERIFIED / UPSTREAM_REPORTED | All 18 Tribal Chronicle acts started/finished in upstream server-side test. | [status](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/status.md) [changelog](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/CHANGELOG.md) |
| P2 | CLIENT_VERIFIED / UPSTREAM_REPORTED | One Tribal Chronicle act played start to finish and next started; specific act ID not stated. | [status](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/status.md) |
| P2 | NOT_TESTED / NO_REGIONAL_EVIDENCE | Other Tribal Chronicle acts and Natlan-wide Story Quest coverage remain unverified live. | [status](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/status.md) |

### World Quests and explicitly scoped world context

| Priority | Status / origin | Scope | Source |
|---|---|---|---|
| P2 | CLIENT_VERIFIED / UPSTREAM_REPORTED | **World-system context (not quest completion):** Natlan chest duplicate-spawn correction tested upstream; oculi case not yet tested. | [changelog](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/CHANGELOG.md) |
| P2 | SOURCE_FIXED / UPSTREAM_REPORTED | **World-system context (not quest completion):** Six-tribe reputation and rewards implemented, not yet tested in game. | [changelog](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/CHANGELOG.md) |
| P2 | AUTOMATED_VERIFIED / FORK_SYNTHETIC | **World-system context (not quest completion):** Stage3 test-only phlogiston protocol/fixture port retained locked/outside/replenishment checks; upstream live status still not tested. Synthetic Java fixture, not world quest play. | [stage3_tests](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/62d678fb030e5f11e7d9eeabf2ffb57e197c4bd3/docs/teyvat-offline/STAGE3_TESTS.json) [status](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/status.md) |
| P2 | NOT_TESTED / NO_REGIONAL_EVIDENCE | **Coverage gap:** No live full regional World Quest evidence. | [status](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/status.md) |

## Nod-Krai

### Archon Quests

| Priority | Status / origin | Scope | Source |
|---|---|---|---|
| P2 | AUTOMATED_VERIFIED / UPSTREAM_REPORTED | Prelude–Act V server walk reached endpoint; act and handoff rules used. IDs: chapter 1602, 1600, 1601, 1603, 1604, 1605. | [walk](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-walk.md) [story](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/story.md) |
| P2 | SKIPPED / UPSTREAM_REPORTED | Newer story report and pinned changelog say server walk reaches Act X with 16 skipped steps in VI–X; older dev walk described a stop at 602731. IDs: chapter 1606, 1607, 1608, 1609, 1610, 1611; subquest 602731. Chapter 1607–1611 range denotes Acts VII–X as described by dev docs, not invented one-to-one mapping; no new walk here. | [story](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/story.md) [walk](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-walk.md) [changelog](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/CHANGELOG.md) |
| P2 | CLIENT_VERIFIED / UPSTREAM_REPORTED | Upstream Act VI test account reached the talk with Columbina (Nasha Town night entrance), steps 602703/602704 only. IDs: subquest 602703, 602704. | [story](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/story.md) [changelog](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/CHANGELOG.md) |
| P2 | BLOCKED / UPSTREAM_REPORTED | Resource scan from Where the Moon Rises onward: 304/863 unplayable steps, 26/39 mains affected. | [gaps](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/quest-data-gaps.md) [story](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/story.md) |

### Story Quests

| Priority | Status / origin | Scope | Source |
|---|---|---|---|
| P2 | NOT_TESTED / NO_REGIONAL_EVIDENCE | No complete Nod-Krai-specific Story Quest playthrough evidence; Columbina steps above are Archon, not Story Quest coverage. | [story](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/story.md) [status](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/status.md) |

### World Quests and explicitly scoped world context

| Priority | Status / origin | Scope | Source |
|---|---|---|---|
| P2 | SOURCE_FIXED / UPSTREAM_REPORTED | **World-system context (not quest completion):** Shared chest/oculi duplicate removal includes Nod-Krai; no region-wide client test recorded. | [changelog](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/CHANGELOG.md) |
| P2 | CLIENT_VERIFIED / UPSTREAM_REPORTED | **World-system context (not quest completion):** Serenitea realm change to Nod-Krai and building/saving tested, not a World Quest. | [status](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/status.md) |
| P2 | NOT_TESTED / NO_REGIONAL_EVIDENCE | **Coverage gap:** No natural full Nod-Krai World Quest evidence. | [status](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/status.md) |

## Snezhnaya

### Archon Quests

| Priority | Status / origin | Scope | Source |
|---|---|---|---|
| P2 | AUTOMATED_VERIFIED / UPSTREAM_REPORTED | Upstream story walk reached ends of Acts I–IV (1700–1703); historical Act I retry-loop repaired. IDs: chapter 1700, 1701, 1702, 1703; subquest 701139. | [walk](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-walk.md) [gaps](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/quest-data-gaps.md) |
| P2 | SKIPPED / UPSTREAM_REPORTED | Upstream 2026-12-19 snapshot walk reached end of Acts V–VIII (1704–1707) with 23 script skips; new conditions derived from per-quest files and order. IDs: chapter 1704, 1705, 1706, 1707; main_quest 7030, 7031, 7023, 7028, 7033, 7034, 7035, 7036, 7037. Snapshot test cannot establish a natural earlier chain; order not client-tested. | [walk](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-walk.md) [story](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/story.md) [changelog](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/CHANGELOG.md) |
| P2 | CLIENT_VERIFIED / UPSTREAM_REPORTED | Upstream tried Snezhnaya Act I start only, including chat-announced skip at Paimon step 701104 then next quest. IDs: subquest 701104. Partial start/skip observation; not full act success. | [story](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/story.md) [walk](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-walk.md) |
| P2 | BLOCKED / UPSTREAM_REPORTED | Resource scan 198/365 unplayable steps, 15/22 mains affected. Main quests 7025–7027 and 7029 carry Act VI chapter but are not part of that act, and are not started; this is a separate inventory note, not proof these IDs are blocked. | [gaps](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/quest-data-gaps.md) [walk](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-walk.md) |

### Story Quests

| Priority | Status / origin | Scope | Source |
|---|---|---|---|
| P2 | NOT_TESTED / NO_REGIONAL_EVIDENCE | No dated Snezhnaya-specific Story Quest complete client evidence available in pinned sources. | [story](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/story.md) [status](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/status.md) |

### World Quests and explicitly scoped world context

| Priority | Status / origin | Scope | Source |
|---|---|---|---|
| P2 | CLIENT_VERIFIED / UPSTREAM_REPORTED | **World-system context (not quest completion):** Upstream tested one script chest and oculus, Chimeric Shellspinner arena and rewards; exact official reward amounts unknown. | [changelog](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/CHANGELOG.md) |
| P2 | CLIENT_VERIFIED / UPSTREAM_REPORTED | **World-system context (not quest completion):** Frost/warmth HUD, HP cost, waypoint reset and relog tested upstream; later-region weather outlines missing. | [changelog](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/CHANGELOG.md) [status](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/status.md) |
| P2 | SOURCE_FIXED / UPSTREAM_REPORTED | **World-system context (not quest completion):** Five previously unloaded southern Snezhnaya areas fixed in source; only new boss arena client-tested. | [changelog](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/CHANGELOG.md) |
| P2 | NOT_TESTED / NO_REGIONAL_EVIDENCE | **Coverage gap:** No complete Snezhnaya World Quest inventory or client progression proof. | [status](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/status.md) |

## Next session

[Real-client and opt-in authorized story diagnostic plan](PLAYTEST_NEXT_EN.md). The [machine-readable inventory](REGIONAL_PROGRESS.json) is structurally checked by `validate_board.py` and rendered by `render_board.py`. These tools do not discover quest data or assert actual completion. Never publish unreviewed resources, real saves, identifying logs or a client. No PR opened.
