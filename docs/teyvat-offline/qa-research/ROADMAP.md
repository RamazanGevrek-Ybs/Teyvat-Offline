# Teyvat Offline — Otonom Ar-Ge / Autonomous R&D roadmap

**2026-12-29 15:05 TRT:** The canonical priority document is now [GAME_LOOP_ROADMAP.md](GAME_LOOP_ROADMAP.md). Seven phases, with Phase 1 natural story progression first; P0 critical defects may interrupt any phase. Existing QA TODO below remains preserved as a supporting register. Time budget ~60% story/Story Walk, 25% gameplay bugs, 15% automation.

**Program:** 29 Dec 2026 – mid-Jan 2027 (target review 15 Jan). This is an engineering target, not a promise of complete story coverage. Baseline pinned: `7e7c2f4e77f041f3d554a6ede55d79d0f0b01488` / client 7.3.0. Working research branch: `research/automated-game-qa-20261229`. Main is untouched. User explicitly authorized project-only local testing; original saves/7.3.0 client immutable, separate QA instances only.

## Current checkpoint / Güncel checkpoint
- Confirmed real client: drowning and falling death ended loading and revived at a statue. Actual request/scene handshake took ~3 and ~2 seconds. Combat death deferred (no enemy encountered), normal teleport after revival, save after reconnect, dungeon and Chronicle client acceptance pending.
- Targeted 33/33 Java candidate tests passed; 5 prior targeted failures reproduced. Earlier stage-4: 2,224 Java green, 6 skipped, 74 Python green; not a proof of complete gameplay. 218 historical protocol-debt cases remain unverified, not necessarily gameplay defects.
- Test restore 815 docs/0 failed into separate namespace; original Columbina archive preserved. No changes to the live instance in this research session.
- Research-only oracle demo: 14/14 synthetic verdict cases matched expectation, **not** real game, protocol, or automated client coverage. See `oracle-demo.mjs` and `oracle-demo-result.json`.
- Research completed and verified: see README.md, Story Walk/headless, vision and cloud files. Prototype branches are separate.

## Prioritized TODO / Öncelikli işler

| ID | Priority | Work / İş | Current evidence and next gate / Durum |
|---|---|---|---|
| QA-00 | P0 | Research feasibility + prevent false success / fizibilite ve sahte PASS önleme | RESEARCH COMPLETE: bilingual findings and evidence index verified; 14/14 synthetic verdict demo; no gameplay automation yet. |
| QA-01 | P0 | Safe fixture isolation, reproducible restore / güvenli test kaydı | 19/19 synthetic guard tests passed; source audit found destination drop risk. Actual Mongo restore not run (tools absent). Next: disposable fixture round-trip, data/index/semantic invariants, graceful-save barrier, no production connection. |
| QA-02 | P0 | Observable loading/revival oracle / yükleme-ölüm izleği | two live cases proven; standalone parser prototype 29/29 actual cloud Node PASS (see checkpoint). Filtered live excerpts correctly INCOMPLETE; full trace, independent session correlation and client/persistence pending. Never infer visible gameplay from server LOADED. |
| QA-03 | P0 | Story Walk accounting / gerçek ilerleme-simülasyon-atlama ayrımı | Prototype read-only journal auditor 19/19 Python tests; separates done/simulated, forced/unplayable/seeded, waiting, inconsistencies. Real Story Walk and action-level provenance pending. No force-completion as PASS. |
| QA-04 | P0 | Known loading/quest progression blockers / kritik ilerleme hataları | current baseline source only; reproduce before modifying; deferred actual combat/teleport tests grouped into one future live batch. |
| QA-05 | P1 | Protocol integration harness / protokol test katmanı | use pinned known handlers/schema, no guessed opcodes, start in-process then loopback on synthetic DB only. Missing mappings blocked; real rendering not covered. |
| QA-06 | P1 | Client telemetry + limited visual pilot / gözlem ve gerçek istemci | safe read-only telemetry, synthetic visual-state prototype 9/9 tests and two 65/65 synthetic sets; actual benign window/focus/capture still pending, no screenshot of unrelated windows; project-only authorized local use, defer while studying. |
| QA-07 | P1 | Quest regression library / görev ve dünya olayları | begin with single small mechanics fixtures: dialogue triggers, signed vars, inventory, interact, spawn/kill; actual client evidence separately. |
| GAME-01 | P1 | Daily commissions and spawn | reproduce idempotency, reset and save behavior; no guessed resource contents. Test distinct day and restart. |
| GAME-02 | P1 | Combat and Lunar reactions | pin data/version; equations and ledger tests where authorized; visual damage, timings and reactions need client validation. |
| GAME-03 | P2 | Gacha/normal account/economy | existing Chronicle candidate red→green; actual target-category and fate/persistence pending. Clean account configuration separate; no real-world purchases. |
| QA-08 | P2 | Checkpoint/replay and story route | repeat same fixture/manifest, normalized semantic events; only genuine actions in test phase, explicit reset/setup labels. |
| PERF-01 | P3 | 8 GB laptop and offline launch | measure CPU/RSS/VRAM and latency on approved short batch; no background heavy processes; record network boundaries and no update. |
| QA-09 | P4 | adaptive visual/AI route fallback | start scripted/closed-loop; no continuous large model; unknown UI/route aborts and queues human review. |

