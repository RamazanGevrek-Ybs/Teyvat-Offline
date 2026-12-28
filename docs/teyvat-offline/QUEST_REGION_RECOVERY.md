# Quest region callbacks after a save/relogin / Kayıt ve yeniden giriş sonrası görev bölgesi tetikleyicileri

## English

**Defect:** `GameQuest.triggers` persists region names and satisfied flags; `triggerData` is transient. `GameQuest.registerTriggers(scene)` reconstructs metadata only for that scene. Both `Player.onEnterRegion` and `onLeaveRegion` previously assumed that if a saved flag exists, the corresponding transient metadata exists. A missing entry threw an NPE; the leave callback could also throw if the entire metadata map was null. The exception stopped processing later quests in the same callback. The generic active-quest iterator includes nonfinished, not strictly running, quests; an unstarted step with a stale flag could also be modified. Upstream comments document the Kaeya 1010001 region not restored after scene reload; this is supporting architectural evidence, not a new live game observation.

**Fix:** share a guarded region callback for enter/leave. Require a running non-retired quest, saved flag and loaded metadata; match the existing group ID before marking the flag. Keep the same start-condition queue, notification, trigger ID and deduplication on state change. No quest is forced complete; no missing region is invented.

**Reproduction:** `QuestRegionTriggerRecoveryTest` uses the actual Player enter/leave entrypoints, real QuestManager queue, and a synthetic ordered set of quest objects with simulated persisted flags. No server, actual game resources or live save required. A stale quest must not prevent the subsequent valid quest from firing; wrong group, inactive flag and duplicate movement are rejected.

```sh
./gradlew test -PskipHandbook=1 -PexcludeTags=integration,pending73 --tests '*QuestRegionTriggerRecoveryTest'
```

Red and green measured within the Stage 3 cloud integration checkout (same exact source patch and same final synthetic fixture): **0/3 → 3/3**, zero failures, skips or errors after repair. Red includes an NPE on null transient map, NPE on absent entry and an incorrectly set inactive flag. [Sanitized result](quest-region-recovery-results.json). No client-based result is claimed.

**Live-game pending:** enter/leave quest regions before and after login, traverse overlapping groups, return to the original region, and verify one expected trigger and no unsolicited progression. The open issue of restoring actual missing scripts is separate. See [story priorities](STORY_READINESS_STAGE3.md).

## Türkçe

**Sorun:** görev bölgesinin adları ve tamamlandı bayrakları kayıtta saklanıyor, fakat tetikleyici metadatası geçici. Sahneye girişte yalnızca o sahneye ait geçici bilgiler geri kuruluyor. Eski giriş/çıkış işleyicileri saklanmış bayrak varsa geçici metadata da var sanıyordu. Metadata yoksa NullPointerException oluşuyor, sıradaki geçerli görev tetikleyicisi işlenemiyordu. Ayrıca tamamlanmamış görevleri dolaşan genel işleyici henüz başlamamış göreve de ulaşabildiğinden eski bayrak işlenebiliyordu.

**Düzeltme:** giriş/çıkış aynı doğrulamalı işleyiciden geçiyor. Görev çalışıyor olmalı, saklanan bayrak ve geçerli metadata bulunmalı, grup kimliği eşleşmeli. Aynı gerçek tetikleyici yine yalnızca bir kez işleniyor. Görev bitirme veya eksik sahneyi atlama eklenmedi.

**Kanıt:** gerçek Player giriş/çıkış metodları ve QuestManager kuyruğu üzerinden sentetik kayıt/metadata koşullarıyla yapılan üç test eski kodda **0/3**, düzeltilmiş kodda **3/3** başarılı. Testler kullanıcı bilgisayarı veya oyun istemcisi olmadan bulutta çalıştı. Gerçek 7.3 oynanış doğrulaması ayrıca bekleniyor.
