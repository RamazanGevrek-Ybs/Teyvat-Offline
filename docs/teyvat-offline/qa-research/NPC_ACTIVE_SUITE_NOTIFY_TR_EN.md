# Active NPC suite notification / Etkin NPC suite bildirimi

30 Dec 2026 — source-backed actual server fixture; real-client status pending, no deployment.

## TR

Scene.loadNpcForPlayer, yakın NPC born kayıtlarını spatial RTree üzerinden bulur. Native group instance varsa kaydın suiteIdList içinde gerçekten etkin suite'i kontrol eder. Fakat eski PacketGroupSuiteNotify(List<SceneNpcBornEntry>) her suite'i aynı group anahtarına protobuf map olarak yazdığı için son suite önceki değerin üstüne geçer. Sahne 3 üzerinde sentetik authored NPC kayıtlarıyla, gerçek SceneGroupInstance ve gerçek serializer kullanıldığında active2/[2,3] için 3, active4/[1,4,7] için 7, iki grup için [2,3] yerine [5,6] gönderildi. Bu server packet yanlışlığı belirli gerçek görevde kullanıcı tarafından görülmüş bir native hata olarak iddia edilmez; gerçek paket/data resource örneği henüz erişilmedi.

Dar değişiklik yalnızca Scene.loadNpcForPlayer yöntemi: seçim sırasında active suite bir kez okunur; mevcut admission aynı değerle yapılır ve mevcut QuestGroupSuite packet overload'a group→active suite olarak verilir. Bir grupta farklı NPC kayıtları aynı yetkili suite'e ulaşır. Hiçbir NPC spawn, script group, görev, reward, player save veya aktif suite değiştirilmez. Lua grubu eksik olduğunda eski authored liste fallback'i (last wins) aynen korunur; hangisinin doğru suite olduğu kanıtlanmadığı için burada tahmin yapılmaz. Mevcut uzaklık, null/empty metadata, kesin mevcut suite bulunmaması ve entry cache davranışları korunur. Yeniden girişte multi-player cache konusu ayrı, bu çalışma onu çözmüş sayılmaz.

| Panel | Önce | Sonra |
|---|---:|---:|
| 7 yeni gerçek Scene/packet fixture | 4/7 | 7/7 |
| Pristine + 15 scene/talk/fallback/source/time kontrolleri | 19/22 | 22/22 |
| f0e3069 exact Scene + aynı 22 test | 19/22 | 22/22 |

Başlangıçta upstream SceneFallbackSpawnTest source-contract fixture'ı temp working directory'de gerçek kaynak dosyasını bulamadığı için her iki koşulda bir ilave kırmızı verdi. Her koşulun exact source dosyası kendi temp konumuna bağlandı; test değiştirilmeden eş koşullarda tekrar çalıştırıldı. Final süreleri pristine 829→889 ms, f0e3069 1029→563 ms JUnit engine süresi, oyun FPS'yi ölçmez.

Native kabul: izole QA profilde kaynakça suite listesi birden çok aday içeren NPC born entry, aktif group suite ve GroupSuiteNotify map'i karşılaştır; yakın NPC modeli/F konuşma prompt, doğru quest suite'i ve doğal suite geçişi, yeniden yaklaşma ve yeniden giriş kontrolü. Gerçek Lua eksikliği için fallback'i bu düzeltmeyle tamamlanmış sayma. NPC spawn/quest tamamlanmasına müdahale yok.

## EN

The server's Scene.loadNpcForPlayer checks an authored NPC entry against a real active group suite, then passes its full candidate suite list into a protobuf map with only one suite per group. The last candidate overwrote the admitted active value. Tests use actual Scene.loadNpcForPlayerEnter, real RTree and active SceneGroupInstance, and decode real GroupSuiteNotify packets. The narrowly changed method captures the active suite once and sends it via the existing QuestGroupSuite packet overload, preserving current authoring admission and all unknown-Lua fallback behavior. No suite mutations, forced quests, spawn, or rewards. The synthesized authored fixture proves server-state inconsistency, not a verified native client occurrence; no game assets copied. Existing nearby range, invalid suite, missing-group fallback and repeat-cache controls pass. Real-client NPC interaction, re-entry, unknown-group and quest progression remain separate unknowns.

## Reproduce

Pristine Scene source blob b1fd040e4081febb465efdc7971919c0be11f47f, upstream v16 commit 277606a80aa9816413410ce2c2fc96864e98065c. Exact f0e3069b4ec553f39b7fc408d8804449bc922c3f Scene source blob fed1c15bfee140f2e66698b5a75a5ac38169055f (only separate nearby-grid fix); candidate preserves it. Candidate current source SHA256 6dce64f31ed90863a6545fa81e43d4ff260a088372279dc344979258612e8c61; pristine candidate 723068c03f620543ef9c4bb2c4e450df21d6f335641937c905d443725167b93c. Pinned v16 JAR SHA256 63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5, f0 combined overlay e36e339a09906c773268d9251659e57e2d9710270bf48567510101a2b8d1a1ae. Java21 compiler via java --add-modules jdk.unsupported -m jdk.compiler/com.sun.tools.javac.Main, Lombok processor1.18.48, JUnit6.1.3. Candidate classes precede runtime, each isolated directory has exact Scene source for source-contract test. Full Gradle not run here. Fully provisioned project command: `./gradlew test --tests '*NpcActiveSuiteNotifyTest' --tests '*SceneFallbackSpawnTest' --tests '*SceneGroundRewardPreparationTest' --tests '*SceneLoadCallbackGateTest' --tests '*ScenePlayerEntryGateTest' --tests '*SceneTimeTest' --tests '*FollowUpTalkNpcTest'`.

Cloud-only, no user PC/resources/game downloads, no real database or native client execution.
