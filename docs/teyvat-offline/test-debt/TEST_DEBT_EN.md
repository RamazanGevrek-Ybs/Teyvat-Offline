# Teyvat Offline — 7.3.0 legacy test-debt audit

> **Stage 3 follow-up, 28 December 2026:** Two more legacy classes ran RED 1/5 PASS (4 FAIL) and GREEN 6/6 PASS (includes a new stale-field rejection case): investigation routing and Natlan phlogiston replenishment. [Independent test-only branch and exact red/green evidence](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/community/port-investigation-phlogiston-73/docs/teyvat-offline/test-ports-stage3). Total 26 of 244 historical failures addressed across separate tested ports; **218 remain not shown resolved**. This supersedes the earlier unresolved count of 222 below. No new gameplay claims.

> **Follow-up, 28 December 2026:** The four source-reviewed candidates below were subsequently compiled and executed: 18/18 PASS (13 formerly failing), 0 failures/errors/skips. [Test-only branch and measured JUnit evidence](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/community/port-four-protocol-tests-73/docs/teyvat-offline/test-ports). Combined with the prior daily-login port, 22 historical failures are addressed across separate branches, leaving 222 not shown as resolved. The original audit snapshot below is preserved, including its pre-run candidate status; the full integration branch and live game remain unverified.

**Scope:** source-only audit at upstream `d39e7352260b8962eec408096401da895a0aa840`; wraps the saved 28 December 2026 baseline. No client, proprietary resources, real MongoDB, or on-device play was used. This is an independent documentation / test triage branch, not a change to upstream's production game logic.

## What the 244 failures actually show

| Experiment | Total | Pass | Fail | Skip | Excluded tags |
|---|---:|---:|---:|---:|---|
| Initial deliberately broad local run | 2,545 | 2,293 | 244 | 8 | integration |
| Later CI-equivalent run after daily login test port | 2,162 | 2,156 | 0 | 6 | integration,pending73 |

Both measurements are archived in [baseline-all-nonintegration.json](../baseline-all-nonintegration.json) and [ci-suite-results.json](../ci-suite-results.json). The latter does **not** imply that 244 cases were fixed.

