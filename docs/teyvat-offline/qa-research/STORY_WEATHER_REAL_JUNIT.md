# Actual application JUnit verification / Gerçek uygulama JUnit doğrulaması
29 Dec 2026, isolated laptop test while full Story Walk continued separately. Source pin `4f22134da6c8ff7c357cec0560a4f26efc35fe49` candidate + e55c950 base JAR SHA256 aa666823836a2a6da80af549518da0371916e55850620af3cf03360cd31c010c + prior playtest overlay SHA256 1769edf7afa7d7f7c9186ca7edb74d50d737c4579ab8574ba58ce963b1713a54. No deployment, no real save or active DB used. Java 21.0.11 actual compiler module; new 3 production classes and 4-test JUnit class compiled against exact real fat JAR without stubbing production dependencies. Three existing JUnit weather classes compiled unchanged from pinned checkout. First classpath invocation and a second missing extension caused harness initialization failure; corrected braces for zsh and used existing ServerResourceFixture service with autodetection, no test assertions modified.
 
```text
--- baseline-regression.log ---
  JUnit Jupiter:QuestWeatherAreaOnlyTest:restoresPairedAreaOnlyDefinitionButNotAnAmbiguousChoice()
    => org.opentest4j.AssertionFailedError: expected: <997009> but was: <0>
  JUnit Jupiter:QuestWeatherAreaOnlyTest:areaOnlyTransitionAndLateCleanup()
    => org.opentest4j.AssertionFailedError: expected: <true> but was: <false>
Test run finished after 861 ms
[         0 containers failed     ]
[        15 tests found           ]
[        15 tests started         ]
[        13 tests successful      ]
[         2 tests failed          ]
--- candidate-regression.log ---
Test run finished after 982 ms
[         0 containers failed     ]
[        15 tests found           ]
[        15 tests started         ]
[        15 tests successful      ]
[         0 tests failed          ]
```
 
TR: **13/15 → 15/15** gerçek uygulama sınıfı JUnit karşılaştırması. Yeni iki test, eski davranışın gadget alanı olmayan geçerli weather area'yı reddettiğini ve paired restore'un seçim yapamadığını gösterdi. 13 diğer kontrol (11 eski test + 2 yeni kontrol) değişmeden geçti. Önceki kaynak-fixture 17/17 deneyinden ayrı. Henüz gerçek grafik/sis veya bu görevde ilerleme doğrulanmadı; Story Walk başlangıç koşusu ayrı JVM'de devam etti. 
EN: The focused real-dependency JUnit run confirms two reproducible source behavior corrections and no regression in the chosen controls, not full client or full Story Walk acceptance. Player test double records selected area and climate; real packet serializer controls included. No direct state mutation in running test save. 
Classes: `emu.grasscutter.game.quest.QuestWeatherAreaOnlyTest`, `emu.grasscutter.game.quest.exec.ExecSetWeatherGadgetTest`, `emu.grasscutter.game.quest.QuestWeatherRestoreTest`, `emu.grasscutter.server.packet.send.PacketSceneAreaWeatherNotifyTest`. Compile candidate main and test outputs separate; candidate classpath first after test classes, old exact JAR/overlay last. Baseline same JUnit and tests, no new production overlay. Future: verify candidate on targeted story run with same checkpoint and eventual actual scene visual.
