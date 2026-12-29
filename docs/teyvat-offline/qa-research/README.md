# Automated gameplay QA — research index / Araştırma özeti
29 Dec 2026 | 7.3.0 pinned baseline, no new gameplay runs. User subsequently authorized incremental prototypes and code development; this branch stores research, roadmap and evidence, not a deployed candidate.

## Findings / Bulgular

- **No verified turnkey 7.3.0 headless or full automatic story client found.** 9 Genshin automation tools, general CV/OCR/X11 tooling, 6 protocol/server candidates and multilingual searches are documented in the two technical reports. Existing projects are technical examples, not guaranteed compatibility; do not install or import unlicensed content.
- Story Walk's success can be simulated: in-process TestPlayers, preset loaded state, no-op outgoing packets, direct triggers, simulated combat/inventory/variables and explicit forced/skip paths. Improve accountability first: classify each step as genuine handler execution, simulation, forced, skipped, unsupported or live verified. Current headline success does not establish real 7.3.0 playability.
- A verified message name/schema alone is not proof of handling: the quest variable request handler acknowledges without implementing the mutation. Unmapped response IDs remain unverified even after real revival success. No inferred packet numbers.
- Best architecture: hybrid server tests + audited strict Story Walk + narrow loopback protocol tests + read-only telemetry assisted real-client automation. The genuine client is mandatory for visual/audio/animation/input and engine-specific bugs. Server get-methods may mutate data; telemetry must not. Actual raw game evidence stays private and spoiler-free reporting uses IDs.
- For Linux Mint X11, investigate low-overhead Python capture/OpenCV, OCR only on relevant states, ordinary authorized foreground inputs and focus protection. No full-time local AI, no anti-cheat bypass, no official servers. Aim for extra runner <=250 MiB RSS and 1–3 fps, not measured yet. Existing RAM pressure makes one server/game maximum essential.
- Cloud CPU and free public standard GitHub Actions are candidates for source tests, not a substitute for graphics. No game download in cloud, no Colab, no charges. User's PC is also an option in principle; separate consent for control/long sessions or large downloads is still required.
- **Small hosted pure JS verdict experiment:** 14/14 synthetic test outcomes matched, including false-PASS controls; no new real client/server tests performed. Actual prior manual drowning/fall PASS are separately recorded, not part of these synthetic scores.

## Deliverables / Teslimatlar

| File | Content |
|---|---|
| [STORY_WALK_AND_HEADLESS.md](STORY_WALK_AND_HEADLESS.md) | Pinned source audit, protocol capabilities, external projects, constraints and licenses |
| [REAL_CLIENT_AUTOMATION.md](REAL_CLIENT_AUTOMATION.md) | Multilingual tools inventory, Linux imaging/inputs, navigation, replay, acceptance |
| [CLOUD_AND_RESOURCES.md](CLOUD_AND_RESOURCES.md) | Cloud/Terms and hardware/resource feasibility |
| [HYBRID_ARCHITECTURE.md](HYBRID_ARCHITECTURE.md) | A–F comparison, telemetry, risk, save/replay, evidence schema, staged gates |
| [ROADMAP.md](ROADMAP.md) | P0–P4 TODO, session procedure and guardrails |
| [oracle-demo.mjs](oracle-demo.mjs), [oracle-demo-result.json](oracle-demo-result.json) | Executed synthetic classification experiment |

Evidence terminology reconciled: architecture L0 includes unit/in-process/Story Walk with explicit simulation label, L1 is genuine loopback protocol; actual client is L2. Story/headless report further divides handler contracts vs real transport; its more granular labels are retained and must not be equated to a real-client pass. This is an index, no new model of guaranteed accuracy. Raw event correlation and durable save proof remain implementation targets.

## Next / Sonraki
1. QA-02 standalone trace parser and negative controls, on a distinct experiment branch.
2. QA-06 harmless synthetic visual-state detection prototype; GUI input to real game only with permission.
3. QA-01 fixture isolation and restore validation, QA-03 strict Story Walk accounting.
4. Integrate only verified changes, repeat targeted and full suite where possible, then a small batched genuine client acceptance session. Keep pending combat death, normal waypoint, reconnect, story milestones and Chronicle explicit.
5. Continue autonomous development sessions through mid-January; checkpoint all outcomes, no spoilers. Do not touch the active test save or future clean profile.