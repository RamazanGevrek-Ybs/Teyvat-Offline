# Upstream change check — 2026-12-28 13:36 UTC

## Revision and release

- Upstream: [propanisen/Grasscutter](https://github.com/propanisen/Grasscutter).
- Main head: [d39e7352260b8962eec408096401da895a0aa840](https://github.com/propanisen/Grasscutter/commit/d39e7352260b8962eec408096401da895a0aa840); committed 2026-12-27 16:07:58 UTC. Subject: Card table: no autoplay script for phones, generated protocol up to date.
- [GitHub compare](https://github.com/propanisen/Grasscutter/compare/d39e7352260b8962eec408096401da895a0aa840...main): **identical**, ahead 0, behind 0, 0 changed paths, 0 added/deleted lines. Independently confirmed cloud `git ls-remote` for main and tags.
- Latest published release from GitHub Releases API: [v7.3.0-15](https://github.com/propanisen/Grasscutter/releases/tag/v7.3.0-15), published 2026-12-27 16:16:35 UTC; tag points to the same head. Visible 7.3.0 release tags are -13 (27f78c8f), -14 (36252376), -15 (d39e7352). No newer 7.3 tag observed.
- Fork [main](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/main) also compares identical to the pinned upstream commit. It remains untouched.

No post-pin commit to cherry-pick, merge, or rebase. No post-pin overlap exists, since the upstream changed-file set is empty. On the existing fork [integration candidate](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/community/integration-candidate-20261228), comparison to the same base showed one commit, 15 changed paths (6 production, 9 test), +431/-87 lines: Columbina predicate/team fixture, story chapter boundary, investigation kill cooldown storage, fallback spawn reservation, daily stale-state packet, and earlier regression-test ports. Do not merge this branch into upstream or fork main based solely on the absence of upstream changes. Isolated behavioral validation still matters.

## Issues read from upstream (4 total, 1 open)

| Issue | Status | Maintainer's latest relevant result (not our verification) |
|---|---|---|
| [#1](https://github.com/propanisen/Grasscutter/issues/1) | Closed | v7.3.0-11 removed duplicated skill summons/hits; Yaoyao Burst summon lifecycle and Zhongli C6 healing fixed. Yanfei C6 not reproduced. |
| [#2](https://github.com/propanisen/Grasscutter/issues/2) | Closed | v7.3.0-12 fixes Aino/Collei Burst objects, Cryo Traveler C6 talent levels and HP-loop freeze. Iansan normal-enemy behavior tested; Sucrose earlier 60 FPS case worked, but see #4. |
| [#3](https://github.com/propanisen/Grasscutter/issues/3) | Closed | v7.3.0-14 one-time domain reward, reward restoration on login, Temple of Lion freeze-count challenge, group defeat completion fixes. Maintainer reports 33/36 domains have required completion data; 4061, 4063, 4064 lack a challenge trigger. Many were not played. |
| [#4](https://github.com/propanisen/Grasscutter/issues/4) | Open | Maintainer [27 Dec comment](https://github.com/propanisen/Grasscutter/issues/4#issuecomment-8124783894): v7.3.0-15 fix for Kinich gauge repeating, Yae Miko Sakura upgrades (level 3 tested; C6 level 4 not tested), Alhaitham Burst hit sequence (60 FPS; higher FPS not tested). Sucrose first attack with FPS unlocker remains open; 60 FPS works. |

### Overlap and decisions

- #1 is combat-summon duplication, not the fork's world fallback-spawn reservation. Preserve the already-present upstream combat fix and do not replace it on a name-level similarity.
- #3 concerns one-time domain reward and challenge routing. Our investigation timer, daily, story boundary and save-safety work must not recreate or bypass these completed mechanics. If domain completion cannot start because source data is absent, mark it blocked; do not skip, grant completion, or retrieve unlicensed sources.
- #4's fix predates our baseline already. Our Columbina effective team lookup is not a replacement for the maintainer's late-value combat synchronization correction. No unverified combat timing changes for Sucrose: the maintainer says high FPS remains under investigation, and the user has no game client available yet.
- Avoid mass merging old 7.2 upstream test fixtures or wholesale generated protocol replacement. Test ports should be based on current checked-in schemas and actually pass targeted tests; uncertain protocol identity (e.g. negative WorldPlayerReviveRsp opcode and competing mail candidates) remains pending.
- External resource-pack availability is a distinct prerequisite. Do not download/redistribute unauthorized resources, nor claim game tests passed from source-only checks.

Upstream sync recommendation: **hold the pinned 7.3.0-15 commit** and keep experiment branches isolated. Re-run compare before actual client tests or if new upstream commits appear; review changed paths and conflicts then, never automatically merge or publish a PR. This check is a point-in-time observation.
