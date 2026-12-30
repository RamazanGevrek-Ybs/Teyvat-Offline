# Authored multi-area unlock / Çoklu bölge açma

Pristine upstream v7.3.0-16: `277606a80aa9816413410ce2c2fc96864e98065c`, official server JAR SHA256 `63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5`.

## English

The repository's existing `restored_execs_6_5.json` contains an exact finish action for subquest 7212301: `QUEST_EXEC_UNLOCK_AREA ["3","2,3,4"]`. The original `ExecUnlockArea` parses the second parameter as one integer, throwing NumberFormatException before any area state changes. A second source action, 7103701, specifies scene 6 and single area 300. No regional affiliation or full native story completion is inferred from these IDs.

The patch validates a positive scene and the entire comma-separated positive area list before mutating state, deduplicates IDs in authored order, then invokes the same real `PlayerProgressManager.unlockSceneArea` for each. Single-area behavior is unchanged. It does not change map-fog rules, statue gates, awards, historical saves, scene hierarchy, quest completion, or resource data. Invalid malformed lists are rejected before any mutation; no rollback is claimed for unrelated unexpected runtime errors during the underlying manager calls.

Real Java handler + actual PlayerProgressManager and unlocked-area state, with isolated player packet/save sinks: pristine 1/5 passed and 4 failed, including the exact authored action's exception; candidate 5/5, plus six unchanged upstream PacketGetSceneAreaRspTest map fog/statue/protocol controls, **11/11** (no failures/skips). Test engine times 1.458s pristine, 1.701s candidate focused, 1.716s combined. Log hashes:
- baseline `1daeb1fb487fa66562b0e39290fa18f3619390203244dc206ef987839295a7a5`.
- candidate `09f8db3ac4de6cf194729c0ae8ce36817879b7ac925fb6238b121d605ba473f8`.
- combined `00672aecedb331218227110285a2821c2e97aec44f32d14d325fe26f548cd9dd`.

Production source SHA256 `a40bff8dbe3cb260465386352a7717c2c97272ff9280c5a7098e53bce590a8d1`; test SHA256 `608947c306cafa6f9228d8ab40606997724b15eeb6dc68b18fb8bb3fcd8542c4`. Compiled using Java21 compiler module and official pinned fat jar + JUnit6.1.3. A complete Gradle build and actual Mongo/native client/relog are not verified. No proprietary resources, game client, user's PC, Colab, paid services or permanent save used; no deployment.

Reproducible selected tests:
```sh
./gradlew test --tests 'emu.grasscutter.game.quest.exec.QuestUnlockAreasTest' --tests 'emu.grasscutter.server.packet.send.PacketGetSceneAreaRspTest'
```

## Türkçe

Mevcut yayımlanmış görev eylemi 7212301, sahne 3'te 2,3,4 bölgelerinin birlikte açılmasını istiyor. Eski tek sayılık ayrıştırıcı bu parametrede hata veriyor, hiç bölge açılmıyor. 7103701'in tek bölge 300 (sahne 6) eylemi kontrol olarak kullanıldı. Düzeltme tüm listenin geçerliliğini baştan doğruluyor, tekrarları tekilleştiriyor ve her bölge için mevcut ilerleme yöneticisini çağırıyor. Sis/heykel koşulları, ödül, görev bitirme, eski kayıt veya varlıklara dokunulmadı.

Gerçek Java yürütücü ve oyuncu ilerleme durumu ile orijinal **1/5** → aday **5/5**; altı mevcut paket/sis/heykel testiyle **11/11**, başarısız/atlanmış sıfır. Testler yalnız bulutta, sahte paket/save sınırları olan yalıtılmış oyuncuyla çalıştı. Gerçek istemci, yeniden giriş, Mongo kalıcılığı veya bölge/hikâye tamamlanması kanıtı değildir. Kaynak eylemlerinden bölgesel sahiplik çıkarılmadı. Ayrı deney dalı, kurulmadı.
