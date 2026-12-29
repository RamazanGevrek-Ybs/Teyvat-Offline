# Dynamic group registration persistence / Dinamik görev grubu kayıt bütünlüğü

## English

Base: pristine upstream 7.3.0-16 `277606a80aa9816413410ce2c2fc96864e98065c`, official server JAR SHA256 `63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5`. No game client, raw game resources, native play, production database or permanent save were accessed.

The existing `restored_execs_6_5.json` includes a repeated Sumeru registration: 300301 and 300306 both register group 133302057 in scene 3. Across that versioned metadata file alone, `QUEST_EXEC_REGISTER_DYNAMIC_GROUP` occurs 1,906 times in 1,563 distinct subquests. This is a potential exposure count, not verified gameplay failure count. Original `ExecRegisterDynamicGroup` loads the group then unconditionally appends its initial suite; unlike the neighboring `ExecRegisterDynamicGroupOnly` it neither preserves an existing explicit override nor calls parent.save after a newly successful registration. A duplicate can leave both the desired suite and a stale initial suite in the persistence list. The patch uses the already existing `GameMainQuest.rememberRegisteredGroup` method, which retains the existing scene/group entry, and saves only whenever a new row is added. Native group loading still executes each time; negative results and Amber-specific handling remain unchanged. Historical duplicate rows are not repaired or deleted.

Evidence: the same new five tests execute the original or patched real Java handler and real GameMainQuest list. The scene group loader and parent save call are controlled fixture boundaries; they do not claim native world loading, database writes, real quest completion, or relog. Baseline 1/5 passed, 4 failed (two missing save callbacks, two duplicate rows); baseline engine 3.305s, log SHA256 `dfc709c8cfc8aa87a0fdbcfbd021d89b113272e39142909b4cd412c4d1b5fa19`. Candidate 5/5 plus exact upstream three NativeQuestContinuationTest cases = 8/8, 0 skipped or failed, engine 2.184s, log SHA256 `f02265afa9a31236040a26d51b10930f5e90c2e9bff532aabd79bc989632d1d2`. Production Java SHA256 `ca274d0688c429124088b45f4c1323022932220064b8cee4019813035ac90617`, test SHA256 `f380cf02c9783be68f5baec4738f96d9715e0b7361e1e32b3a7155726c683d27`. Java21 compiler module, pinned official jar, existing JUnit 6.1.3, no full Gradle build. 
Reproduce with existing Gradle test dependencies:
```sh
./gradlew test --tests 'emu.grasscutter.game.quest.exec.QuestDynamicRegistrationPersistenceTest' --tests 'emu.grasscutter.game.quest.NativeQuestContinuationTest'
```
Future native acceptance: a fresh isolated test account, two actual registrations for the same group, a verified explicit suite transition between them, restart/relog and exact prior suite observed. Do not force completion. No deployment.

## Türkçe

Sabit orijinal v16 kaynağında Sumeru 300301 ve 300306 aynı 3/133302057 grubunu yeniden kaydediyor. Önceki kod başarılı her kayıt için ilk suite satırını koşulsuz ekliyor, yeni kaydı ayrıca save etmiyordu. Açık suite değişikliği ile ilk suite birlikte kalabiliyordu. Mevcut `rememberRegisteredGroup` sözleşmesi kullanılarak tek sahne/grup satırı ve mevcut override korunuyor; yalnız yeni kayıt eklenirse parent save çağrılıyor. Grup yüklemesi, geçersiz/missing grup sonucu ve Amber özel davranışı değişmedi. Eski yinelenmiş kayıtlar değiştirilmiyor.

Gerçek Java handler + GameMainQuest liste testinde orijinal **1/5**, aday **5/5**, mevcut üç kontrolle **8/8**. Tüm testler bulutta çalıştı, test suite özel yapay yükleyici ve save sayacı kullandı; Mongo yazımı, gerçek relog ve doğal istemci ilerleyişi henüz doğrulanmadı. Kaynakta 1.906 kullanım 1.563 farklı alt görevde bulunuyor; bu sayı oynanışta kanıtlanmış hata sayısı değildir. İstemci, oyun varlığı, kalıcı kayıt, Colab veya yerel bilgisayar kullanılmadı. Ayrı dal, kurulmadı.
