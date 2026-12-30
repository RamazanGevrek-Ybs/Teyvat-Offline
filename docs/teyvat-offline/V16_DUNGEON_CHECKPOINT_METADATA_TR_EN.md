# Unusable dungeon checkpoint metadata / Geçersiz zindan kontrol noktası

Base pristine upstream v7.3.0-16 `277606a80aa9816413410ce2c2fc96864e98065c`; official server JAR SHA256 `63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5`.

## English

Original DungeonManager.activateRespawnPoint checks point existence and optional matching client type but not whether PointData or its teleport destination is usable. A present invalid row can replace a usable previous checkpoint, or the type comparison throws on null PointData. Original checkpoint getters dereference a point row under an assumption that admission means it will always remain available; a missing row after activation throws before the existing Scene.respawnPlayer fallback. Nonfinite destinations or rotations also pass unchecked. These are verified defensive metadata-boundary defects, not observed native corrupt rows in a particular region.

Patch only DungeonManager: resolve a point with present PointData and finite existing destination before admitting it, preserve the last usable checkpoint when rejecting, re-resolve at respawn; return null for missing/invalid metadata so existing Scene default-location and default-rotation paths are used. No new coordinates invented. Valid position with missing/invalid rotation retains its location and uses existing default rotation. Existing script-vs-client activation semantics, legitimate waypoint/slip resolution and PointData rules unchanged. No retroactive save rewrites, no reward changes. If the existing native/default location itself is unusable this does not repair that separate problem.

Actual source-class JUnit tests with isolated synthetic point metadata, real DungeonManager and Scene.respawnPlayer; TestWorld records resulting transfer arguments and fixture provides authoritative default-location/rotation. Seven new controls (six failing pristine, one positive slip) plus exact two existing DungeonCheckpointRegressionTest controls. Matched **3/9 → 9/9**, zero failed/skipped in candidate. Includes null PointData, missing/NaN destination, metadata removed or changed to infinity after activation, invalid rotation, usable slip origin and previous valid checkpoint retained; original repeated activation ordering and stale death request behavior both pass. Engine3.191s pristine and3.807s candidate. No actual native client movement, resource corpus failures, real Mongo, user PC, assets or Colab. No deployment or full Gradle build.

Source SHA256 `bd2319547b4be49d46c83e089b7b80c058e483a7e6ac1d37e033b7f44bcafa3f`; new test `8b997c05bcf3455cb2cc2b4ffefb8f4f6115b61f3e15223fbcf78605da30a906`; matched baseline log `9382d5883e3e3332623360f50ea2b4e7bae16d1d88e1af7012a6496186178106`; candidate log `39a27a7b4884cdc9a928787899c4ae785ebc15cd1c489720a161ec76edcc8143`. Java21 compiler module + jdk.unsupported + Lombok1.18.48 and JUnit6.1.3.
```sh
./gradlew test --tests 'emu.grasscutter.game.dungeons.DungeonCheckpointMetadataTest' --tests 'emu.grasscutter.game.dungeons.DungeonCheckpointRegressionTest'
```

## Türkçe

Eski DungeonManager kontrol noktası kaydının varlığını ve istemci tipini kontrol ediyor fakat gerçek hedef koordinatını doğrulamıyordu. Boş/NaN hedef geçerli önceki noktayı ezebiliyor; PointData yoksa tip kontrolü, daha sonra satır yoksa respawn getter'ı hata veriyordu. Bu durumlar gerçek Java kodunda üretildi; gerçek bölgede bozuk kaynak satırı olduğu iddia edilmiyor.

Yalnız DungeonManager değişti: mevcut hedef konumu sonlu ve kullanılabilir olmayan yeni kontrol noktası reddedilir, önceki geçerli nokta korunur. Respawn sırasında metadata tekrar doğrulanır; yok veya geçersizse mevcut Scene varsayılan giriş koordinatı/dönüş yönü yolu kullanılır. Yeni konum uydurulmadı; geçerli slip waypoint konumu, istemci/script tip davranışı ve PointData değişmedi. Geçerli konum ama hatalı dönüş varsa yalnızca dönüş fallback'i kullanılıyor.

Gerçek sunucu DungeonManager ve Scene.respawnPlayer seçiminden, yalıtılmış sentetik metadata ve transfer kayıtçısıyla eşlenmiş **3/9 → 9/9**, atlanan sıfır. Mevcut iki kontrol de geçti. Gerçek istemci hareketi, oyun kaydı, Mongo veya bölge kaynakları doğrulanmadı. Kullanıcı bilgisayarına, oyununa, Colab'a ve mevcut save'e dokunulmadı; bağımsız aday kurulmadı.
