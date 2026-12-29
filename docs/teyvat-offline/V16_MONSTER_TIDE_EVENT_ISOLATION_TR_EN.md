# Monster tide boundary / Gerçek görev dalgalarında kapsam ve tekrar güvenliği

30 December 2026, pristine v16 277606a comparator; independent experiment, no deployment. CLOUD ONLY.

TR: SceneScriptManager bütün sahne ölüm callback'lerini her tide listener'a dağıtıyor. Orijinal OnMonsterCreated yalnız config ID listesiyle eşleşiyor; config ID farklı gruplarda aynı olabilir. OnMonsterDead ise grup/konfig/kimlik kontrolü yapmadan sayaç düşürüyor ve callback uydurabiliyor; aynı ölüm yeniden geldiğinde yeni öldürme üretebiliyor. İlk dalga toplam görev sayısı sceneLimit'ten az olsa bile sceneLimit kadar çağrı yapıyor. Sahne limiti aşılmış gerçek kabul edilmiş ölümde öldürme sayaç/event'i düşüyordu.

Narrow fix: actual group+authored config+nonzero entity ID required, reject replay by entity identity ID within current tide, never decrement zero remaining/alive counters, initial wave bounded by total tide count, a real accepted death above scene capacity counts but doesn't refill until under cap. Existing ordinary same-group spawn counting retained. No guessed packet/opcode, no forced completion, no synthetic event for missing data. Legacy snapshots with absent `started` remain as upstream. Restore still accepts legitimate actual death from restored group with a newly assigned runtime entity ID; no historical count rewriting.

Actual Java service + existing native lifecycle fixture. Original **11/15**, four new failing cases; candidate **15/15** (same exact selectors and version), includes 66 production lifecycle assertions in synthetic world/entity/storage/transport fixture. Focused 9/13→13/13 (four new). The two original null-as-death fixture calls for real kill semantics now supply concrete same-group config/entity IDs, preserving expected restore/refused spawn behavior; detached null case kept, and null while active explicitly rejected. The original test version remains upstream. No native game client/actual Lua resource/DB test or claim quests complete.

Remaining limitation: simultaneous tides in same group deliberately sharing exact config IDs need authoritative ownership evidence before changing behavior; missing authored monster config fallback unchanged pending actual resource evidence, not certified. Prior malformed legacy totals not repaired; source protects future updates, no save modifications. Native acceptance: start two distinct nearby combat waves, kill unrelated monster and replay notifications, verify only target tide progresses, reload with alive survivors and compare actual rewards/lua condition; run at 1×. Group IDs and event order only, no spoiler.

EN: Scene-wide listener dispatch makes unrelated group/config deaths and reused callbacks affect tide counters; initial spawn can exceed authored total. Candidate scopes actual events, de-duplicates entity ID, bounds initial spawns and records accepted death without refilling above cap. Matched pristine 11/15 → 15/15 synthetic service/lifecycle regression. Not proof of native quest completion; overlapping same-group identical config ownership and missing metadata remain separate concerns. No user device or external download.

SHA256 (exact source/test/log files):
```
f67a57e7d9ad1aaa9b2a09eee15d33818edb8613f1614db819e2e818d9d44b73  pristine-v16-tide-isolation-20261230/src/ScriptMonsterTideService.java
36ff0f8346762cda66478a454a2cd732ea37f1ad60f5462e08fd16230075a055  pristine-v16-tide-isolation-20261230/tests/DailyTaskTideRestoreTest.java
208ef70538c229b2917ebbec4191f69e77888fd2ff41dc33521aa658c5fc5dac  pristine-v16-tide-isolation-20261230/baseline-broad.log
578ac15d552161840092a0bf5bb6439c51fd956a55ab1b208fb91b8ce7de48cb  pristine-v16-tide-isolation-20261230/candidate.log

```
