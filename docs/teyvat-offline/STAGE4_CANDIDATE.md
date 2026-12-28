# Stage 4 story candidate / Aşama 4 hikâye adayı

Base: verified Stage 3 installation candidate `62d678fb030e5f11e7d9eeabf2ffb57e197c4bd3` (Grasscutter 7.3.0-15). The stage 3 branch and upstream main remain unchanged. All prior tools, optional F2P profile and installation documentation are retained.

Aşama 3 kurulum adayı temel alınmıştır; geri dönüş dalı korunur. Önceki isteğe bağlı hilesiz profil, yerel teşhis ve kayıt araçları aynen duruyor.

## Results / Sonuçlar

- **Full Story Walk baseline and after: BLOCKED, not run**. Required game resources have unresolved acquisition/use permission; no pack/client downloaded. No stage, skipped/forced count or Adventure Rank measurement invented.
- **Four common quest-engine fixes** validated on synthetic execution through real code. Targeted red: 1/14 passed, 13 failed. Initial combined green had two fixture errors (NONE is not registered); corrected fixture still failed 0/3 on old code and passed 3/3 after the fix. Final targeted 25/25 passed.
- **Full CI and jar:** 2,224 passed, zero failures, six skipped (2,230 tests), integration and pending73 excluded as in upstream CI. **74/74 Python** including regional board.
- No client playtest, no real game saves, no unauthorized resources or bins uploaded. Local JAR compiled from measured source checkout based on stage 3; not a published verified game package.

## Find the evidence / Kanıtlar

- [Stage4 exact test counts and full-walk gate](STAGE4_TESTS.json)
- [Regional board English](regional-evidence/REGIONAL_PROGRESS_EN.md) / [Türkçe](regional-evidence/REGIONAL_PROGRESS_TR.md) / [JSON](regional-evidence/REGIONAL_PROGRESS.json)
- [New common engine fixes EN/TR](regional-evidence/COMMON_ENGINE_STATUS.md)
- [Nod-Krai 602731 English](NOD_KRAI_STORY_AUDIT_EN.md) / [Türkçe](NOD_KRAI_STORY_AUDIT_TR.md)
- [Story Walk environment English](STORY_WALK_ENVIRONMENT_EN.md) / [Türkçe](STORY_WALK_ENVIRONMENT_TR.md)
- [Real playtest priorities](regional-evidence/PLAYTEST_NEXT_TR.md) / [English](regional-evidence/PLAYTEST_NEXT_EN.md)
- [Prior setup and deployment plan](STAGE3_CANDIDATE.md)

Reproduce source-only tests: `bash gradlew test jar -PskipHandbook=1 -PexcludeTags=integration,pending73`; the Story Walk remains a separate gated run requiring authorized assets and isolated MongoDB. For any actual quest, record the precise ID, natural step, expected behavior and client/server evidence. Do not credit forced/skipped progress as playable story.
