# Client-created gadget ownership lifecycle / İstemci üretimi nesne sahiplik zinciri

2026-12-30, cloud-only. Experimental source candidate on f0e3069b4ec553f39b7fc408d8804449bc922c3f. No game/resources download, user PC/DB/save access, network gameplay, deployment, or quest completion.

## TR — Taş mekanizması ve eksik kanıt

Önceki gerçek native 1× (ve mixed speed) denemelerde 1101309 / scene20121 / dungeon1127 / group220121002: taş kırılıyor görünümü geri geliyor; pickup/orbit ve üç ayrı GearStart/Lua progress2201210021 gözlenmedi. Kaynakta controller70330021, seed70330022, pickup70330017, absorber70330020 ve receiver70330019; exact authorized config özetleri önceki [rock callback contract](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/8b248c86da1817f4066956859e3935eb5e1d5cc4/docs/teyvat-offline/QA_V16_ROCK_SEED_CALLBACK_CONTRACT.md) ve [observation gap](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/01d2d54cfc7a00c8fe21de578bc06b13419a4ee8/docs/teyvat-offline/QA_V16_ROCK_OBSERVATION_GAP_TR_EN.md) içindedir. Bunlar önceki izinli küçük kaynak incelemesine dayanır; bu tur yeni resource veya raw native session erişilmedi.

- ActionCreateGadget.clientOwnsChain istemciye ait zincirlerde server kopyası üretmez. Seed CreateGadget işleminin bu yolla suppress edilmesi tek başına hatadır denemez; istemcinin gerçekten pickup create notify gönderdiği bilinmiyor. Yeni server seed/pickup oluşturulmadı.
- ActionAddGlobalValue Team target'ını çözümler, PredicateEvaluator Team scoped değeri okuyabilir; Scene.getEntityById Team entity fallback içerir. Native seed possession, artış/azalış sırası ve duplicate pickup kanıtı yokken team değerine müdahale doğru değildir.
- AbilityManager.handleModifierChange REMOVED dalı onRemoved listesini sadece LightLock family için yürütür; rock modifier removal'da explicit callback'in ayrı invoke olarak gelip gelmediği bilinmiyor. Önceki exact callback receiver/linked-owner düzeltmesi ve passive trace korunuyor. Kanıtsız onRemoved replay, callback duplication, seed grant, force state, quest finish eklenmedi.
- Native beklenen iz: gerçek modifier removal, distinct pickup create, gerçek pickup/seed-held, gerçek base interaction/decrement, bullet target, doğru 201 callback source, distinct receiver state, üç Lua variable ve tek progress. Bu zincir user QA müsait olunca exact source/pin ile native 1× test ister. Direkt handler ve ability action yolları ayrı; yanlış receiver/no seed/tekrar/relog kontrolü. Böyle kanıt olmadan taş çözüldü denmez.

## Bağımsız gerçek kod kusuru

İstemci-created gadget owner link'i geç gelen/yeni eklenen entity ID'lerine işaret edebilir. EntityClientGadget.findOwnerEntity ve GameEntity.getTrueOwner aynı zinciri recursion ile takip eder; cycle kontrolü yoktur. Üretim source blob'ları pristine v16 ve deneysel f0e3069'da birebir aynı (fb02a73c..., 6cf49d47...). Test, actual constructor ile ilk A'nın henüz kayıtsız B'ye, sonra B'nin A'ya bağlandığı late-link durumu oluşturur; sonraki C constructor veya owner query StackOverflowError üretir. Self-link ve derin acyclic zincir aynı hatayı gösterir. Bu linked seed/pickup family dahil genel client gadget mekanizması için gerçek tekrar edilmiş sözleşme kusurudur. **Kullanıcının taş olayında cyclic owner olduğuna dair native kanıt yoktur.**

Dar düzeltme: iki recursive giriş bir ortak iterative identity-visited traversal kullanır. Gerçek mevcut owner link'i takip edilir. Cycle/unknown/no scene/zero owner halinde null (proven root yok); normal acyclic root aynı, non-gadget aynı, immediate owner ID ve original owner hesaplama eski davranışı korunur; geç valid link geldiğinde yeni query çözülebilir. Constructor'ın mevcut missing-owner fallback politikasını değiştirmez. Hiçbir gadget yaratımı/ölümü/owner yeniden yazımı/quest-state/ability-value grant eklenmez. Bu düzeltme önceki overlay ile çakışmayan iki class'tır, canlı deploy edilmedi.

## Ölçülen test

Java21, Lombok1.18.48, JUnit6.1.3 pinned pristine JAR SHA256 63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5.
- Pristine actual constructor/getTrueOwner: **3/7 PASS, 4 FAIL** (dördü StackOverflowError), JUnit253ms.
- Candidate 2 class: **7/7 PASS**,461ms.
- Experimental native QA 43-class overlay SHA256 e36e339a09906c773268d9251659e57e2d9710270bf48567510101a2b8d1a1ae; prior selector list reused. Available compiled fixture classpath precedence yields 226 prior tests instead of historical224 (so do not claim bit-for-bit historical test count). Matching expanded selector set 233 tests both sides, old **229/233**, only 4 new recursion regressions failed; candidate **233/233**, no fail/skip/abort, 50 containers, 3.517s. Source-level overlap none for these two classes. Both artifacts original preserved. Deep-chain29,900 is artificial stress only, not gameplay typical or measured load.
- Controls: normal root, unknown missing owner, late valid owner resolves then disappears, two late links cycle, subsequent collector constructor, self-link, deep29,900 acyclic chain. Uses actual Java constructors and owner resolver, synthetic scene registry. No actual client/packet ordering, Lua, game asset or scene simulation.

## EN

The known rock pickup/absorption sequence has no newly available native evidence. The server intentionally excludes client-owned gadget creation from server-side duplication, handles Team-target global values, and executes modifier onRemoved callbacks only for specific LightLock abilities; none proves the missing rock callback order. Do not invent a pickup, team value, callback replay, receiver state or completed quest. Native repeat at 1× in isolated QA is still required.

The independently reproduced defect is unbounded recursive client-gadget ownership resolution. With late registered cyclic links or a long acyclic chain, genuine constructor and getTrueOwner calls throw StackOverflowError. The candidate uses one iterative identity-visited walk while retaining the legacy immediate-link and unknown-owner semantics. Cycles/unknown links yield no authoritative root rather than an exception. No behavioral story progress change, no claim the actual native stone symptom came from a cycle.

Focused pinned-pristine 3/7 → candidate7/7; matching integrated fixture set229/233→233/233, historical selector count mismatch documented. This is an isolated reusable lifecycle safety improvement and native stone acceptance remains blocked. 
