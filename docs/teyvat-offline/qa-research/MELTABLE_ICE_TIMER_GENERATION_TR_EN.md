# Eriyen buz: aynı konumun yeni kırılmasına ait zamanlayıcı / Meltable ice timer generation

**Durum / status: QA_ONLY_NOT_DEPLOYED; gerçek istemci kabulü yok / no native client acceptance.**

## TR

- Kaynak: upstream v7.3.0-16 `277606a80aa9816413410ce2c2fc96864e98065c`, birleşik QA5 `ba364128bdb65678dd460a1c1612396f025ebb51`. `MeltableIceHelper.java` iki kaynakta aynı Git blobu `ae3b32059de6ad626ef99afeabc8f7daef0d11ad`. QA5 overlay'i bu sınıfı değiştirmiyor.
- `EntityGadget.onDeath` yerleşimin config numarasını grup ölü-varlık kümesine ekledikten sonra gerçek helper'ı çağırıyor. Helper'ın mevcut açık-dünya iki varyantı için 10 saniyelik yeniden donma varsayımı değiştirilmedi. Grup yenileme aynı config konumunda yeni aktör yaratabilir; `SceneScriptManager.loadGroupFromScript` kayıtlı grup örneğini de yeniden kullanabilir. Eski callback yalnızca o anda aktörün mevcut olup olmadığına bakar; yeni aktör de kırılmışsa onun ölü işaretini eski zamanlayıcı temizleyip yeniden buz oluşturur.
- Aynı konumun en son kırılışı için ayrı, sahneye göre sınırlandırılmış ve config/grup anahtarlı token. Sadece son callback ölü işaretini kaldırıp mevcut oluşturma yoluna geçebilir. Yeni zaman/süre, ödül, script, görev sonucu yok; gerçek işlevdeki mevcut tür filtresi, yüklü grup ve mevcut aktör kontrolleri korunuyor. Zayıf sahne anahtarı, sahne/aktör referansı tutmayan değerler; başarılı callback kayıt temizliği. Eski callback'ler kendi vadesinde etkisiz çıkar.
- Gerçek Java helper ve gerçek `ServerTaskScheduler.runTasks`, sentetik metadata ve gerçek scene/group nesneleri; gadget yaratma/ekleme sınırında kayıt alınır. Aynı grup örneği ve aynı config'in yeniden oluşturulup 5 saniye sonra tekrar kırıldığı fixture, eski callback'in 10. saniyede (yeni kırılıştan yalnızca 5 saniye sonra) buz ürettiğini gösteriyor. Aday yalnız yeni 10 saniye sonunda yaratıyor. Kontroller: normal 10 saniye, bağımsız konumlar, yükü kaldırılmış grup, yeniden donmayan sentetik puzzle, mevcut aktörü çift yaratmama.
- Eşleşen QA5 gerçek overlay + upstream JAR: odak **4/5 → 5/5**. Geniş panel (aynı 5 + değiştirilmemiş `SceneScriptLifecycleTest`, `SceneGroupScriptGadgetDeathTest`, `FlowGroupTest`): **28/29 → 29/29**, 0 skip. Tek kırmızı yeni kuşağın eski callback ile erken dönmesi; bütün kontroller geçti.
- Bu, gerçek oyun bölgesinde gözlenmiş hata, Inazuma taş bulmacasının kök nedeni veya gerçek kaynaklarla denenmiş görev değildir. Native grup yenileme, iki gerçek kırma, yeniden giriş, 10 saniye görsel/etkileşim, aynı anda packet/tick sınırı ve gerçek Lua/DB henüz doğrulanmadı. Token kontrolü scheduler nesnesinin seri callback sırasını test eder; paralel yaratma/ölüm işlemlerinin atomic transaction garantisi değildir. Özgün 7.1 fallback'in 7.3 kaynaklarında hangi gruplarda gerektiği bilinmiyor.
- Kullanıcı cihazı, Colab, oyun istemcisi, oyun kaynakları, save, gerçek hesap ve ücretli hizmet kullanılmadı.

## EN

- Matching source blob is unchanged between upstream v16 and QA5. Existing death handling marks the config dead, then calls the 10-second refreeze fallback on two named world-ice variants; group refresh can recreate a placement and cached group identity can remain unchanged. Old callback checks only current absence; if the new placement was also shattered, the obsolete timer clears its dead marker and refreezes it before its own delay.
- Latest-generation token per scene/group/config invalidates previous callbacks without changing existing delay, type, loaded-group or present-entity checks. No additional reward, scripted transition, completion or unlock. Weak scene keys with values containing no scene/gadget references. Older tasks exit when their own due time arrives, and the latest callback removes its entry.
- Actual helper + scene scheduler and real scene/group objects; procedural metadata, recorded creation/publication boundary. One matched old-generation timing failure reproduced; focused **4/5 → 5/5**; expanded lifecycle/gadget death/flow **28/29 → 29/29**, zero skips. The old task would restore the refreshed, recently shattered object, after only half its latest cooldown; candidate waits the full delay. Controls unchanged.
- No real game client, resource scripts, Mongo, native concurrency, actual relog, or specific 7.3 map placement exercised; this is not a claim of solving a known Inazuma puzzle. The existing fallback's actual 7.3 applicability still needs native evidence. No user machine, game download, save or paid services touched.

## Reproduce

In a normal licensed checkout with the pre-existing Java dependencies and test fixture environment:

```sh
./gradlew test --tests emu.grasscutter.game.entity.gadget.MeltableIceTimerTest --tests emu.grasscutter.scripts.SceneScriptLifecycleTest --tests emu.grasscutter.game.world.SceneGroupScriptGadgetDeathTest --tests emu.grasscutter.scripts.FlowGroupTest
```

This execution used Java 21 compiler module and JUnit standalone 6.1.3 against verified existing upstream fat JAR SHA256 `63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5` and rebuilt QA5 overlay SHA256 `49d9e00a2ef275c7953f985eec21548c374281a2f317692aac4c5b8641d28753`. Candidate source compiled with `-proc:none`; same test binary and classpath except added candidate class directory in green. Empty scratch resource dirs; no Gradle full build or actual client test claimed. Source SHA256 `487fd527fec0a8ae93bcb051f843f10732ed5df418c91976d112ac61c0f9fe4b`.
