# Authored quest timer initialization / Görev zamanlayıcısı başlangıcı

Base pristine upstream v7.3.0-16 `277606a80aa9816413410ce2c2fc96864e98065c`; official server JAR SHA256 `63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5`.

## English
Read-only inventory of three versioned `restored_execs*.json` files found 12 QUEST_EXEC_INIT_TIME_VAR actions, all with exact trailing literal "0". Eleven request slot 0 (for example 7320908); one requests slot 1 (7107802). The original handler insists on exactly one parameter, so the actual restored actions are rejected. It also dereferences a null parameter array. This is distinct from game time lock and does not establish any native regional/story completion.

Patch only the arity guard to accept the legacy one-argument form and exact optional second "0", reject null/unsupported flags and extra parameters before touching the existing timer logic. Do not infer alternate second-flag meanings. No timer units, world clock, timer slots, deadline conditions, quest state or progression behavior changed. Existing GameMainQuest.initTimeVar retains its own bounds, world and save semantics.

Actual JUnit real registered async QuestSystem handler, actual GameMainQuest timer array and active-timer-index rebuild, TestWorld and in-memory save recorder. The two exact source action shapes originally leave the selected slot unset; now initialize the intended slots, preserve all other slots, produce exactly a save call and recover the active index from quest state. Legacy single parameter control passes. Unsupported and null inputs reject cleanly. Six unchanged upstream QuestTimeVarTest and ExecClearTimeVarTest controls included. Focused pristine 1/4; matched combined **7/10 to 10/10**, zero skips; engine1.563s →1.656s. No actual native account, real Mongo save/reload, game client, assets, user PC or paid/Colab service; no deployment.

Hashes:
- production `6abbcb5a1fd31ff6680d747980553c624dd8ab2f44a6296d18c5cb343ef09212`
- test `26c6f2a0b0f0311ece71a8783b22d3fcb35aa90dae5cf22a987f4c0d814d4069`
- matched baseline log `8c4c3190a5113cf8ef65554459b3ce72144c150646750428db00d0500eb7d8b9`
- matched candidate log `6edacf4be7845b5b42d010dc842ffbd790d58e95caaaf7c2f8c5351823ce37f5`.

Java21 compiler module, pinned official JAR and JUnit 6.1.3; full Gradle build not run. Reproduce with dependencies:
```sh
./gradlew test --tests 'emu.grasscutter.game.quest.ExecInitTimeVarAuthoredTest' --tests 'emu.grasscutter.game.quest.QuestTimeVarTest' --tests 'emu.grasscutter.game.quest.exec.ExecClearTimeVarTest'
```

## Türkçe
Kaynak dosyalarındaki 12 zamanlayıcı başlatma eylemi ikinci parametre olarak tam "0" içeriyor; 11'i slot0, biri 7107802 slot1. Eski tek argüman koşulu tüm bu eylemleri reddediyor. Düzeltme yalnızca bu kaynakta kanıtlanan ikinci sıfırı kabul ediyor; mevcut zamanlayıcı hesaplama, oyun saati, slot sınırları, save ve süre şartları aynen kalıyor. Diğer parametreler doğrulanmış olmadan kabul edilmiyor.

Gerçek kayıtlı Java görev yürütücüsü, gerçek görev zamanlayıcı dizisi ve aktif sayaç indeksinin yeniden kurulmasıyla iki kaynak örneği doğrulandı. Eski seçilen slot hiç başlamıyordu; aday doğru slotu başlatıyor, diğerlerini değiştirmiyor, save çağrısını kaydediyor ve indeks yeniden kurulabiliyor. Altı önceki test dahil eşlenmiş **7/10 → 10/10**, atlanan sıfır. Kaydetme işlemi test sayacı; Mongo kalıcılığı, gerçek relog/istemci veya hikâye bitişi kanıtı yok. Bağımsız aday kurulmadı.
