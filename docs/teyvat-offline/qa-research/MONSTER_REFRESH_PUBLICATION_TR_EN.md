# Quest group monster refresh: invisible registered member / Görev grubu yenilemesinde görünmez düşman

**QA_ONLY_NOT_DEPLOYED; gerçek istemci doğrulaması gerekli / native client validation pending.**

## TR

- Temel: upstream v7.3.0-16 `277606a80aa9816413410ce2c2fc96864e98065c`, QA6 birleşik kaynak `361c830c75f71339a823f258c0b747e5b1f367ac`; asıl `refreshGroupMonster` metodu upstream ile aynı. QA6 `SceneScriptManager.java` Git blobu `f64b3ca13432475d9f02c348522a7eb11cfd6477` doğrulandı. Diğer bütün QA6 metotları korundu.
- `SceneScriptManager.createMonster` kaynakta eksik MonsterData, devre dışı günlük görev grubu ve aktif olmayan Ley Line grubu gibi durumlarda null döndürebiliyor. `refreshGroupMonster` mevcut aktörleri atlayıp kalan bütün dönüşleri (null dahil) `Scene.addEntities`'e gönderiyor. Bu gerçek çağrı önce kayıt tablosuna ekliyor, toplu appear paketini daha sonra hazırlıyor. Geçerli ilk aktörü kayıt edip sonraki null'da NPE fırlatıyor; istemciye hiç appear gitmiyor. Sonraki yenileme kayıtlı ilk aktörü artık mevcut gördüğü için yeniden yayınlamaz. Baseline fixture kaydı: `Failed refresh: existing config=true, appeared=[]`.
- Aday oluşturulamayan üyeyi yayın listesine koymaz, geçerli üyeleri mevcut gerçek toplu yayın yolundan geçirir, herhangi bir üye eksik/reddedilmiş ise false döndürür. Sonraki yenileme eksik üyeye tekrar erişebilir; önceki üye zaten ilân edilmiştir. Eksik grup veya null monster tablosu güvenli false; gerçekten boş tablo önceki no-op true. Tüm mevcut grup/komisyon/Ley Line admission kuralları ve mevcut aktör kontrolü değişmedi. Yeni spawn izni, görev tamamlama, ödül veya kalıcı save değişikliği yok. Null yaratma sonucu bilerek verilen bir ret ise bunu bypass etmez.
- Gerçek `SceneScriptManager.refreshGroupMonster`, `createMonster`, `EntityMonster`, `Scene.addEntities`, gerçek registry ve `SceneEntityAppearNotify` decode testi; sentetik iki monster metadata satırı, gerçek grup örneği; yalnızca grup bulma ve network broadcast sınırı kontrollü. Focus **1/5→5/5**. Geçerli tüm üyeler + tekrar; önce geçerli sonra eksik (kırmızıdaki görünmez kayıt, düzeltmede gerçek appear ve eksik metadata geri gelince yalnız eksik üye); önce eksik sonra geçerli; tümü yok; unloaded/null/gerçekten boş tablo.
- Geniş panel: aynı 5 + değiştirilmemiş `SceneScriptLifecycleTest`, `FlowGroupTest` ve önceki gerçek cold-defer `ColdMonsterInitDeferTest`: **28/32→32/32**, 0 skip. Soğuk sahne hazır olmasını bekleme ve ayrılırken iptal mevcut davranışı korunuyor.
- Kapsam: kaynakta doğrulanmış gerçek mekanik hatası; gerçek 7.3 görevi, exact Inazuma bulmacası, istemcinin gerçek ekranı, native Lua, Mongo, oyuncu save veya eşzamanlı group refresh test edilmedi. Eksik metadata veya ret sebebi ayrı çözülmeden unavailable üyenin yeniden ortaya çıkması garanti edilmez. Genel Scene.addEntities davranışı değiştirilmedi. Geçerli aktör serialization/registration sırasında başka bir istisna oluşursa tam transaction garantisi değildir. Bir önceki görünmez aktörün canlı save'ini otomatik onardığı iddia edilmez. Kullanıcı PC, Colab, oyun varlığı/ağ indirmesi ve gerçek hesap kullanılmadı.

## EN

The matching v16/QA6 implementation refreshes missing group monsters by passing every `createMonster` result, including null, to `Scene.addEntities`. The real scene registers members before sending the batch appear packet. A valid first member followed by a missing metadata row produces a registration without any notification, then an NPE. A retry skips that already-registered invisible actor. The red fixture records `existing config=true, appeared=[]`.

The single-method fix excludes unavailable entries from the publication list and returns false when any requested missing member could not be created. Valid entries still use the original batched scene path; a later retry publishes only the recovered missing entry. No changed creation policy, force-completion, reward, save, or global Scene behavior. Existing loaded group/current actor checks retained; absent table fails, truly empty group remains a no-op. Intentional creation rejection is never bypassed (actual intentional commissioning rejection is not simulated in the focused fixture; missing metadata is).

The actual Java test executes refresh, actual monster creation, actual scene registration and decoded appear packets using procedural metadata, recording only the group lookup and network boundary. Focus **1/5→5/5**; same broader lifecycle/flow/cold quest refresh panel **28/32→32/32**, zero skips. Real map metadata, native gameplay, Lua, database, concurrency, already-corrupted save repair, other exceptions during registration/publication and actual exact Inazuma puzzle are unverified.

## Reproduce

```sh
./gradlew test --tests emu.grasscutter.scripts.MonsterRefreshPublicationTest --tests emu.grasscutter.scripts.SceneScriptLifecycleTest --tests emu.grasscutter.scripts.FlowGroupTest --tests emu.grasscutter.game.quest.exec.ColdMonsterInitDeferTest
```

Executed with Java 21 compiler module, Lombok 1.18.48, original hierarchy/root `lombok.config` and JUnit standalone 6.1.3; verified upstream release fat JAR SHA256 `63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5`, clean-built QA6 overlay SHA256 `bdb95d6d37a146ca28f442819f525315baa8a41eae1787e06e6da255382c8a8f`. Same compiled tests and classpath, only candidate class directory prepended for green; empty scratch resource dirs. Candidate source SHA256 `5916c96f53f2d06acc1d2e15eb2298a6c06b40f9146d267feff62bde7a475153`. No full Gradle or native client run claimed.
