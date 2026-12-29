# Authored item cleanup literal-zero compatibility / Görev eşyası temizleme uyumluluğu

Base: pristine upstream v7.3.0-16 `277606a80aa9816413410ce2c2fc96864e98065c`, official server JAR SHA256 `63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5`.

## English
Existing repository metadata `restored_execs_6_5.json` contains 72 QUEST_EXEC_DEL_ALL_SPECIFIC_PACK_ITEM actions across 56 distinct subquests, all with two parameters and exact second literal "0". Fifteen are comma-separated lists; 112 distinct item IDs are named. For example, both 7210323 and 7211223 contain the same `["100798,100799,100800","0"]` action. The original pristine handler rejects every two-parameter call, so these actions silently do not reach the existing material cleanup implementation. No regional attribution or native completion is inferred.

Patch scope: keep the original single list parameter and additionally accept only exact optional second parameter "0". Reject any other flag, null marker, extra parameter or malformed list. Do not infer semantics for other flags. Existing Inventory.removeAllMaterialStacks remains unchanged: validates every item ID as known material before removing, removes only listed material stacks through real inventory notifications, and leaves unrelated items and unsupported item types untouched. No real player inventory or save was accessed. No historical missed cleanup is replayed.

Actual selected JUnit tests on pinned official server classes: pristine **3/4** (authored example produces zero deletion notifications), candidate **4/4**. New positive invokes real QuestSystem registered asynchronous action, drains event executor, and checks actual inventory and three exact deletion notices, unrelated count 7, repeat idempotence. Source item IDs are used with explicitly synthetic material definitions, a packet recorder and save sink; actual proprietary item metadata, native quest behavior, and Mongo persistence are not verified. Negative test rejects all unsupported flags and invalid items before mutation. Two previous upstream tests retained exactly. Engine times 1.668s baseline and 2.445s candidate; zero skips. Java21 compiler module, official fat JAR and JUnit6.1.3. No full Gradle build, no user PC/client/Colab/paid services, no deployment.

Hashes:
- production: `e0aaf6e70c505728d20256d596020526d4fbc2e8ce91066530cd985d481f55dd`
- test: `70a8f7816c0b9e70b52a6cf103677cc9bd17b0762f9d6bf33f42774317dbe0c7`
- original log: `4e0c51003ab15e871389568cfd57195d5c7cd8f010c505622592725ed716040d`
- candidate log: `cd943364dd366994883e94fe70de20a38b9ec489afa805ec88536d691071c5d6`
Reproduce:
```sh
./gradlew test --tests 'emu.grasscutter.game.quest.exec.ExecDelAllSpecificPackItemTest'
```

## Türkçe
Mevcut kaynağın 56 farklı alt görevindeki 72 temizleme eyleminin tamamı ikinci parametre olarak tam "0" içeriyor. Eski kod yalnızca tek parametre kabul ettiği için bu eylemler eşya temizlemeye ulaşmıyordu. Dar düzeltme yalnızca kaynakta görülen bu işareti kabul ediyor; diğer işaretlerin anlamı hakkında varsayım yok. Envanterin bütün malzeme doğrulamaları ve ilgisiz eşyaların korunması aynen duruyor. Geçmiş temizlemeler tekrar oynatılmadı.

Gerçek kayıtlı QuestSystem handler ve envanterle orijinal **3/4** → aday **4/4**: kaynak 7210323 eylemi önce sıfır bildirim, adayda tam üç yetkili test yığını silindi, ilgisiz 7 adet korundu, tekrar silme olmadı. Negatif işaretler ve geçersiz ürünler reddedildi; iki eski kontrol değişmedi. Test ürün verileri sentetik, gerçek oyun malzeme dosyaları veya kayıtları kullanılmadı. Mongo ve doğal oynanış doğrulaması halen gerekli. Bağımsız deney dalı, kurulmadı.
