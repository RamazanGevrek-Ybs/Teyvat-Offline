# Session checkpoint 2026-12-29 / Oturum kaydı
**Research branch:** `research/automated-game-qa-20261229`, original server candidate pinned `7e7c2f4e77f041f3d554a6ede55d79d0f0b01488`. Real client remains 7.3.0. No local PC control, no deployment, no game/save mutation. No game download or Colab use. Cloud 20 GB disk (19 GB avail), 9.7 GiB RAM (9.2 GiB available at independent assessment), Python 3.12.16, Node v24.24.0.

## Research / Araştırma
Read complete bilingual reports from research directory and [ROADMAP](ROADMAP.md). Main decision: hybrid, no verified turnkey full 7.3.0 headless client, no promise of complete unattended story. Use existing in-process Story Walk for strictly labeled simulation and actual client sparingly, controlled read-only telemetry, isolated QA. Prior actual manual result remains two PASS (drowning, fall); combat death deferred, teleport/reconnect and Chronicle client pending.

## First engineering prototypes / İlk çalışan küçük araçlar

| ID | Branch and pinned checkpoint | Actual evidence | Limit |
|---|---|---|---|
| QA-00 verdict demo | [research branch](oracle-demo.mjs) | 14/14 hosted JS synthetic cases | synthetic classifier only |
| QA-02 revival trace parser | [a387ca7](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/a387ca7fce9c932ee0658285cf92e2fa7edfc1c7/tools/qa/revival-trace) | 29/29 hosted V8 and independently 29/29 actual Node 24 on cloud; CLI filtered input exit 2 expected | two sanitized previous live excerpts measured 3s and 2s, repeated Done pairs; init lines not in excerpt -> INCOMPLETE_EVIDENCE, not a new complete handshake certificate. No UI or save proof. |
| QA-03 Story Walk journal auditor | [c0a754c](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/c0a754cfbc6e6a3bda5e366c707183fec4dc46f3/tools/qa/story-journal-audit) | 19/19 Python tests, positive CLI 0, missing-report CLI 2, 10/10 GitHub readback | synthetic fixture in actual source journal format; only simulation provenance, no real Story Walk. Companion report binding unverified. |
| QA-06 visual dry run | [a3a769c](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/a3a769c9251c24de8d6e566ea2f655879e6058cd/qa/visual_dry_run) | 9/9 unit checks; two 65/65 artificial sets, 26/26 negative/ambiguous/focus/stale rejected per set; 0.531–0.546ms median, 0.838–0.886ms p95, 12.125MiB peak process | 80×50 generated synthetic frames only, shared template family; no actual game/X11 capture or controls verified. |
| QA-01 fixture safety | [11b59e3](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/11b59e392868cb4e9d542c5a8ae56e3ad38a67e8/docs/teyvat-offline/qa-research/QA_01_FIXTURE_SAFETY.md) | 19/19 Python synthetic guard tests, 0.180s; 4/4 readback | read-only PREFLIGHT_ONLY, no real Mongo binary/tools in cloud; no DB/restore executed. Detects non-QA endpoint/path/archive/hash/version and existing port risks. Existing snapshot destination drop risk source-confirmed, no fix to live server. |

Prototype branches are additive utilities not game fixes, and are not merged to main or installed. Do not add counts across different tests as game success metrics. Live original client/save unaffected. Source and test artifacts verified at each explicit commit.

## Next session / Sonraki oturum
1. QA-01: guard prototype verified, then disposable Mongo round-trip/index/state checksum without targeting any existing save. Source snapshot overwrite guard should be proven, not asserted.
2. QA-02: verify trace parser on complete authorized log fixture, bind observed run identity and timing, distinguish no traffic because no input from actual timeout. Use prior client reports only as previous evidence; no new local access.
3. QA-03: attach a signed/hash-bound run manifest to actual journal/text, add new strict provenance categories in the test runner and regression for no forced PASS. Cloud JDK/Gradle dependency startup may be unavailable; if build blocked, preserve verified pure tools and work on another independent source defect. No leaked game resources.
4. QA-06: harmless test window capture/focus/no-input safety, eventually approved real-client input batch. No actual local PC control until explicit request. Do not install heavy vision or model dependency.
5. Assemble additive QA-tool candidate after independent tests; keep gameplay server stable candidate separate. Return to P0 bug fixes once instrumentation useful. No release to live game until explicit test approval.

## Program
User authorized independent development through approximately mid-January 2027; planned recurring sessions, existing roadmap as single source of truth. Keep public summaries spoiler-free; no dialogue or raw game assets/saves. Each session starts by reviewing this checkpoint, roadmap and newest instructions, then choosing highest viable priority.
