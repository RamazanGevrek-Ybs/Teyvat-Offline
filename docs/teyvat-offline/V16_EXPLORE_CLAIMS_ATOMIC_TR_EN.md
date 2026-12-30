# Exploration fallback claim history / Keşif fallback kayıt bütünlüğü

Base pristine upstream v7.3.0-16 `277606a80aa9816413410ce2c2fc96864e98065c`; official server JAR SHA256 `63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5`.

## English

ExploreClaims is used by existing NodKraiExploreSpawnHelper for synthetic exploration fallback points when authored/scripted objects are absent. Its history is not proof of complete native exploration. No fallback or reward was added/enabled by this change. In pristine v16, unreadable/truncated JSON becomes an empty object, so previously used fallback points can be considered unclaimed. A syntactically valid but malformed row can throw after loaded=true and leave partial state. The file write directly truncates the previous history before finishing, and failures only log a warning.

Patch: parse current and shared legacy histories into temporary state; no damaged partial history is admitted, block fallback claims if history is unknown/corrupt, leave existing bytes untouched. Valid files/missing first-run files, per-player isolation and legacy shared entries retain their behavior. New valid history writes to a unique sibling temp, forces content then atomically replaces target; no non-atomic truncate fallback. Clean temporary files. If writing fails after the caller already granted reward, retain current in-memory consumed marker and return the same admission result, then suspend further fallback claims in this process. This does not make reward+ledger transactional and cannot guarantee recovery of an unpersisted reward after restart, especially if storage fails. It does not guarantee power-loss durability of directory metadata, nor gate already existing native objects/previously spawned entities. Operator should preserve and repair/restore corrupt files before re-enabling fallback. No silent file replacement/reset.

Real actual ExploreClaims file-backed tests using JUnit TempDir only. Matched pristine **3/7 → 7/7**, zero skips. Five new tests cover truncated current file, valid JSON malformed key, damaged shared legacy, deterministic I/O failure (directory target after valid empty load), and successful atomic round-trip with old bytes and per-player isolation preserved; two unchanged original controls. Candidate engine1.554s, original1.913s. Existing valid first load and writes pass, temp absence checked. This did not run a native game or real reward path/production storage/Mongo. No protected data, user PC, local internet, Colab, paid service or permanent save accessed. No deployment.

Hashes: production `db25bab41fe5be3b2b07e91187d99181085adc1f9d8a866b53842ebb2acba016`; new test `0f6f6720c511c07621695914216036b74e8ae6fa8878665b513c2e9214890377`; baseline log `0fc8ee8cc6763275eb500c9bd5d347c9c99d66ab2952b471d563d5e633c22cb8`; candidate log `8f7025b349fc95c1bec10c8c5d91aaa9994e8bd461c47a54112a5eb2aca72b23`. Java21 compiler module/pinned official jar/JUnit6.1.3; full Gradle build not run.
```sh
./gradlew test --tests 'emu.grasscutter.game.world.ExploreClaimsPersistenceFailureTest' --tests 'emu.grasscutter.game.world.ExploreClaimsTest'
```

## Türkçe

ExploreClaims mevcut sentetik keşif fallback noktalarının tüketim geçmişidir; doğal keşif tamamlanması kanıtı değildir. Yeni fallback/ödül eklenmedi veya açılmadı. Eski v16 bozuk veya yarım JSON'u boş geçmiş sayıyor; bazı hatalı satırlarda ilk yüklemeden sonra kısmen dolu geçmiş kalabiliyor. Yazma önceki dosyayı doğrudan kesiyor. Yeni kod eski veya oyuncuya özel kayıt bozuksa bütün fallback'i güvenli biçimde bloke eder, mevcut baytları değiştirmez. Geçerli dosya aynı biçimde okunur; yeni yazma geçici kardeş dosyada tamamlanır ve atomik taşınır. I/O hatası sırasında zaten ödenmiş mevcut hakkın bellek kaydı korunur, bu süreçte daha fazla fallback durur. Ödül ve dosya işleminin ortak veritabanı işlemi olduğu veya disk hatasından sonra restart garantili olduğu iddia edilmiyor. Daha önce oluşmuş nesneler ve doğal oyun kaynakları bu sınıfla denetlenmez. Bozuk dosya yedekten güvenli onarılmalı.

Gerçek dosya tabanlı sınıf, tamamen geçici test dizinlerinde eşlenmiş **3/7 → 7/7**, atlanan yok. İki eski kontrol, geçerli veri geri okuma, oyuncu ayrımı, eski ortak geçmiş ve geçici dosya temizliği geçti. Gerçek kullanıcı kaydı, native istemci, oyun verisi, gerçek ödül işlemi, Mongo veya ücretli kaynak yok. Bağımsız aday kurulmadı.
