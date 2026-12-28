# Next regional playtest and gated story diagnostics

Prepared for the next authorized session. **No game or full Story Walk was launched by this board.** Start from the Stage3 candidate and preserve the original session and saves. If lawful, version-compatible local client/runtime/scene data cannot be verified, stop and record BLOCKED; do not bypass service controls or hunt for leaked scripts.

## Preconditions

- User explicitly authorizes operations on the target device later; today only source/doc fixtures. Client must be a legitimately acquired 7.3.0 installation. Verify source SHA, local server artifact SHA, resource availability and rights, Java/MongoDB versions/ports and loopback configuration using [Stage3 offline guide](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/62d678fb030e5f11e7d9eeabf2ffb57e197c4bd3/docs/teyvat-offline/OFFLINE_OPERATIONS_EN.md). No automatic updater.
- Use a new isolated campaign/test database and restore-test backup, not an existing real save. Do not reuse shared MongoDB. Save/logout and cleanly stop writers before any verification backup.
- Record initial regional settings, F2P profile choice, actual IDs visible in game or legitimate sanitized server logs, local memory/thermal stability. Do not publish raw logs, config, resources, IDs of accounts or save files.
- Never promote a scripted skip, seed, forced completion, GM or teleport workaround as natural quest success. Keep any such reproduction separate and explicitly classified. No region is marked complete merely because the next chapter opens.

## Prioritized natural client play

| Priority | Region | Scenario | Pass condition / stop rule |
|---|---|---|---|
| P0 | Mondstadt | New-account Prologue I–III, seal lights and battle, re-enter/relog, Dvalin story fight | Normal quest transitions, correct reward once, seal lights recover naturally, enemy count and timer correct. If light loss/timer/climbing bug repeats, record exact scene/group and expected behavior; bow workaround separate, weekly fight distinct. |
| P0 | Liyue | Natural Chapter I Acts I–III, silk-flower talk, Jade Chamber/Golden House, Turning Point siege, goodbye | Story progression once, normal scene transition and next quest; compare on relog. Record body visual discrepancy separately without deleting items or editing client. |
| P0 | Inazuma | Reach normal AR/quest prerequisites; Act I → free Ayaka and Yoimiya Story Quests → Act II/III | No Story Key spent for required free chapters; ordinary Key-required quest remains locked until legitimate unlock. Correct single dialogue/init on relog; fight/scene phases and reward once. |
| P1 | Sumeru | Act I–V chosen if naturally reached; Caribert and Inversion of Genesis only when authorized data available | Reproduce normal transition, compare deadlock/merchant talk IDs from board. If Caribert missing scene/group script appears, classify BLOCKED or SKIPPED (if server auto-skips), not PASS. |
| P1 | Fontaine | First Statue/dive unlock; Act I deadlocks and Act II 400223 when reachable | Hidden 74668 starts from legitimate statue unlock and resolves as expected; repeat after relog without force. Missing rooms/groups remains BLOCKED. |
| P2 | Natlan | Natural chapter transition, Tribal Chronicle acts, Phlogiston at authorized unlocked waypoint/statue | Verify no fill at locked/non-Natlan points and correct fill after a valid unlock; no synthetic result relabeled as player success. Document script gaps. |
| P2 | Nod-Krai | Prelude→Act V, then VI if natural; compare 602703/602704 and 602731 only if reached | Quest talk/scene entrance/variables follow client events; report skip or unresolved stop separately. No seeded later act counts as story completion. |
| P2 | Snezhnaya | Act I start, retry branch and Paimon step 701104; later acts only through lawful supported data | Retry follows actual failures, not automatic skip. 701104 missing script stays SKIPPED/BLOCKED if encountered. Preserve cold gauge/relog and legitimate rewards as separate world-system checks. |

Separate World Quest checks: use the named subset already reported upstream as a control, then selected naturally offered quests in each region; don't infer all from one. For chests, recording, puzzles and cold/water mechanics, record world-system tests as such. Existing [general gameplay checklist](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/62d678fb030e5f11e7d9eeabf2ffb57e197c4bd3/docs/teyvat-offline/PLAYTEST_TR.md) adds duplicate spawn, commissioning, resin, wishes and save/reload tests.

