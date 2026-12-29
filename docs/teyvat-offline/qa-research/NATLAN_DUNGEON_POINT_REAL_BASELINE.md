# Natlan shared dungeon entry point — actual baseline
29 Dec 17:49 TRT. Stage5c actual 7.3.0 isolated boot; real post-auth and scene handler test. Explicit seeded step 500120, movement to authored entry point; not natural story/client.

Chapter IDs1500–1505: 23 parents/466 child metadata rows; prior discovery journal did not reach these, no percentage. 1506 not assigned without evidence.

- Authored 500120 condition dungeon1213/point1307; 500209 dungeon1213/point1338; both points actually offer same dungeon in scene3; dungeon1213 type BIGWORLD_MIRROR, scene20227.
- Baseline wrong valid point1338: dummy invalid point0 rejected; actual valid entry and real scene post-entry success, previous scene point1338 confirmed; 500120 incorrectly FINISHED, exit1. No synthetic quest event sent.
- Baseline correct point1307: actual valid entry, prevPoint1307, 500120 FINISHED as intended, exit0. Both test databases separate, process closed.
- Root cause source: DungeonManager.onPlayerLoaded reports only dungeon ID and ContentEnterDungeon checks only ID. Need preserve author point while distinguishing legacy simulation and actual client duplicate. Candidate pending; do not claim fixed until wrong remains active and right still completes. Native client/authentication not tested.
- First early Natlan Lua worktop 500013 has real group133504006, gadget6001 initial state202 and completion event201; initiating user mechanic still unresolved, no fake state change. Actual first few Lua keys have known senders, other absent ones not assumed impossible without full source context.

TR: Aynı zindana giden farklı gerçek kapıdan giriş, yanlış hikâye adımını bitiriyor. Bunu gerçek sunucu handler'larıyla yeniden ürettik. Doğru kapı kontrolü başarılı. Ayrı deney dalında nokta bilgisine bağlı düzeltme hazırlanıyor; yanlış kapı görevi ilerletmemeli, doğru kapı ilerletmeli. Orijinal oyun veya kayıt etkilenmedi.

Second baseline red 17:51 TRT: actual isolated negative report before any dungeon, with active seeded target, incorrectly progressed the step (exit1). Candidate must validate report against current real scene/dungeon/post-entry evidence, not merely trust a client completion. Real wrapper 8ef7f6d includes early invalid report and after-entry report control, preserves normal protocol response assertion. No user account, network authentication or external service involved. Both original backup SHA256 manifests independently verified OK. Local peak observed CPU 89.5 C during boot, dropped to66.5 C after test; bounded sequential JVMs and no further boot until cooled. No production candidate yet.
