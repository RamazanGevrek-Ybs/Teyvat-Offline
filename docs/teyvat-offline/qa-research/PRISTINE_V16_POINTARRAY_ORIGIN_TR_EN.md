# Point-array first origin NPE / İlk point-array başlangıç konumu hatası

## TR
23:45:45 native kullanıcı oturumunda group133307459, action_CheckFlowerCreate, `Common/V3_0/VisualizationPlantOne.lua:125` çağrısı sonrası şu exception zinciri raporlandı:
```
NullPointerException: Cannot invoke "Position.getX()" because "b" is null
Position.computeDistance(Position.java:161)
PointArrayRoute.legMillis(PointArrayRoute.java:68)
PointArrayRoute.<init>(PointArrayRoute.java:60)
ScriptLib.SetPlatformPointArray(ScriptLib.java:1926)
```
Bu native trace'in yalnız teşhis scalars'ı kaynak olarak verilmiştir. Native gadget metadata/coordinates okunmadı; kullanıcının canlı oyununa dokunulmadı.

Pristine `277606a80aa9816413410ce2c2fc96864e98065c` source: `ScriptLib.SetPlatformPointArray` destination null pozisyonlarını zaten ayıklar; distance fonksiyonu null olan **from/b**, yani başlangıç. `PointArrayRoute(SceneGadget)` placeholder boş point listesiyle gelir. `BaseRoute(SceneGadget)`, default true olabilen `start_route` değerini isStarted/isActive'e taşır. Bu durumda `EntityGadget.currentPlatformPosition()` çağrısı started route'un `positionAt` metoduna gider; empty list bilerek null döndürür. İlk velocity leg bu null origin ile patlar. Bu kaynak zinciri aynı stack'i synthetic fixture ile tam olarak yeniden üretti; native group metadata'nın kesin sebebi olup olmadığı henüz doğrulanmadı.

Aday commit `7c38837a106c9eaece6581cc44cfa4a4582bab85`:
- EntityGadget blob `9b57ef217213600ebfd4ca606024cb7d44b7c790`: yalnız `currentPlatformPosition` boş başlamış placeholder'ı gerçek hareket saymaz, zaten var olan world position'ın clone'unu döndürür. Valid started nonempty route interpolasyonu aynen korunur; position yoksa null döndürür, yeni sıfır koordinatı üretmez.
- ScriptLib blob `dc41a2a7f2c40a357866b06769ab56f1af3e18a0`: point-array route başlamadan origin alınır; yoksa warning ve mevcut invalid-route code4, önceki route/packet/event değişmez.
- Kısmen eksik destination IDs ve diğer route semantics bu düzeltmede değiştirilmedi. No fabricated coordinates, no completion/event injection. Existing original EntityGadget is separate from current worktop patch; merging into combined branch requires adding only this one hunk, not replacing worktop changes.

### Actual cloud red/green
Official pristine v16 JAR SHA256 `63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5`, Java21/Lombok/JUnit. Existing upstream `PlatformPointArrayTest` + `ConfigRouteDeadlineTest` exact source fixtures retained. New test blob `e505e792408b1a852c96e0aa760523f7a3b76e1f` uses actual ScriptLib command, scheduler fixture, synthetic authored placeholder/positive velocity target and nonzero existing world position (3,4,5). No real game metadata/assets.

| Test | Original | Candidate |
|---|---|---|
| emptyStartedPlaceholderUsesExactExistingPositionClone | FAIL null | PASS same coordinates, independent clone |
| realScriptCommandFirstVelocityLegUsesExistingPosition | FAIL identical NPE stack above | PASS 1000ms, existing start proto, midleg x5.5 |
| noAuthoritativePositionRejectsWithoutRouteMutationOrPackets | FAIL identical NPE | PASS code4, no route/packet/event mutation |
| nonmovingPlaceholderUsesSameExistingPosition | PASS | PASS |
| 18 existing upstream moving route/scheduler/loop/reroute/guards tests | 18/18 | 18/18 |

Baseline **19/22**, candidate **22/22**, candidate 2.428s engine, 9 containers, skip/fail/abort0. Actual production two files compile exit0 (5 class files), not full build. Raw logs SHA256 baseline `316904e79b3b0bfbadd9212db5733690749de0328c8412c2017379e3b42d1ca5`, candidate `b9fc2d0ea8480f2024dee43ac8c18a40375b4043a8fe4ab76bc845a0cfe9e5a9`; compile empty exit0 SHA `e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855`.

Kalan: native group'un exact metadata'sı, real v16 encounter resuming / flower mechanism behavior and actual save. Exception repro and fix is concrete fixture evidence, not proof actual native encounter completes. No deployment, no user PC/internet, no real game/client/resource/DB/paid service; everything in cloud.

## EN
The native reported stack is reproduced bytecode-for-byte on pristine v16 by an authored started point-array placeholder with no points and an existing valid nonzero gadget position. Destination points are already filtered in ScriptLib; the null operand is the origin. The placeholder inherits started=true, so currentPlatformPosition calls empty route.positionAt and returns null. Narrow fix: nonempty started routes continue interpolation, empty placeholders fall back to the existing position clone, and a genuinely absent origin returns existing invalid-route code4 before route or packet mutation. No coordinates are invented and partial missing destination ID semantics are unchanged. Actual JUnit 19/22→22/22 (new tests 1/4→4/4, previous 18/18 both); exact native stack reproduced in synthetic fixture. Native group metadata and live gameplay acceptance not tested. Separate branch, no deployment. Current combined worktop hunk must be retained when integrating EntityGadget.