P0 = progress blockers; P1 = core gameplay and story; P2 = world and economy; P3 = resources/usability; P4 = longer-term. Priority does not imply existence of a confirmed bug. Each task gets status OPEN / REPRODUCED / FIX_CANDIDATE / SERVER_VERIFIED / CLIENT_VERIFIED / BLOCKED / DEFERRED. Partial passes remain partial; do not upgrade comparable tests to coverage of the game.

## Session contract / Her oturum
1. Read this roadmap and latest checkpoint + user changes. Check existing branch heads; do not duplicate completed work. Select highest viable P0; record blockers and proceed to another independently useful task.
2. Create small experimental branch from pinned stable candidate, no edits to main, no real save/unauthorized game resources. Baseline behavior and state manifest first; record red/green if reproducible.
3. Run focused regressions, test controls and old/new comparison. Compile integrated candidate against exact base, full suite if feasible. Never weaken historical tests simply to pass. Record command, versions, timings, failures and skips.
4. Commit and verify readback. A coherent stable candidate may combine independently verified fixes, but differentiate source/server/client gates. No automatic deployment to normal-play profile, client updates or save migration. Isolated project QA deployment is explicitly authorized. Upstream contribution prepared separately; do not submit PR/contact developer absent explicit approval.
5. Update this roadmap and append a dated development checkpoint with exact commit, fixture hash (synthetic or private manifest only), evidence class, next priority and pending client batch. Summaries spoiler-free. If run interrupted, checkpoint first; another session resumes from GitHub.

## Resource/Safety / Kaynak ve güvenlik

Cloud or local PC as appropriate; user explicitly authorizes project-only terminal, ordinary GUI input, local server/test DB and longer tests. Do not touch other files or accounts, consume paid/Colab, make irreversible changes, or interfere with study. Avoid large downloads. No paid API or GPU, no Colab. No game-client download in cloud. Don't test on the user's active desktop while studying or silently deploy. No official servers, security bypass, unlicensed resources, private saves or packet payload uploads. Save/test DB separate from original, no natural-play account mutation. CPU/RAM/disk usage bounded. If one option fails, use small source/test fixtures, not repeated hefty downloads.

## Acceptance / Kabul

At minimum: known real loading hang reproduced in baseline and fixed candidate evidence, separate repeat of combat/fall/drowning, normal teleport and reconnect, no loss of avatar/quest/inventory. Report server tests and client tests separately. Story coverage reports per mechanic, unsupported/skip counts, never simply percentage of story complete. Goal is stable normal progression by mid-January, not every quest guaranteed. Future test runs must wait for genuine inputs and independent visible result; forced quest finish cannot count. Client checks targeted to Story Walk limitations and actual acceptance, batched when convenient, spoiler-free.

## Reporting / Rapor

Public GitHub: technical IDs, redacted structural traces, synthetic fixtures, code and evidence only. Private raw screenshot/quest dialogue never shown to owner unless explicitly requested; do not publish protected assets, dialogue or private logs. Final user summaries Turkish, brief, English technical docs for upstream. Record exactly what ran, what did not, and next actionable step.