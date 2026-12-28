# Isolate region events by source group and region instance / Bölge olaylarını grup ve bölge örneğine göre ayır

## English

**Observed defect:** in `SceneScriptManager.realCallEvent`, ordinary script events are scoped to the event's group, but the special ENTER/LEAVE region branch omitted the group filter. Region config IDs are local to groups: `hasRegion(groupId, configId)`, `isInRegion` and `forgetRegionMembers` already enforce this distinction. Two different groups can each own e.g. config 101; the old code selected both matching actions when one group emitted the event. In `callTrigger`, subsequent quest-region notification searched only config ID and could notify the wrong group or a replacement region that was never entered/left.

`RegionMembershipTick` emits the emitting region's group ID, config ID and **source entity ID** in both ENTER and LEAVE events. This existing contract is enough to repair the routing without guessing quest data or modifying Lua content.

**Repair:** scope region trigger selection to its group just as other script event types are scoped, retaining explicit group 0 broadcast selection compatibility. For post-action notification, resolve the exact source region entity ID and confirm group & config match. If the original region has been removed, do not send a false region notification. Existing script action semantics and which players are notified remain unchanged; broader multiplayer player attribution is out of scope. No mission is force-finished, no scene is skipped.

**Red/green evidence:** `RegionEventGroupIsolationTest` exercises actual `SceneScriptManager.callEvent` with synthetic groups, regions and LuaJ callbacks. It verifies only the originating group executes its action, a missing/unloaded region cannot select another group's same-config region, and a stale entity cannot select a new replacement with the same group and config.

An initial fixture used global Lua counters in two evaluated chunks. Those counters were not isolated across the synthetic chunks, so one green test still failed on the second action; the other two passed. This failed attempt is expected test-fixture evidence, **not hidden**. The final independent closure counters use LuaJ `TwoArgFunction` objects with a per-group counter, retain all action and callback assertions, and exercise the same production script dispatch. The final RED baseline reproduced all three defects, including the wrong-group action counter expected 0, observed 1.

```sh
./gradlew test -PskipHandbook=1 -PexcludeTags=integration,pending73 --tests '*RegionEventGroupIsolationTest'
```

## Türkçe

**Sorun:** normal Lua olayları kendi grup kimliğine göre seçiliyordu, fakat ENTER/LEAVE bölge olaylarında grup filtresi atlanmıştı. Aynı config ID iki farklı grupta bulunabiliyor; eski seçim bir grubun giriş/çıkış olayında diğer grubun Lua aksiyonunu da çalıştırabiliyordu. Sonraki görev bölgesi bildirimi yalnız config ID aradığı için yanlış grup ya da eski bölgenin yerine oluşturulmuş yeni örnek de seçilebiliyordu.

Mevcut `RegionMembershipTick` olay üreticisi grup, config ve kaynak entity ID'yi zaten gönderiyor. Düzeltme bu kaynak sözleşmesini kullanıyor: olayın doğru grubunun tetikleyicileri seçiliyor, bildirim ise yalnızca tam kaynak entity ID/grup/config eşleşirse yapılıyor. Orijinal bölge kaldırılmışsa başka bölgeye olay yazılmıyor. Gerçek oyuncu seçimi/co-op bildirimi semantiği bu aşamada değişmedi. Görev veya sahne atlama yok.

Sentetik Lua testinin ilk sürümünde iki grubun global sayacı ortak davranıp yeşil koşuda 1 test hatası verdi. Bu sonuç gizlenmedi; sayaçlar birbirinden bağımsız LuaJ fonksiyonlarına taşındı ve bütün davranış iddiaları korundu. Son fixture'da eski kodun yanlış grup aksiyonu (beklenen 0, görülen 1), hatalı unloaded-region bildirimi ve sahte replacement bildirimi tekrar üretildi.

Gerçek 7.3 oyun testi bekliyor: farklı sahne gruplarının çakışan config ID'leriyle yürüyüş, giriş/çıkış, ışınlanma, relog ve grup değişiminde başka görevin tetiklenmediği doğrulanmalı. Yetkili kaynak bulunmazsa bu adımlar HOLD kalır.

## Final measurement / Son ölçüm

Same final fixture: **0/3 pass → 3/3 pass**, 0 skipped, 0 failures/errors after the repair. [Sanitized results](region-event-isolation-results.json). This verifies source routing only; not live gameplay.

Aynı son fixture: önce **0/3**, sonra **3/3** başarılı; gerçek oyun istemcisi kullanılmadı.
