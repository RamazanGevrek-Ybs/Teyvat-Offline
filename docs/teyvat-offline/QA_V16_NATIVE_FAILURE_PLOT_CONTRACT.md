# Pristine v7.3.0-16 native failure/report/rollback contract (TR / EN)

Reference `277606a80aa9816413410ce2c2fc96864e98065c` (reference/upstream-v7.3.0-16-pristine), original official JAR SHA256 `63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5` (verified before run). No production patch; no resources downloaded, no live game/server/Mongo/user PC used for this cloud synthetic test.

## Türkçe

Gerçek human S10 loglarında 37602 fail→37603 start+finish→37601 start aynı saniyede gözlendi; client AddQuestContentProgressReq ve FINISH_PLOT [0,0] queue aynı saniye. Quest trace ikinci hassasiyette, kesin alt-saniye causal order veya failure sebebi çıkarılamaz. Daha önceki numeric local QuestExcel inspection: 37602 failCond NOT_FINISH_PLOT [37602,0] ve TEAM_DEAD [0,0]; 37603 accept37602 FAILED [37602,4,0], finish FINISH_PLOT [0,0], finishExec ROLLBACK_QUEST37601. Bu sadece failure branch'in actual authored şekli; test iki fail predicate'i ayrı kontrol etti, human hangi tetikleyiciyi kullandı iddia etmedi. Synthetic ordinal order yalnız kontrollü fixture, full authored resource/position değil.

Pristine JAR gerçek testleri:
1. Actual QuestSystem/updateContentProgress wrong NOT_FINISH_PLOT ID reddediyor, authored37602 ID kabul ediyor.
2. TEAM_DEAD semantic flag0 reddediliyor, flag1 kabul ediliyor; ayrı predicate, fail combinator veya gerçek takım ölümü test edilmedi.
3. QuestManager.meetsAcceptConditions active/finished predecessor reddediyor, FAILED geçiyor.
4. 37603 active finish eligibility ve FINISH_PLOT0 doğru; RECOVER kendi ID'si wrong, duplicate progress yok.
5. Original ExecRollbackQuest gerçek GameQuest.rewind/clearProgress later child reset yaptı, target start boundary'ye geldi. Fixture target.start override yalnız bu sınırı sayıyor ve target state UNSTARTED olduğunu doğruluyor; gerçek world-dependent start, avatar/position movement test edilmiyor. Rewind anchor olmadığı için action false dönüyor, logical reset gerçekleşmiş; synthetic kaynak eksikliği.
6. Aynı rollback Exec'i gerçek QuestSystem.triggerExec asenkron queue üzerinden ve gerçek QuestManager.flushPendingEvents barrier ile çalıştı; aynı logical reset/start boundary.
7. 30303 observed real talk ID için actual COMPLETE_TALK predicate exact id kabul/wrong id reject.

Cloud JDK21/JUnit: ilk küçük panel5/5, genişletilmiş7/7, 0 fail/skip, 3.534 s JUnit. Pristine v16 kaynakta bu kapsamda başarısızlık üretilmedi, **NOT_REPRODUCED_AS_BUG**; branch test-only. Synthetic fixture some states controlled via setState, no direct finish call or claimed gameplay completion.

30303 discovery absence gerçek S10 NPC talk evidence ile uyumlu coverage différence; 37603 absence failure path coverage olabilir. Ana storyline failure sayısına doğrudan eklenmemeli. 37303 human matching group clear ve önceki fixture evidence var, bu test 37303'ü yeniden çalıştırmadı. Actual next fixture gerekiyorsa authorized isolated session/real scene: native fail condition cause ayrı (NOT_FINISH_PLOT vs TEAM_DEAD), gerçek handler report, actual quest acceptance, finish condition, real queued rollback, actual target start, valid authored rewind position/gadget/entity reset. Hiçbir packet timing/fields human logda görülmemişse tahmin etme; no forced complete.

## English

S10 observed 37602 failure, 37603 start+finish, and 37601 restart within the same second, with client progress requests and a zero-parameter FINISH_PLOT queue. The trace does not distinguish the two authored predecessor failure conditions, nor establish precision finer than the quest trace's seconds. The numeric authored data identifies NOT_FINISH_PLOT(37602) and TEAM_DEAD, successor acceptance on failed37602 and FINISH_PLOT0 with rollback to37601.

