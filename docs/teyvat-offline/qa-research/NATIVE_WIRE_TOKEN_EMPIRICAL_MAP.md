# Native scene token empirical mapping — 2026-12-29

## Scope / Kapsam
The isolated native QA session produced 30 genuine scene-token correspondences (10 scene epochs × INIT, DONE, POST). The previous raw equality check rejected a genuine client request. These are ephemeral scene correlation fields only, not authentication credentials. No raw user packet or save content is published.

A bounded off-device calculation used the first six native epoch pairs per phase for fitting, four later epochs per phase as held-out validation. For each phase, enumerated signed a in [-65535,65535], derived b from the first fitting pair, compared both forms (raw XOR a)+b and (raw+a) XOR b in signed 32-bit arithmetic. First form yielded two training candidates per phase; held-out four reduced each to exactly one within that family and search range. Second form yielded no training candidates. No guessed opcode or client transformation was installed.

| Phase | Empirical wire = (raw XOR a) + b | Fit | Held-out | Candidate count after holdout |
|---|---|---:|---:|---:|
| Init (existing named request) | a=22131, b=63693 | 6/6 | 4/4 | 1 |
| Done (existing named request) | a=8244, b=-34313 | 6/6 | 4/4 | 1 |
| Post (existing named request) | a=18690, b=-46006 | 6/6 | 4/4 | 1 |

Proposed inverse for future source candidate: raw = (wire - b) XOR a using Java 32-bit wraparound. Verify genuinely new held-out scene entries, preserve strict current scene/state guard and stale-token negatives, then run synthetic and real server/native tests for a separate candidate. Do not accept both raw/encoded tokens silently in production without defining transport scope. The current compatibility path is NOT strict acknowledgement, and this empirical mapping is not yet promoted or deployed.

TR: 10 gerçek sahnenin her birinde üç giriş aşamasından gelen sayılar; ilk altısı modelleme, kalan dördü bağımsız tutulan doğrulama. Her aşamada 6/6 ve 4/4 uyum, yalnız belirtilen aile ve aralıkta tek aday. Fiziksel istemci oynarken hiçbir şey değiştirilmedi. Sonraki bağımsız girişler ve önceki gecikmiş/yanlış token red testleriyle doğrulamadan ana adaya alınmayacak.


## Independent subsequent sample 22:05 TRT
After freezing the formulas above, one genuinely new native epoch (three phase observations) arrived. Inverse map matched all three 3/3, giving 11/11 per phase (6 fit +4 original heldout +1 later independent). No live server change. User reported their first quest finished and three story dungeons entered; server logged 111 child-quest finish events,11 scene-native posts,19 NPC talks and four positive dungeon entry results overall. Distinguish admitted dungeon entries from completed dungeon challenges; user report and event traces complement each other, not a full region completion percentage. No observed new Java exception in relevant log; three quest-fail events remain unclassified.


## Further independent samples (22:19 TRT)
Frozen inverse evaluated on seven further complete native epochs after the first 12: 21/21 phase correspondences matched without altering constants. Total 19/19 per phase, 57/57 overall (6 fit +4 original heldout +9 subsequent heldout per phase). Active game unchanged. Isolated sequence path observed five Done requests rejected after LOADED; valid native post count kept pace with all 19 scene begins, so these are not evidence of missing scene completion. Plan strict decoder with explicit connected transport scope and stage idempotence; maintain stale negative controls and do not confuse actual sequence observation with strict acknowledgement.
