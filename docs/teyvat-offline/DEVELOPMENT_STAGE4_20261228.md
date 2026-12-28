# Stage 4 story development report / Aşama 4 hikâye geliştirme raporu

**Scope: source-only; live client and full Story Walk not run. / Kapsam kaynak kodu; tam Story Walk ve gerçek istemci testi yapılmadı.**

## Baseline and final walk / Başlangıç ve son yürüyüş

| Metric / Ölçüm | Baseline | Final |
|---|---|---|
| Full resource-backed Story Walk | BLOCKED | BLOCKED |
| Runs actually executed | 0 | 0 |
| Total steps, natural/automatic completion | Not measured / Ölçülmedi | Not measured / Ölçülmedi |
| Skipped/forced/stuck steps | Not measured / Ölçülmedi | Not measured / Ölçülmedi |
| Last chapter, Adventure Rank | Not measured / Ölçülmedi | Not measured / Ölçülmedi |
| Actual client playtest | NOT_TESTED | NOT_TESTED |

Reason: public resource-pack source metadata and license labels do not establish rights in underlying proprietary game data or leaked scripts. Official project resource source recorded, no package downloaded; no game client or unauthorized resource acquired. [Environment and license EN](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/docs/story-walk-environment-v4/docs/teyvat-offline/STORY_WALK_ENVIRONMENT_EN.md) / [TR](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/docs/story-walk-environment-v4/docs/teyvat-offline/STORY_WALK_ENVIRONMENT_TR.md). The project docs do not record the exact historical resource revision of the earlier Story Walk. Driver 5.7.0/Morphia 2.5.3 support MongoDB 7/8 in publisher documentation; MongoDB 7.0.24 passed earlier separate backup tests only, 8 startup was blocked by missing cloud sysfs. No real game DB test claimed.

## Four source fixes / Dört kaynak düzeltmesi

| Mechanism | Old → new | Independent branch |
|---|---:|---|
| Signed quest variable accept / negatif görev değişkeni | 0/3 → 3/3 | [story-signed-vars](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/community/story-signed-vars) |
| Live finish variable and saved recheck / güncel bitiş ve kayıtlı değişken kontrolü | 0/4 → 4/4 | [story-live-vars](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/community/story-live-vars) |
| Global quest variable save request / global görev değişkeni kaydetme isteği | 1/4 → 4/4 | [stage4-questglobal-save](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/experiment/stage4-questglobal-save) |
| Inventory acceptance changes and current amount / envanter görevi kabulü | 0/3 → 3/3 | [story-inventory-accept](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/community/story-inventory-accept) |

These are real code-path regression tests, not actual quest completions. Negative values no longer confuse missing-state sentinel; variable conditions read current state and replay saved values on start/relogin without inventing failure events; global authored quest/talk actions request player persistence before publish; inventory conditions are dispatched on relevant quantity change and reevaluated instead of sticking. Async save request is not crash-atomic persistence. No known quest ID was promoted without authorized data.

## Regional progress and Nod-Krai / Bölgesel ilerleme ve Nod-Krai

[Regional evidence board EN/TR](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/community/region-story-evidence-20261228/docs/teyvat-offline/regional-evidence): 8 regions, 24 archon/story/world panels, 71 documented evidence items (not quest totals or completion percentages). Upstream reported client verification and automated/forced/skipped evidence explicitly separate from our synthetic tests. Fork's own gameplay/full walk remains NOT_TESTED/BLOCKED for every region. The four new common fixes have separate AUTOMATED_VERIFIED scope, no regional client status upgrade.

[Nod-Krai source evidence EN/TR](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/community/nod-krai-story-evidence/docs/teyvat-offline): old developer notes stop at 602731, newer 7.3 summary reports VI–X server traversal with **16 skipped**; the newer report does not prove actual client completion, and live notes only reach 602703/602704. Schema contains client quest-var ops/seq but handler does not process them. No speculative ops, forced skip, or variable values added. Actual required behavior remains BLOCKED pending real client/authorized data; detailed packet logging and quest reproduction plan provided.

## Regression evidence / Regresyon kanıtı

- First red: 1 passed / 13 failed of 14.
- First combined green: 23/25, two inventory fixture assertions failed because fixture used NONE (unregistered opcode 0). Replaced with valid Adventure Rank gate. Corrected red 0/3; corrected green 3/3; final targeted 25/25.
- **Full Java test+jar: 2,224 pass, zero failure, six skipped (2,230 total), 473 classes.** CI tags integration and pending73 excluded; not gameplay.
- **Python 74/74:** 46 save tools, 19 F2P+diagnostic, 2 Story Walk report, 7 board validator.
- JDK 21.0.13.1 and Gradle 9.9.3 official archives matched pinned SHA256. Cloud now showed 63G capacity, ~59G free, ~1.7G used, 9.7GiB RAM. Locally built JAR 128,599,971 bytes SHA256 `c29163bb92e9ad7dd238c29b88670044e52edd25ed70984a20f2ec22fdc2ffe9` (working tree based on stage3 parent, not uploaded or launched with game).
- No user computer/internet/Colab/paid compute/client/resources. Stage3 and main unchanged. No upstream PR.

## Candidate / Aday

[community/story-candidate-stage4-20261228](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/community/story-candidate-stage4-20261228), commit **`e55c9509305496423c4fd40478ddc8929515aaab`**. Parent stage3 `62d678fb030e5f11e7d9eeabf2ffb57e197c4bd3`; 30 changed source/test/doc blobs matched GitHub readback. Migration, save, F2P and diagnostics from stage3 preserved. This is the new optional test candidate; Stage3 is the clean rollback point.

## Next prioritized work / Sıradaki öncelik

1. P0: Confirm exact legitimate 7.3.0 client and authorized resource provenance. If unavailable, keep full walk BLOCKED; don't force.
2. P0: isolated new launcher/server/Mongo test DB and verify safe backup before any real save; run documented Story Walk only if the authorization gate passes. Snapshot names unique; no overwrite.
3. P0: natural Mondstadt prologue → Liyue → Inazuma real client playtest, replicate stuck objectives with exact quest/scene IDs, use bounded local diagnostics, no private upload. Check inventory prerequisites, dialogue, trigger/relog, quest vars, rewards.
4. P1: later acts Sumeru, Fontaine, Natlan, Nod-Krai, Snezhnaya as validated prerequisites permit. Nod-Krai 602731 inspect actual 7.3 packets/seq without guess; if no evidence, keep blocked.
5. P1: incomplete source schema issue remains held, including worktop predicate and client quest-variable sequence semantics. No broad fixes based on assumptions.
6. Compare actual observed before/after progression on Stage3 and Stage4 in isolated test copies; no story percentages until complete denominator and same resources. Review independent fixes for a possible upstream PR only when user explicitly approves.
