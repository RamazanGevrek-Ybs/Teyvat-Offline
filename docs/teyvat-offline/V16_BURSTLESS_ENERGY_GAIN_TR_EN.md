# Burstless avatar elemental energy gain / Patlama becerisi olmayan karakterin enerji kazanması

Base pristine upstream v7.3.0-16 `277606a80aa9816413410ce2c2fc96864e98065c`, official JAR SHA256 `63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5`.

## English

Upstream EntityAvatar.GetEnergyProp already documents Beyond/trial avatars with no burst and guards clearing/consumption when depot or burst skill is absent (existing BurstlessAvatarEnergyTest). The separate gain methods do not enforce that contract: missing skill depot throws in scalar quest-energy, reason/particle, flat normal-attack, and ability energy gain, and a depot with no burst but element None can create positive wind energy, save and packet because None maps to wind and scalar gain permits max=0. This is a reproducible common server mechanic defect, not native client replay of an actual combat encounter.

Patch introduces one elementalEnergyType guard used by the three gain entrypoints. Missing depot, burst-skill data or element results in a no-op (scalar false), before state/packet/save. Valid elemental gain and existing special ability bar exclusion remain unchanged; no new grant or resource, no changes to energy cost, particle probabilities, special-energy calculations, or player save. Does not claim to fix all other callers that dereference absent metadata before entering these methods.

Exact official Java classes plus isolated actual Avatar fight map and real EntityAvatar gain methods, with saved-state and scene packet recording sinks. New tests independently exercise four gain invocation shapes. Pristine **4/6**, candidate **6/6**, zero skip. The original throws for all four missing-depot paths and writes fake property/packet/save for the missing-burst None depot. Candidate no-ops; normal Fire fixture energy 10→15→25→60 cap, correct save count; existing special ability skip unchanged. Two prior death/consumption controls retained. Final candidate engine1.657s. No proprietary metadata, client, actual player, Mongo, user PC, Colab, paid services, or deployment. No full Gradle build. Actual compiler: Java21 module `--add-modules jdk.unsupported -m jdk.compiler/com.sun.tools.javac.Main`, official JAR, Lombok1.18.48; JUnit6.1.3.

Hashes: production `afc465dff3ba14972ea7c028c3515e39342434a064245ea745b8f2c2410dfc15`; new test `ea54fe573d693927a96aaaa95fd445d99e6076115bff5567b4189f23e2dd6ce5`; matched baseline log `f7118e97d6831aea39ef87798443e6bd65c64872a7911c590705e0e94a970550`; candidate log `563cc54622ab374aa41c995cd9976820cf034d95a20dd680f92123e3c8fb3d0e`. 
```sh
./gradlew test --tests 'emu.grasscutter.game.entity.BurstlessAvatarEnergyGainTest' --tests 'emu.grasscutter.game.entity.BurstlessAvatarEnergyTest'
```

## Türkçe
Orijinal v16 kodu bazı deneme karakterlerinde burst/enerji skill kaydı bulunmadığını zaten biliyor ve enerji tüketme/temizlemeyi koruyor. Ancak kazanım yolları bu kontrolü yapmıyor. Eksik depot ile dört giriş biçimi NPE veriyor; burst satırı olmayan None karaktere scalar çağrı sahte rüzgâr enerjisi, save ve paket oluşturabiliyor. Üç gerçek kazanım yoluna dar metadata kontrolü eklendi. Mevcut elemental/special davranış, enerji maliyeti veya üretim miktarı değiştirilmedi.

Gerçek Java EntityAvatar ve Avatar durumuyla eşlenmiş **4/6 → 6/6**, atlanan yok. Normal Fire kontrolü 10→15→25→60 üst sınırına ulaştı, save/paket ölçüldü; mevcut özel enerji hariç tutma ve önceki ölüm/tüketim testleri geçti. Yapay metadata ile test save/paket kayıtçısı kullanıldı; gerçek oyun karakterinin savaşı veya Mongo kalıcılığı henüz doğrulanmadı. Kullanıcı bilgisayarı, oyun kaynakları, Colab, gerçek save veya ücretli hizmet yok. Aday kurulu değil.

## Deferred source findings / Ertelenen kaynak bulguları
Read-only authored accept-condition inventory also finds 11 QUEST_COND_DAILY_TASK_START conditions (three 3-argument rows, eight 5-argument rows), no current handler or event dispatch. Exact native assignment/start semantics and eligible daily resources are unavailable; do not substitute active-board membership or bypass the gate. Likewise no new guess was made about multi-area weather-gadget semantics. These require separate evidence and are intentionally not implemented.
