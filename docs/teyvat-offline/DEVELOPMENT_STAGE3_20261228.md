# Teyvat Offline — Stage 3 / Aşama 3 (2026-12-28)

**Source-level work completed; real gameplay pending. / Kaynak kodu çalışması doğrulandı, gerçek oyun testi bekliyor.**

Repo upstream `propanisen/Grasscutter`, v7.3.0-15, `d39e7352260b8962eec408096401da895a0aa840` GPL-3.0. Latest upstream check: identical to pinned commit, no newer 7.3 release or conflicting fix. No upstream PR opened. Main branch untouched.

## Test evidence / Test kanıtı

| Run / Koşu | Pass | Fail | Skip | Note / Not |
|---|---:|---:|---:|---|
| Core red | 29 | 13 | 0 | 42 tests, unchanged behavior except cooldown extraction; old pending73 cases deliberately included |
| Story red | 0 | 6 | 0 | Actual region callbacks tested with synthetic Lua and QuestManager |
| First combined green | 61 | 1 | 0 | Shared Lua-global fixture counters were not independent, recorded and repaired without weakening assertions |
| Isolated group red rerun | 0 | 3 | 0 | Corrected test fixture still fails on old production code |
| Isolated group green rerun | 3 | 0 | 0 | Same assertions pass on new code |
| **Full Java CI + JAR** | **2,210** | **0** | **6** | 2,216 total / 469 classes; same exclusions as upstream CI |
| **Combined Python tool tests** | **67** | **0** | **0** | 46 save/file checkpoint tests; 19 profile/diagnostic tests; 2 Story Walk report tests |

One preliminary story test fixture failed compilation because QuestManager is final; replaced with a real QuestManager and recording GameMainQuest; not counted as a runtime failure. Old exposed tests are not silently removed. 26/244 historical failed cases now addressed by verified ports, 218 still unresolved. The new tests and corrections are distinct from the earlier 2,185-pass baseline.

İlk birleşik hedefli koşudaki tek hata test düzeneğindeki Lua global sayaçlarının birbirine karışmasındandı. Sayaçlar izole edildi; önce eski kodda 3/3 hata yeniden görüldü, sonra aynı iddialarla 3/3 geçti. Başarısız deneyler saklandı. Son genel koşu CI'nin `integration,pending73` dışlamasını kullanıyor, gerçek Mongo/client kaynağı içermiyor.

## Production fixes / Üretim kaynak düzeltmeleri

| Area | Evidence | Branch |
|---|---|---|
| Quest region relog / görev bölgesi | Null/missing transient metadata and inactive triggers: 0/3 → 3/3 | [quest-region-recovery](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/community/quest-region-recovery) |
| Lua region group isolation / grup ayrımı | Wrong group and stale region entity callbacks: 0/3 → 3/3 | [region-event-isolation](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/community/region-event-isolation) |
| Investigation cooldown / bekleme yarışı | Expiry deleted a newer timestamp: 1/2 → 2/2 | [investigation-cooldown-race](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/community/investigation-cooldown-race) |
| Resin accounting / birikim | Cancelled/partial grants consumed intervals: 5/7 → 7/7 | [resin-recharge-accounting](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/community/resin-recharge-accounting) |
| Daily reward mapping / günlük kota | Zero reward mapping consumed the day: 18/19 → 19/19 | [daily-reward-mapping](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/community/daily-reward-mapping) |
| Shared HP / ortak HP | MaxHP modifier revived zero-HP entities: 1/3 → 3/3 | [combat-maxhp-zero](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/community/combat-maxhp-zero) |
| Shared energy / ortak enerji | Burstless/unresolved depot caused refill NPEs: 1/4 → 4/4 | [energy-refill-burstless](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/community/energy-refill-burstless) |

Two earlier fallback spawn reservation checks now pass 2/2: departing blocks released and still-loaded blocks retain the dead reservation. No claim of complete official respawn timing. Four additional legacy wire expectations ported, six test cases green (one new). No production behavior or protocol magic changed for these test-only ports.

## Other areas / Diğer çalışma alanları

