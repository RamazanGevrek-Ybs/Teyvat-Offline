# Current quest-variable finish predicates and safe replay / Güncel görev değişkeni bitirme koşulları ve güvenli yeniden denetim

## English

Reference: Stage 3 install candidate `62d678fb030e5f11e7d9eeabf2ffb57e197c4bd3`. No unauthorized resources or real game client used.

**Observed source defect:** native variable events include the variable slot, value and emitting parent quest ID. The existing quest-var handlers read the current parent state. However, the aggregate completion engine treated those predicates as permanent, cumulative event evidence. For an AND objective requiring variable A and B, A could become true, then false, then B true; the old progress bits still showed both true. Likewise a later dialogue event could satisfy the last objective against a stale variable flag. The existing start/resume recheck in `QuestManager.checkQuestAlreadyFulfilled` omits every quest-variable finish predicate, so a saved eligible parent can remain stalled until another variable event arrives.

**Repair:** treat only variable **finish** conditions as dynamic state; when any matching completion event arrives, recompute all variable predicates together against the same parent. Native variable events from another parent are excluded before completion. At start or resume, schedule one scoped finish-only recheck using actual saved parent state; it does not call the generic failure-event path and does not manufacture a variable write. Finished parents are not replayed. Existing failure-event semantics, story prerequisites and gameplay actions are unchanged.

The tests use synthetic conditions and actual `GameMainQuest.updateContentProgress`, `QuestSystem` handlers, and `QuestManager.checkQuestAlreadyFulfilled`. They verify obsolete flags are cleared, a dialogue cannot finish a step with outdated variable state, a foreign parent event cannot credit the quest, and a persisted valid state is checked without inventing a failure event. In the last test an overridden finish method observes the completion decision without writing any real save or awarding rewards.

```sh
./gradlew test -PskipHandbook=1 -PexcludeTags=integration,pending73 --tests '*QuestVariableFinishRecoveryTest'
```

This does not fix a client variable that was never sent or missing quest scene scripts. In particular, no claim is made that the documented Nod-Krai client-variable gate is solved. Genuine 7.3 playtests must check the actual variable transitions and state across save/relogin, and preserve the distinction between real gameplay and server-side conditions.

## Türkçe

**Sorun:** mevcut değişken bitirme işleyicileri ana görevin güncel değerlerini okuyor, ama görev motoru sonuçları geçmişte bir kez olmuş olay gibi kalıcı saklıyordu. AND koşulunda önce A doğru, sonra yanlış, ardından B doğru olunca eski A işareti nedeniyle iki koşul aynı anda sağlanmadan görev bitebiliyordu. Benzer şekilde diyalog eski değişken işaretini kullanabiliyordu. Ayrıca kayıttan dönme/başlatma denetimi değişken bitirme koşullarını hiç yenilemiyordu.

**Düzeltme:** yalnız değişken **bitirme** koşulları canlı durum olarak aynı ana görev üzerinden birlikte değerlendiriliyor, başka ana görevden gelen değişken olayı kredi vermiyor. Başlama/yeniden girişte kaydedilmiş ana görevin gerçek değeri ayrı bir bitirme kontrolünden geçiyor; yeni değişken yazımı veya başarısızlık olayı uydurulmuyor. Var olan başarısızlık semantiği, doğal hikâye adımları ve ödül kuralları değiştirilmiyor.

Sentetik koşullar, gerçek Java motoru ve gerçek yeniden denetim kuyruğu kullanılıyor. Gerçek oyun tamamlanması değil, bitirme kararı ölçülüyor. Eksik istemci bildirimi veya eksik sahne scripti bu düzeltmeyle oluşmaz; gerçek 7.3 oynanışı ayrıca bekliyor.

## Measurement / Ölçüm

Same fixtures, original source: **0/4 pass**; patched source: **4/4 pass**, zero failures/errors/skips in this test class. Measured in the Stage 4 combined cloud run; other work items have independent test results. [Sanitized per-case evidence](quest-variable-finish-results.json).

Aynı sentetik testler, önce **0/4**, sonra **4/4 başarılı**. Bu test sınıfında hata/atlama yok; gerçek oyun testi değildir.