## Gated server-side diagnosis (separate from real play)

Only on fully isolated **disposable MongoDB** with explicitly lawful, compatible resources. Read the pinned [StoryWalkTest](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/src/test/java/emu/grasscutter/game/quest/StoryWalkTest.java), [StoryWalkFromChapterTest](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/src/test/java/emu/grasscutter/game/quest/StoryWalkFromChapterTest.java) and [UnplayableQuestsExportTest](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/src/test/java/emu/grasscutter/game/quest/UnplayableQuestsExportTest.java) before use. Walk tests change database collection names and create/drop a randomly named test DB; verify **both** connection URIs address only your intended local disposable MongoDB before executing. Never point these at a real save or blindly execute them on the user's device.

From a clean authorized checkout, the source-only suite can run as usual (no client/resources necessary):

```sh
bash gradlew test -PskipHandbook=1 -PexcludeTags=integration,pending73
PYTHONDONTWRITEBYTECODE=1 python3 -m unittest discover -s tools/tests -p test_storywalk_md.py -v
```

**Optional later integration, not run here:** only after the gate above is met. Avoid parallel test instances on the same DB, preserve reports from each run separately. Integration tests must not be excluded by the integration tag, and these opt-in environment flags are required:

```sh
GRASSCUTTER_UNPLAYABLE_EXPORT=1 bash gradlew test -PskipHandbook=1 \
  --tests '*UnplayableQuestsExportTest'
# build/unplayable-quests.json

GRASSCUTTER_STORY_TEST=1 bash gradlew test -PskipHandbook=1 \
  --tests '*StoryWalkTest'
# build/story-walk.txt

# A fresh server-side journal / snapshot; choose a new private unique test name.
GRASSCUTTER_STORY_FROM=prologue GRASSCUTTER_STORY_SAVE=stage4-walk-01 \
  bash gradlew test -PskipHandbook=1 --tests '*StoryWalkFromChapterTest'
# build/story-walk-from.txt and build/story-walk-from.json

# Use the Stage3 candidate's corrected reporting script only with matching local outputs.
python3 tools/storywalk-md.py resources build/story-walk-from.json \
  build/unplayable-quests.json build/lists
```

Do not use a chapter seed to simulate natural progression: the source supports numeric chapter seeding that marks earlier quests finished and raises AR, and can leave prerequisites absent. Any seed is FORCED (assisted) in the evidence board. A *real* snapshot from a prologue walk can be resumed for narrow automatic diagnostics only, and still does not certify past steps as client play. Choose a different output name to preserve the prior snapshot, and record origin/forced/skipped counts. Export data may contain copyrighted game descriptions or proprietary data; review and keep private, do not upload raw exported resource data.

The corrected Stage3 `storywalk-md.py` distinguishes done vs forced/skipped/seeded/unknown/unrecorded. Read the journal and raw assertions, not merely Gradle PASS: StoryWalkTest's assertion primarily guarantees the prologue can finish, not full route or visual correctness. Missing scripts remain blockers. Do not send wiki updates or public PRs automatically.

## Minimal journal

Use a *new* private record per observation with actual build/client version, region, category, observed IDs plus ID type (omit unknown), event, expected/observed, prior and final quest state, natural/assisted/skip flags, relog/teleport context, repeat count and timestamp. Keep only sanitized non-identifying evidence. The existing [local diagnostic CLI](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/62d678fb030e5f11e7d9eeabf2ffb57e197c4bd3/tools/teyvat-diagnostic.py) can make a small explicit event/outcome report, without uploading. See its docs for accepted fields. For this board use the seven statuses; never turn one upstream/automatic result into our CLIENT_VERIFIED. On a new client report, record a new versioned board revision and explicit provenance instead of editing away the baseline.

Validate and regenerate the existing board (standard library, no network):
```sh
python3 validate_board.py REGIONAL_PROGRESS.json
PYTHONDONTWRITEBYTECODE=1 python3 -m unittest -v test_validate_board.py
python3 render_board.py
```
