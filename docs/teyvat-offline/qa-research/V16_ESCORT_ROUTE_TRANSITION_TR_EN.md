# V16 — Escort platform route handoff / Eskort platform rota geçişi

**Durum:** Experimental QA only; live acceptance pending. User PC, internet, Colab, live DB, game client/resources/downloads not used. User's observed Inazuma balloon did not move at 1× even after fence broke; this is a blocker report, not proof of its root cause. Existing experimental branch preserved, permanent/release untouched.

## Exact evidence

Base `f0e3069b4ec553f39b7fc408d8804449bc922c3f`, its previous 224-case exact native QA overlay SHA256 `e36e339a09906c773268d9251659e57e2d9710270bf48567510101a2b8d1a1ae`. Upstream original reference `277606a80aa9816413410ce2c2fc96864e98065c` official v16 SHA256 `63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5`. Clean candidate `1d231a994471056276f3277542a971ea75efcf83`. Exact GitHub source extraction: the full `ScriptLib.SetPlatformRouteId` method matches byte-for-byte in all three refs (2162 UTF-16 code units). `ConfigRouteRun` and `BaseRoute` blobs also unchanged across those refs. Therefore below is a common pre-existing moving-platform bug, not a regression proved to originate from our clean changes.

## Türkçe

Server fixture gerçek ScriptLib API, EntityGadget route state, ServerTaskScheduler ve PlatformChangeRouteNotify protobuf paketini çalıştırdı. Sentetik waypoint'ler gerçek escort route metadata'sı değildir.

- Aktif ConfigRoute'dan yeni config rotaya geçerken eski sürüm isStarted=false fakat isActive=true gönderiyor, eski stop/start zamanı taşınıyor. Bu çelişkili state gerçekten üretilen paket üzerinden doğrulandı.
- PointArray rotasından aynı authored config route ID'sine dönülürken server iç nesnesi değişiyor ama change paketi gönderilmeden return 0; doğal interpolated pozisyon korunmuyor.
- MetaGadget olmayan route conversion NPE üretiyor; eski route yoksa dahi güvenli ret yerine crash.
- Aynı yaşayan ConfigRoute ID'si çağrısının no-op olması doğru, değişmedi.

Yalnız bir üretim dosyasında dar düzeltme (`ScriptLib.java`, commit `a60e1056d8309a7d10fb414f9a392c57e3a79cb6`): no-op ancak zaten ConfigRoute ve aynı ID olduğunda; mevcut point-array position authoritative interpolation üzerinden alınır; eski route stop ve scheduled callbacks iptal; yeni rota inactive/stopped, index0; start/stop timestamps gerçek mevcut scene.getSceneTime(), uydurulmuş veya ileri kaydırılmış değil. Change paketi tek kez; hiçbir arrival/quest completion/force/skip tetiklenmez. Sonraki normal native StartPlatform çağrısı yeni rotayı ve doğal schedule'ı başlatır. Null meta conversion ret 2. SpeedLevel/velocity mapping veya authored route validation davranışı değiştirilmedi; bilinmeyen kaynak davranışını tahmin etmedik.

**Test:** upstream resmi jar 1/5 ve experiment f0 overlay 1/5 (aynı 4 hata). Aday 5/5. Önceki 224 test + 5 yeni + 34 ek upstream route deadline/stop/ordering/actual test-resource testleri toplam **263/263**, 0 fail/skip; 4154ms. İlk geniş panel 14 fixture dosyası classpath'te bulunmadığı için fail; mevcut upstream test resource directory classpath'e eklendiğinde (indirme yok) çalıştı. Testler değişmedi; gerçek native iletişim/DB/istemci doğrulaması değil.

### Gerçek QA için kısa kabul kuyruğu (spoiler yok)
1. Önceden doğrulanmış QA save kopyası; doğal kullanıcı save, Columbina, eski loglar korunur. 1× hız, hile/force/skip yok.
2. Gerçek target metadata read-only: scene 3 / group 133209024 / controller 24004 / starter 24005 / route 320900002. Route point count, pozitif/zero targetVelocity, speedLevel, waitTime, reachStop, reach-event varlıkları ve authored challenge row15 type bilgisi anonim/numeric. **Bunlar bu cloud oturumunda gerçek kaynakla görülmedi.** Synthetic25-point endpoint24 prior fixture only.
3. Existing QA trace phase1/2 restore, phase7 challenge result, phase8/9 platform start/stop, phase5/6 Lua trigger events 26/2701 ve native option7 kaydedilsin. Group/suite/quest state, route ID/startIndex/isStarted/isActive, actual scene clock, native route-change packet ve start/stop dönüş kodlarını karşılaştır. Bu deney adayının ortak handoff düzeltmesini gerçek quest'in çağırdığına dair kanıt henüz yok.
4. Worktop doğal seçeneğine bas, balloon moving görünümü oluşuyor mu, server controller/route gerçekten başlıyor mu. Stop/reach taşları, fence HP/death, callback sırası ve restart davranışı ölçülsün. 1× görünüm ve native trace çakışmazsa gerçek bug kökü aranacak; test amaçlı index, timestamp, completion veya item uydurulmayacak.
5. Eğer route speedLevel kullanıyor ve gerçek targetVelocity yoksa, geçmiş legacy fallback distance/0 hesaplaması ayrıca araştırılmalı. Gerçek speedLevel→speed eşlemesi doğrulanmadan hız üretmek veya endpoint'i zorla bildirmek yasak. Bu nedenle "balloon kesin düzeldi" denmez.

## English

The exact route-change method was the same in original v16, clean and f0 experimental. Actual production API/protobuf fixtures reproduce dormant new-route packet with stale active=true, silent dynamic point-array to same authored-config ID conversion, and null metadata NPE. The narrow source fix closes the previous timeline, uses the authoritative current position and scene clock, publishes a coherent stopped new route, retires stale callbacks, and leaves normal StartPlatform and native reach events authoritative. Same already-configured route ID remains no-op. No quest/arrival fabricated or forced. No inferred velocities/speed levels. Original and f0 red 1/5 → candidate 5/5, expanded 263/263 including the previous 224 regression panel. Actual Inazuma balloon cause and client acceptance remain unproven; see step-by-step native 1× gate. No permanent/release install.

Source SHA256: `7dd5749d1d2e544d0971d62822566be2535dbca68c0ae0940fbd44f93f44d400`
New test SHA256: `1f036d50ba06ade8392847986de8facaa46ad961fd34d8da055b222d4b7b8953`
Evidence: `docs/qa/escort-route-transition/` logs baseline, upstream-baseline, candidate, broad-final and selectors.
