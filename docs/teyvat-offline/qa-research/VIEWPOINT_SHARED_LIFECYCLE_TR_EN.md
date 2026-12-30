# Viewpoint archive lifecycle / Seyir noktası arşiv yaşam döngüsü

30 Dec 2026 — actual server fixture only; no deployment or real client validation.

## TR

Mevcut SceneScriptManager.createGadget, viewpoint'i yalnız scene'deki bütün oyuncuların codex arşivinde varsa spawn etmiyor (`GadgetViewPoint.seenByAll`). Ama eski GadgetViewPoint.onInteract tek oyuncu görüntüyü arşivler arşivlemez view!=null ile return true yapıyordu; EntityGadget wrapper aynı dünya nesnesini siliyordu. Böylece başka mevcut oyuncu henüz codex'e almamış olsa da shared object kalkıyordu (fixture iki oyuncu). Ayrıca generic wrapper başarılı yeni codex kaydı olmayan repeati ve metadata row kaybını yine INTERACT_GADGET credit olarak sayıyor, eksik row için başarı cevabı gönderiliyordu.

Dar düzeltme yalnız GadgetViewPoint: mevcut `seenByAll` criterion retirement için de kullanılır; her yeni gerçek PlayerCodex.unlockView başarısında mevcut CODEX_VIEW packet ve bir normal quest credit üretilir, tekrarlar credit üretmez. Eksik/invalid codex row veya stale retired interaction mevcut failure reply ve zero progress. Synchronized per-content retirement guard aynı stale reference'ın yeniden kill çağırmasını engeller. Normal solo viewpoint, bütün mevcut oyuncular görmüşse retirement, diğer oyuncu zaten gördüyse son yeni viewer davranışı korunur. Quest completion, item/reward, codex save formatı ve source data değişmedi. Yeni katılan oyuncunun tüm önceki viewers sonrası kaldırılmış object'i tekrar spawn ettirmesi, true co-op network packet ordering, multi-world save ve concurrency DB transaction kapsam dışı; gerçek istemci kabulü yok.

| Panel | Önce | Sonra |
|---|---:|---:|
| Yeni 6 actual wrapper/codex fixture | 2/6 | 6/6 |
| Pristine + önceki 9 viewpoint/oculus/explore kontrolü | 11/15 | 15/15 |
| Exact candidate2 54d4 archive + aynı panel | 11/15 | 15/15 |

4 kırmızı: first viewer erken shared retirement; repeat viewer double quest credit; stale solo retirement repeat credit; missing CodexViewData row generic success/credit. Gerçek PlayerCodex.unlockView ve decoded CodexDataUpdateNotify type7/ID, gerçek EntityGadget wrapper, actual scene player list test edildi. Save/packet/kill sınırları fixture kayıtçısıdır, gerçek Mongo veya full script death yoktur. Sentetik metadata; mevcut upstream viewpoint/oculus testleri değiştirilmedi veya yeni oyun kaynaklarına erişilmedi. JUnit süreleri pristine 355→436 ms, candidate2 447→330 ms, oyun FPS değildir.

Native kabul: ayrı QA save 1x source-authored viewpoint tek oyuncu arşiv güncellemesi, bir kez topla + relog, normal quest/progression state değişimi, ardından co-op izole test (iki mevcut unseen player, ilki sonrası ikincinin erişimi, ikinci sonrası retirement). Yeni guest tüm önceki viewers sonrası girerse davranış ayrıca doğrulanmalı; gerçek save veya kaynakları değiştirmeden. 

## EN

The existing server suppresses viewpoint spawn only when every present scene player has the codex entry, but its interaction returned true (world deletion) after the first viewer. The wrapper also granted interaction credit for repeated or missing metadata interactions. The candidate aligns deletion with the existing seenByAll policy, explicitly credits only actual new PlayerCodex unlock, sends failure for unknown/retired interactions, and guards repeat retirement. Normal solo and final-viewer behavior remain intact. Tests use real EntityGadget/content/PlayerCodex and decoded archive packets, recording save/network/removal boundaries with synthetic metadata and scene membership. No native client, Mongo or full Lua death/respawn. Late arrival after retirement remains separate unknown, as does real network/DB race behavior. Four actual server fixture failures become green; prior exploration tests remain unchanged. 

## Reproduce

Upstream v16 277606a80aa9816413410ce2c2fc96864e98065c and candidate2 54d4b0954e7067cc64471764bcf438d4699cf172 source blob GadgetViewPoint 4258ba96a6614e289fc0462eb65771b3e237c682 identical. Candidate SHA256 ca5cebf356f999179b3a69953c9eb8bc741c1b3dc222163b432a86f123208f03. Pinned v16 jar SHA256 63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5; candidate2 overlay SHA256 ee05df46113c603e6ac4a995fa85e325da6a24fdf8ba17e648a66d2dfd4e9213. Java21 via java --add-modules jdk.unsupported -m jdk.compiler/com.sun.tools.javac.Main -proc:none, JUnit6.1.3; candidate classes ahead of pinned runtime. Fully provisioned Gradle selectors: `./gradlew test --tests '*ViewpointSharedLifecycleTest' --tests '*ViewPointTest' --tests '*OculusIndexTest' --tests '*ExploreClaimsTest'`. Full Gradle not executed. Cloud only, no user PC/save/resources download or Colab.
