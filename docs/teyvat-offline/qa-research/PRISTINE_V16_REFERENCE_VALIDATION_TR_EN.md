# Pristine upstream v7.3.0-16 reference validation / Orijinal referans doğrulaması

## TR
**Sonuç:** orijinal v16 kaynak ve yayın JAR'ı doğrulandı; bağımsız salt okunur bulut referansı hazır. Kullanıcı bilgisayarı, oyun istemcisi, gerçek hesap/kayıt, Mongo, Colab veya ücretli hizmet kullanılmadı. Bu rapor/test dalı dışında hiçbir kaynak yayımlanmadı; pristine referans dalı değiştirilmedi.

- Commit: `277606a80aa9816413410ce2c2fc96864e98065c`, tree `7269244642983a21f9da90b0d409d1d5c1c05df4`, parent `d39e7352260b8962eec408096401da895a0aa840`.
- Önceki bulut arşivinden resmi [v16 release](https://github.com/propanisen/Grasscutter/releases/tag/v7.3.0-16) JAR: 129448489 byte, SHA256 `63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5`, önceden resmi asset API ile eşleştirildi; bu kontrolde yeniden hash ve ZIP CRC taraması: 50961 entry, 0 hata. Manifest main Grasscutter, commit metadata gömülü değil; revision bağlamı release/tag ve resmi artifact kaydından gelir.
- Kaynak: önceki partial clone'da eksik 46 kod/doküman blob'u, biri ayrı, kalan 45 tek ağ çağrısı ile getirildi; oyun varlığı, yeni kaynak paketi veya istemci indirmesi yok. Export sonrası archive'ın üç Windows script EOL dönüşümü Git blob'una geri çevrildi. 8136/8136 Git blob SHA-1 birebir, 132105225 byte, 0 hata; salt okunur yapıldı. Ayrı deney dizininde test, pristine kaynak değişmedi.
- Java21.0.13.1, compiler module source/target21, mevcut JUnit6.1.3 SHA `e62b96ac475dbcde8599ea905d088f65d90778f86e259b856a49fa5c4ea256ec`. Üretim sınıfları **resmi JAR'dan**, testler ve fixture'lar pinli pristine kaynaktan derlendi. Tam Gradle derlemesi değil; resource-requiring testler çalıştırılmadı.

### Gerçek çalıştırma: 45/45, 0 failed/skipped, 13 container
35 önceki pristine Theater, 2 pristine DungeonPlayerReady, 8 yeni bağımsız kontrol. Son test motor süresi 4.068s. Yeni test:
- Dungeon1009 koşulunun point22 beklemesine karşın 1009/113 de **pristine matcher** tarafından true, 1009/22 ve yalnız1009 true; farklı dungeon false. [ContentEnterDungeon](https://github.com/propanisen/Grasscutter/blob/277606a80aa9816413410ce2c2fc96864e98065c/src/main/java/emu/grasscutter/game/quest/content/ContentEnterDungeon.java) yalnız ilk parametreyi karşılaştırır; [DungeonManager](https://github.com/propanisen/Grasscutter/blob/277606a80aa9816413410ce2c2fc96864e98065c/src/main/java/emu/grasscutter/game/dungeons/DungeonManager.java) yalnız dungeon ID yollar. Bu gerçek class davranışı, tam quest/dungeon yürüyüşü değil.
- Synthetic raw token1770/1881: gerçek `HandlerEnterSceneDoneReq` farklı raw token'la LOADED durumuna geçiyor ve ilk packet send'e ulaşıyor; test orada bilinçli duruyor, gerçek scene spawn/ack/full handshake doğrulanmadı. Ayrı gerçek `Player.acknowledgePostEntry` farklı token'ı reddediyor, eşleşeni kabul ediyor. Ready handler payload'u okumuyor, Init ve Done parse ediyor ama token'ı eşleştirmiyor; Post handler scene eventleri ve response'u final token ack öncesi işler. Bu source audit, full native test değil. Native log analizi ayrıca 26/26 gözlenen evre ve farklı raw token değerlerini raporladı; bu testin 1770/1881 değerleri tamamen sentetik. Native capture ile test sonucu karıştırılmadı; raw log veya gerçek oyuncu kimliği paylaşılmadı.
- Respawn yalnız null-player fallback ayrı kopya testi; gerçek ölüm/boğulma/düşme/waypoint pipeline'ı test edilmedi.
- Ordinary SCENE_ROOM local offered point near admits, far rejects: pristine PASS ve eski integration class da PASS.
- **Cross-room active quest regression:** synthetic active quest with external point absent from current room: pristine admits exact point, rejects wrong; old theater integration `DomainDungeonHelper` class-only overlay (SHA256 `fe877575f879f0ee5525102abdf37d51995b5e13b8e9dd946fd1f50e21a1fe7e`, previously compiled from Stage5e variant) same exact control failed, 0/1, exit1 with unknown point. Source difference is upstream SCENE_ROOM alongside SCENE_DUNGEON in active-quest exception. Restoring exact upstream class is appropriate for this narrow regression. No Durin native test or deployment.

### Reproduce (already verified official JAR and JUnit, isolated empty runtime)
```sh
# $P = pristine source src/test/java; $D = existing verified artifacts;
# $T = separate scratch test output; copy this report's new test source into $T.
mkdir -p "$T/classes" "$T/runtime"
cd "$T/runtime"
java --add-modules jdk.unsupported -Xmx2g -m jdk.compiler/com.sun.tools.javac.Main \
  -source 21 -target 21 -cp "$D/upstream-7.3.0-16.jar:$D/junit-platform-console-standalone-6.1.3.jar" \
  -sourcepath "$P" -d "$T/classes" "$T/OriginalV16ReferenceBehaviorTest.java" \
  "$P/emu/grasscutter/game/dungeons/DungeonPlayerReadyTest.java" \
  $(find "$P/emu/grasscutter/game/theater" -name '*Test.java')
java -Xmx2g -jar "$D/junit-platform-console-standalone-6.1.3.jar" execute \
  --class-path "$D/upstream-7.3.0-16.jar:$T/classes" --scan-class-path="$T/classes" \
  --include-classname='.*(OriginalV16ReferenceBehaviorTest|DungeonPlayerReadyTest|Theater.*Test)' --details=tree
```
For the differential room test against the prior candidate, put only the preserved prior class in an isolated overlay directory before the pristine JAR on the JVM classpath, then select the cross-room method. Never use the live server classpath or DB.

## EN
Pristine source tree verified 8136/8136 exact blobs, made read-only. Previously downloaded official binary hash and ZIP CRC reconfirmed. Focused actual JUnit 45/45 against untouched official JAR: 35 existing Theater, two existing DungeonReady, eight new controls. No native client, actual save, real Mongo or full build. The original matcher ignores the point when comparing dungeon IDs, and original Done handler sets LOADED before the first outgoing packet despite deliberately differing synthetic raw token; separate post-ack method still checks exact token. Native observations are separately supplied by the local trace reviewer, not reproduced here. An active quest can enter the exact external point from a room in pristine, while the previously integrated class incorrectly rejects it: 1/1 pristine versus 0/1 prior overlay. Ordinary room-local entry remains valid in both. The finding supports restoration of the exact v16 helper, not a full gameplay certification. Null fallback respawn tested only, not actual death. No production changes or deployment.