Actual pristine v16 JAR synthetic JUnit passed **7/7** (3.534s). The native condition handlers reject wrong reports; the actual acceptance gate requires failed predecessor; the finish predicate accepts only the active successor's authored zero report and does not double-credit. Both direct original ExecRollbackQuest and actual QuestSystem queued dispatch use real rewind/clearProgress to reset later child states and reach the target's start boundary. Only this world-dependent start is a recorded fixture hook; no real position anchor, group/world activation, player login, DB, packet transport or client. The missing anchor returns false after the logical rollback, a deliberate resource-free fixture limitation. The actual 30303 talk predicate passes its authored talk ID and rejects the neighboring ID, consistent with observed native talk completion and discovery branch coverage; do not classify absence alone as an upstream defect.

No production fix warranted on these passing limited controls. Actual failure→handler→natural acceptance→authored report→real start/position/world fixture remains a separate next step if useful. Source tests are test-only and preserve the upstream implementation.

### Reproduction

Use verified pristine v16 JAR plus JUnit standalone 6.1.3 and existing upstream `ServerResourceFixture.java`. In an isolated cloud scratch directory (fixture creates empty resource folders and default config):
```sh
java --add-modules jdk.unsupported -Xmx1g -m jdk.compiler/com.sun.tools.javac.Main \
  -source 21 -target 21 -cp "$JAR:$JUNIT" -d classes \
  "$SRC/src/test/java/emu/grasscutter/ServerResourceFixture.java" \
  "$TEST/src/test/java/emu/grasscutter/game/quest/NativeFailurePlotRollbackContractTest.java"
java -Xmx1g -jar "$JUNIT" execute --class-path "classes:$JAR" \
  --select-class emu.grasscutter.game.quest.NativeFailurePlotRollbackContractTest
```
Raw result summary: 7 tests found/started/successful, 0 skipped/aborted/failed; exit0. Test invokes actual JAR classes without recompiling production.

## 37303 follow-up — original group-clear predicate (TR / EN)

Pristine v16, same verified official JAR; actual JUnit5/5 passed, 0 fail/skip, 3.341s, exit0. Test `Native37303GroupClearPredicateContractTest.java`, resource-free and test-only. Exact observed 37303 authored CLEAR_GROUP_MONSTER group133001305, but synthetic config IDs11/12. Actual Scene and SceneScriptManager objects allocated without constructors only for their entity/group map methods, real EntityMonster objects allocated with minimal synthetic group/config/dead values. No actual scene loader, spawn, HP/combat, death event, Lua wave or quest completion is claimed.

- Missing instance rejects even matching group event.
- Live authored monsters and partial group keep the condition false; after controlled post-removal/dead flags it becomes true.
- Wrong group event rejects even when group is clear; similarly same config in another group is ignored.
- Actual QuestSystem progress only accepts matching event after no living authored entities and does not double-credit; finished target is no longer eligible.
- Loaded group with authored configs but no spawned entity returns raw predicate true if a matching event is injected. This is a **known predicate evidence boundary**, not a newly reproduced user-facing bug; native event generation must prove actual activation/death. No injected event here is reported as gameplay success.

Türkçe: Pristine v16 gerçek predicate 5/5. Gerçek kullanıcı oturumunda matching native clear event ve target finish mevcut; ayrıca önceki native fixture ayrı kanıt. Sentetik test yalnız actual predicate ve event source guard'ı doğruluyor; loaded-but-unspawned true olması nedeniyle boş sahne asla otomatik native başarı sayılmamalı. Doğrulanmış yeni upstream bug yok, üretim yaması yok. Full 37303 actual spawn/death/Lua/client fixture ayrı kapsam.

Re-run with the previous compile command replacing the test class path/name by `Native37303GroupClearPredicateContractTest`; run JUnit with `--add-modules jdk.unsupported`. Compiler warns on test-only Unsafe, as expected. No production source recompiled or modified. Combined two test classes: 12/12 limited controls, not end-to-end story completion.
