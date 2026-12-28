# 7.3 investigation reward routing and Natlan replenishment regressions

This branch derives directly from upstream `d39e7352260b8962eec408096401da895a0aa840`. Only two Java test classes are changed; all production game code, packet handlers, save state and resources remain unchanged. These fixes migrate stale test wire fixtures, not game behavior.

## Measured red/green evidence

Cloud Java runs dated 28 December 2026, actual JUnit-derived evidence:

| Class | Before (7.2 expectations) | After (7.3 source schema) |
|---|---:|---:|
| InvestigationTargetRewardRoutingTest | 0/3 PASS, 3 FAIL | 4/4 PASS |
| PhlogistonTransPointReplenishTest | 1/2 PASS, 1 FAIL | 2/2 PASS |
| **Total** | **1/5 PASS, 4 FAIL** | **6/6 PASS** |

The extra green case is a new stale 7.2-field rejection regression. RED errors were the missing reply for all three old investigation route packets and decoded point ID 0 instead of 42 for the old waypoint fixture. [Exact RED evidence](RED_RESULTS.json) and [GREEN per-case JUnit summary](GREEN_RESULTS.json) preserve assertions and source hashes. GREEN ran in a combined stage-3 cloud checkout with other experimental changes; each of the published two files matches the compiled test file byte-for-byte. That combined run had 62 cases, 61 passes, 1 unrelated story fixture failure. These two classes themselves had no failures, errors or skips. No claim of a branch-only or whole-suite pass is made based on this run.

## Investigation target and chapter route

The checked-in 7.3 `PacketOpcodes.java` and manual request handlers explicitly define these current routes:

| Route | Old fixture → current literal opcode | Old payload field → current field | Current reply opcode |
|---|---|---|---:|
| Investigation target | 29063 → 3038 | 15 → 2 | 3362 |
| Investigation chapter | 9056 → 20195 | 3 → 13 | 7075 |

Synthetic objective IDs 60001/60002 use independently derived raw bytes `10e1d403` and `10e2d403`; chapter 6 uses `6806`. Tests retain the real packet router, exact reply count and ID, and failure without a player. The added test sends the old 7.2 field with each real 7.3 opcode and checks the reply reports zero ID and nonzero failure, not an invented reward claim. It does not pretend to prove successful reward transactions from an actual game client or persistent account.

## Phlogiston waypoint

Current pinned `EnterTransPointRegionNotify.proto` declares point_id field 1, scene_id field 14. Old raw `182a2003` (fields 3/4) becomes independent synthetic bytes `082a7003` (fields 1/14). Original test for actual synthetic fixture behavior is unchanged: locked waypoint does not replenish, unlocked outside-region waypoint does not replenish, unlocked Natlan waypoint/statue fills to 100, and force-locked waypoint does not refill.

No assertions were dropped or weakened, and no packet fields are derived from the tested handler's output merely to make a test pass. The source definitions are not independent 7.3 client captures; live gameplay verification remains pending.

## Reproduction

Pinned Java 21/Gradle build, authorized cloud environment, no extra game assets:

```bash
# From original upstream checkout (deliberately includes pending73):
bash gradlew test -PskipHandbook=1 -PexcludeTags=integration \
  --tests '*InvestigationTargetRewardRoutingTest' \
  --tests '*PhlogistonTransPointReplenishTest'

# From this test-only branch:
bash gradlew test -PskipHandbook=1 -PexcludeTags=integration,pending73 \
  --tests '*InvestigationTargetRewardRoutingTest' \
  --tests '*PhlogistonTransPointReplenishTest'
```

Inspect JUnit XML rather than interpreting Gradle build exit alone. Candidate branch should subsequently receive full CI-equivalent verification; no PR submitted.

Of the [historical 244-case debt](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/community/legacy-test-debt-audit/docs/teyvat-offline/test-debt), 9 daily login + 13 four-protocol + 4 investigation/phlogiston historical failures have now been addressed through independent tested ports: **26**. The remaining **218** are not shown resolved. The new stale-field case increases coverage but is not counted among the 244 historical failures.