Every one of the 47 failing classes in the first run is explicitly annotated **class-level `@Tag("pending73")`** in the pinned upstream source. Exactly 244/244 failures occurred in those classes. Combined, those 47 classes account for 392 historical tests (244 failures, 146 passes and 2 skips), not necessarily the entire pending-tag suite. Upstream [build workflow](../../../.github/workflows/build.yml) and release workflow both use `-PexcludeTags=integration,pending73`. The [7.3.0-1 changelog](../../../CHANGELOG.md#v730-1-2026-12-17) explains why: old 7.2 wire numbers and manually encoded packet paths require migration.

The saved first run contains class aggregates only, not individual assertion messages. Tag membership is not causal proof. Some failures may only be stale expected fields/opcodes; other cases may expose actual 7.3 behavior defects or missing fixture data. **Confirmed new production defects from this audit: zero** (not a claim that there are no defects). No tests were removed, disabled, or weakened by this report.

## Evidence buckets (count all 244 once)

| Bucket | Classes | Historical failures |
|---|---:|---:|
| Prior verified daily login test port (`DailyTaskLoginSyncTest`) | 1 | 9 |
| Source-reviewed, narrowly scoped test-port candidates; not yet run | 4 | 13 |
| Ambiguous opcode identity; keep pending | 1 | 3 |
| Areas overlapping upstream's early 7.3 migration warnings; inspect before any test port | 12 | 100 |
| Other unresolved cases without case-level diagnostics | 29 | 119 |
| **Total** | **47** | **244** |

The 9 resolved daily-login failures became actual passing 7.3 tests in the prior [targeted run](../targeted-tests.json). This is a genuine regression-test recovery, not a demonstrated gameplay fix. The remaining 235 historical failures have not been shown to pass here. The 100 area-risk cases include offerings, reliquary, Stygian, Miliastra-related classes, rank rewards, dungeon restart and tower team recovery; that is a prioritization of historical risks, not a finding that every such current case is broken. There were later upstream fixes in some of these areas; inspect current code and captured evidence where lawfully available.

See [classification.json](classification.json) for all 47 classes, exact counts, source paths, and buckets, and [generate_classification.py](generate_classification.py) for independent reproduction. An integration annotation in some files applies to method(s), not their entire class. It is tracked conservatively. `BeyondHallInitializationTest` and `BeyondPlayerServicesTest` reference external resource-pack audits; do not fetch unauthorized data to force those tests through.

## Small test-port candidates

These values are independently pinned to the versioned repository's `src/main/proto/*.proto` and `PacketOpcodes.java`, not copied from runtime assertion results. The source definitions themselves are not independent client captures. Keep all existing semantic assertions and class names; only update specific legacy wire expectations and enable the class after every case passes. The following 4-class patch was prepared outside the shared working tree and `git apply --check` passed. It is a *candidate*, not an executed Java result.

| Candidate | Existing 7.2 expectation | Pinned 7.3 repository schema | Historical failed / tests |
|---|---|---|---:|
| MapAreaProtocolTest | outer repeated field 12, raw `720408381001` | field 6, independently constructed `320408381001`; nested fields 1/2 unchanged | 1 / 2 |
| DecodedPacketLoggerTest | raw `#5=varint(42)` | EvtBulletDeactiveNotify.entity_id = 15; retain decoded/unknown/malformed/filter assertions | 1 / 5 |
| TeamSwitchResponseProtocolTest | opcode 8831; cur_team_id 2; signed retcode 14 | opcode 21023; cur_team_id 15; signed int32 retcode 4; retain real send boundary and negative-varint expectation | 5 / 5 |
| PushTipsSchemaTest | 8 old opcodes plus field literals | 23327, 25924, 5176, 24525, 1112, 8566, 574, 24544; field literals from all nine current PushTips/Codex proto files | 6 / 6 |

For example, team acknowledgement for team 2 must be `78 02` (15 << 3, wire type 0) and error retcode -1 must start `20`, followed by the ten-byte signed int32 varint. The tests must still fail if transport drops the first ACK or if the generated wire layout diverges. No expected literal should be replaced with a runtime value from the very code under test.

**MailProtocolTest remains pending:** 7.3 repository declarations explicitly label `ReadMailNotify = 8844` and `GetMailItemReq = 23728` as competing candidates (the mail-id-list wire shape is similar). Field declarations are different from 7.2 (GetAllMailNotify.is_collected 8; ReadMailNotify.mail_id_list 10; GetMailItemReq.mail_id_list 7; DelMailReq.mail_id_list 13). Do not treat guessed identity as verified simply by making a source-schema test green. Confirm read vs claim semantics, avoid unintended reward grants, and use a synthetic account once the legitimate game is available.

## Next steps

1. Execute the four candidate classes individually using the pinned Java 21/Gradle environment; preserve XML and failing assertions if any. If all 18 cases pass, commit the smallest test-only patches by concept and re-run the full upstream-compatible suite.
2. Run raw broad suite without integration only in a separate test/report environment. Archive JUnit XML separately; classify every failure by assertion/stack, comparing expected raw schema and production path. If a fixture depends on unauthorized game assets, mark blocked, not pass.
3. Prioritize safety and actual gameplay: offerings and reliquary consumption/reward atomicity, level reward retries and domain restart claims. Many tests in these classes assert real transactions. Do **not** bulk-replace every magic number or remove `pending73` solely to get a green build.
4. For malformed or ambiguous legacy packets, keep validation and failure semantics. Port raw fixtures from versioned schemas only when identity and semantic mapping are supported; separate production bug fixes from test-only updates.
5. Replay the ranked cases with a legitimate 7.3 client and isolated save only after offline setup is available.

No PR was submitted; all contribution work stays in an experiment branch.
