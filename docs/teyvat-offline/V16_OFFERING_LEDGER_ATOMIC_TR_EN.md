# Offering reward ledger integrity / Sunu sistemi ödül kayıt bütünlüğü

Pristine upstream v7.3.0-16 `277606a80aa9816413410ce2c2fc96864e98065c`, official server JAR SHA256 `63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5`.

## English

Existing OfferingHelper uses QGV plus JSON for levels, JSON `data/offering_levels.json` alone for taken-level reward history. When JSON is unreadable, truncated or malformed, the original loader returns a partial/empty taken set; a surviving QGV level permits a claim even though earlier reward history cannot be established. Malformed taken row can also permit an upgrade payment; the original writes directly truncate the ledger. Cache hits can mask newly corrupted disk history until after a grant.

Patch only OfferingHelper persistence/admission: treat unreadable/malformed known file/row as blocked instead of empty. Validate taken row types, re-read disk history before a payable request even with warm cache, block upgrades and reward claims before debit/grant once unavailable. Retain valid first-run/no-file behavior and the existing levels/QGV/award rules. Save current complete JSON via forced unique sibling temp and atomic replace; no truncating fallback. Preserve other player rows, no migration or new content. If storage fails after a committed grant/upgrade, retain its in-memory state and block later operations in this process. No attempt to undo or replay payments. This is not a transaction spanning inventory, QGV and file; unpersisted operations after a storage failure cannot be guaranteed across restart. A missing first-run ledger is still allowed, so unexplained deleted historical files at startup are a separate ambiguity. Do not restart or repair a failed ledger without checking backups. Directory-fsync power-loss durability is not asserted.

Actual Java tryTakeLevelReward and tryLevelUp, actual file persistence and protobuf responses; synthetic offering/item metadata and recording inventory/save only. New 7 tests include corrupted claim history (original permissible grant, not proof of historical duplicate), malformed row (original payable upgrade), newly corrupted warm cache, deterministic post-grant write failure (original grants another level), valid known-taken reject, valid fresh claim persists and cache reload refuses repeat, other player's row preserved, valid first upgrade retains 50-sigil cost. Two exact pre-existing upstream controls selected from pending73 OfferingRequestTest: TPS stamina restoration plus unknown opcode isolation, not old 7.2 packet-capture tests. Matched **5/9 → 9/9**, zero skips, engine2.433s pristine and1.735s candidate. No native gameplay, actual player rewards, Mongo, save or game-resource data, local PC, paid services, or Colab. No deployment.

Source SHA256 `789ee0491e461f252d01c0c120b49cf34006c130f155bb90b79f65f3d5bbce9e`; test `ac4154a264e4d7a253d33509df3eeecd52354c90a014df73db6bb205f0a52739`; matched baseline log `5d45e77589bedf5b5a53643c68c4f2cb96d7b6c2d9d47620a9a2f25f3b8a3a83`; candidate log `308eb77c865fcafac270746968b8079741edb56cba2151a9d3d24309edfa8bf4`. Java21 compiler module, official JAR, Lombok1.18.48, JUnit6.1.3; full Gradle build not run. 
```sh
./gradlew test --tests 'emu.grasscutter.game.entity.gadget.OfferingLedgerPersistenceTest'
```
The two explicitly selected pending73 controls were executed via JUnit console; no result asserted for unrelated old 7.2 captures.

## Türkçe

Mevcut sunu sistemi seviyeyi QGV ve JSON, alınmış seviye ödüllerini yalnız JSON'da saklıyor. Dosya bozuk/yarım veya alınmış ödül satırı hatalı olduğunda eski kod boş/kısmi geçmiş varsayıyor; QGV seviyesi duruyorsa ödül alımına veya malzeme ödemesine izin verebiliyor. Bellek önbelleği de sonradan bozulmuş dosyayı gizleyebiliyor. Eski yazma dosyayı doğrudan kesiyor.

Düzeltme yalnız OfferingHelper'da: hata varsa ödül/ödeme başlamadan durdur, geçmişi cache durumunda bile yeniden doğrula, sağlam geçmişi atomik kardeş dosya ile değiştir. Geçerli veri ve ödül tutarları, QGV, diğer oyuncu satırları, ilk boş kurulum aynen korunuyor. Disk hatası zaten tamamlanmış bir işlemden sonra gerçekleşirse bellek kaydı kalıyor, daha fazla işlem süreçte engelleniyor. Ortak envanter+QGV+dosya işlemi veya güç kesintisi garantisi yok; kayıp dosya ile ilk kurulum ayrımı halen ayrı belirsizlik. Bozuk geçmiş sıfırlanmıyor.

Gerçek Java isteği, gerçek dosya ve paket yanıtları, sentetik ürün verisi ve kayıtçılarla eşlenmiş **5/9 → 9/9**. Sağlam yeni yükseltme 50 sigil tüketip 10 bırakıyor; geçerli tek ödül cache yeniden yüklemesinden sonra tekrar ödenmiyor. Bozuk geçmiş, cache bozulması ve disk yazma başarısızlığı testleri geçti, mevcut stamina/opcode kontrolleri korundu. Gerçek istemci, oyuncu, Mongo, kullanıcı bilgisayarı, Colab veya oyun kaydı kullanılmadı. Aday kurulmadı.