- [Upstream review EN/TR](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/community/upstream-sync-check-20261228/docs/teyvat-offline/upstream-check): v7.3.0-15 unchanged; one open issue (Alhaitham/high FPS related; unresolved Sucrose hit). No upstream updates to merge.
- [Story readiness priorities EN/TR](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/community/quest-region-recovery/docs/teyvat-offline/STORY_READINESS_STAGE3.md): actual quest callback fixes above; full Story Walk blocked by authorized resources. Mondstadt/Liyue first; Inazuma and later regions require real coverage checks. Worktop predicate ambiguity held without guessing 7.3 semantics. Skip/force remains separately reported.
- [Legacy port evidence EN/TR](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/community/port-investigation-phlogiston-73/docs/teyvat-offline/test-ports-stage3): 1/5 red → 6/6 green (one added negative case).
- [File checkpoint plus Mongo pairing EN/TR](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/experiment/save-files-safety): 28/28 new tests, prior 18/18 rechecked; private non-overwriting file restore candidate, hash checking and exact version gate. Git ignore protects four paths. Prior real temporary MongoDB 7.0.24 roundtrip verified 2 DB/4 collections/5 documents; not repeated this stage. MongoDB 8 cloud startup blocked by sysfs. No real player saves touched.
- [Diagnostic and offline operations EN/TR](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/experiment/offline-diagnostics-v3): 12/12 synthetic tests. Bounded local structured report only, no automatic upload; no full log/save collection. Separate start/stop, backup, restore and rollback instructions; actual device not tested.
- F2P profile optional 7/7, never affects default server config automatically. Resin pricing, cap, reward multiplier, unlocks and game balance not changed by Stage 3.

## Candidate / Kurulum adayı

[community/install-candidate-stage3-20261228](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/community/install-candidate-stage3-20261228), commit **`62d678fb030e5f11e7d9eeabf2ffb57e197c4bd3`**, parent `2097a0039f31e2f6c64310bd68b6cc60242dc4d3`. 46/46 changed file blob hashes independently read back from GitHub and matched to cloud checkout. Includes earlier verified fixes, new source patches, test-only ports, F2P profile, save/file tools, story report tool and diagnostics/install/operations documents.

Build: JDK 21.0.13.1, Gradle 9.9.3. `gradle test jar -PskipHandbook=1 -PexcludeTags=integration,pending73` successful. Local source checkout JAR 128,598,736 bytes, SHA256 `2adeb010bc356fa5895712a58127ec81560977e0defd9194b33bc24c0719782d`; built from measured working tree based on preceding integration commit, not a published binary and not run with the game. No binaries, client, save or unauthorized game assets uploaded. Cloud 20 GB disk; about 17 GB free after compilation (~1.7 GB used). User PC/data/Colab unused.

## Actual game acceptance / Gerçek oyun kabul sırası

1. Confirm legitimate 7.3.0 client, exact available disk, runtime and authorized resource data. No client on cloud and no unauthorized resource acquisition.
2. Launch isolated loopback Mongo/server with conservative memory and fresh test save; verify exact backups and restore candidate before migrating any real save.
3. Natural Mondstadt story start, NPC and region triggers, leave/re-enter, relog. Progress to Liyue and Inazuma only when the prior story steps are naturally proven. Then Sumeru, Fontaine, Natlan, Nod-Krai, Snezhnaya. Do not label forced/skip as good.
4. Normal/elite/boss spawns, overlap/reservation, timer restart, animals, NPCs, gatherables, chests, puzzles, Ley Lines. Check actual rewards once, no early/duplicate spawn.
5. Natural AR, World Level, Mora, Primogems, weapon/avatar/skill ascension, daily city and reset, resin offline accrual, boss/artifact domain payout, banner pity and shop.
6. Columbina E/Q, Lunar reactions, passive and constellation effects, team change and energy/HP; verify actual client and no speculative timing changes.
7. Use diagnostic for real issues, review before sharing; no private info or save file in public repo. Only user-approved upstream PRs later.

No live playtest has occurred; not an assertion of complete story or official balance. Further source-only changes require reproducible evidence; priority is tomorrow's actual installation and measured gameplay.
