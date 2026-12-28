# Aşama 4: Story Walk ortamı ve kaynak kullanım yetkisi denetimi (TR)

**Durum: Gerçek kaynak kullanım yetkisi/kökeni doğrulanamadığı için ENGELLİ; tam Story Walk çalıştırılmadı.** 28 Aralık 2026 tarihinde kaynak kodu, belgeler, public yayın metadatası ve yayıncı uyumluluk belgeleri incelendi. Oyun istemcisi, oyun varlığı, kaynak paketi, sızdırılmış betik, anahtar, özel save, kullanıcı bilgisayarı, ücretli hizmet veya Colab kullanılmadı. Bu denetimde ağır derleme başlatılmadı. Önceki sentetik/birim testleri ayrı kanıt olarak korunur.

## 1. Tam kaynak ve kaynak paketi revizyonu

| Kalem | Gözlenen referans | Kanıtın kapsamı |
|---|---|---|
| Grasscutter upstream sunucu | `v7.3.0-15`, `d39e7352260b8962eec408096401da895a0aa840` | Bu denetimin sabit kaynak revizyonu. [LICENSE](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/LICENSE) GPLv3. |
| Kaynak deposu metadatası | Main ref `1e8446f7083940bdb4bc3eaf4ce08623e99c695b`, 28 Aralık 2026 [ref API](https://api.github.com/repos/propanisen/Grasscutter-Resource/git/ref/heads/main) ile gözlendi | Anlık HEAD gözlemi, eski upstream yürüyüşün aynı paketi kullandığının ya da yetkili/uyumlu olduğunun kanıtı değil. |
| Yayıncı beyanı kaynak tabanı | 7.2 tabanı + 7.3 Excel/görev/yaratık/karakter/silah güncellemeleri | 7.3 güncellemesinde yeni scene script yok, yeni TextMap yalnız Çince. |
| Önceden içe aktarılan açık dünya grupları | Upstream köken belgesine göre `aab9c5df` revizyonu (13 Aralık 2026), 6.934 grupta 11.474 Lua/sahne dosyası ve ek grup girdileri | Birçok grubun tetikleyici/mantığı olmadığını, eksik hikâye sahnelerini düzeltmediğini yayıncı belirtiyor. Yalnız metadata incelendi, dosyalar alınmadı. |
| Geçmiş Story Walk | Upstream belgesi, tam koşu kaynak paketi ve MongoDB/build sürümünü immutable olarak kaydetmiyor | Aynı ortam birebir yeniden üretilemiyor. Bugünkü main HEAD'i geçmiş baseline sayamayız. |

Kaynak README, MIT lisans metni ve köken belgesi gözlenen SHA'da okundu; main'den okunan belge içerikleri birebir eşleşti. Tam kaynak ağacı **clone/indirme yapılmadı**. [Sabit README](https://github.com/propanisen/Grasscutter-Resource/blob/1e8446f7083940bdb4bc3eaf4ce08623e99c695b/README.md), [lisans](https://github.com/propanisen/Grasscutter-Resource/blob/1e8446f7083940bdb4bc3eaf4ce08623e99c695b/LICENSE) ve [köken belgesi](https://github.com/propanisen/Grasscutter-Resource/blob/1e8446f7083940bdb4bc3eaf4ce08623e99c695b/docs/open-shen-scripts.md) bağlantıları dokümantasyon referansıdır, kaynak indirme önerisi değildir.

## 2. Kullanım hakkı ve köken kapısı

- Sunucu README ve LICENSE GPLv3 olarak açıkça tanımlıyor. [build.gradle](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/build.gradle) POM yayın bölümünde Apache 2.0 ibaresi kalmış; metadata tutarsızlığı yeni hak tanımaz. Kod katkısında upstream lisans/atıf korunur.
- Kaynak deposu geri kalan dosyalar için MIT, içe aktarılan betikler için AGPLv3 bildiriyor; alttaki oyun verilerinin kendi hak sahiplerine ait olduğunu da söylüyor. 7.2 kaynak manifesti bazı dosyaların birebir kopyalandığını belirtiyor. Üçüncü taraf depo lisansı, oyun hak sahibine ait verileri veya kamuya açık olmayan sunucu betiklerini lisanslama yetkisini tek başına kanıtlamaz.
- [Resmî Genshin Kullanım Koşulları](https://genshin.hoyoverse.com/en/company/terms) oyun içeriği, kod ve verilerin korunduğunu, yetkisiz kopyalama/kullanımın sınırlandığını belirtiyor. Meşru istemcinin sahibi olmak kamuya açık olmayan sunucu içeriğini çıkarıp kullanma izninin kanıtı değildir. Ticari olmayan fan projesi olması da kendiliğinden yetki sağlamaz. Bu mühendislikte izin kapısıdır, hukuki karar değildir.
- Tam karışık kaynak paketinin bizim kullanımımızı kapsayan yayıncı izni doğrulanamadı. Sızdırılmış veya doğrulanmamış dosyalar alınmadı; sızdırılmış kaynak bağlantısı paylaşılmadı.
- **Karar:** paket indirme, istemci dosyalarından çıkarma, oyun metin/sahne/betik/anahtar kopyalama veya mirror yok. Kullanılacak gerçek setin yasal kökeni ve kullanım izni bağımsız belgelenmeli. Tam uyumlu ve izinli set bulunamazsa Story Walk engeli devam eder; özgün sentetik fixture'larla açık kaynak mühendislik sürdürülebilir.

## 3. İki Story Walk testinin gerçek gereksinimleri

Sabit kaynaklar:

- [StoryWalkTest.java](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/src/test/java/emu/grasscutter/game/quest/StoryWalkTest.java)
- [StoryWalkFromChapterTest.java](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/src/test/java/emu/grasscutter/game/quest/StoryWalkFromChapterTest.java)
- [StoryWalkSnapshot.java](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/src/test/java/emu/grasscutter/game/quest/StoryWalkSnapshot.java)
- [ServerResourceFixture.java](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/src/test/java/emu/grasscutter/ServerResourceFixture.java)
- [ResourceLoader.java](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/src/main/java/emu/grasscutter/data/ResourceLoader.java)

İki sınıf da JUnit `integration` etiketli ve kendi ortam değişkeniyle açıkça açılıyor. Integration hariç normal CI koşusu bunları çalıştırmaz. Gerçek client'lı oyundan farklı olarak test sunucusu/oyuncusu, sahte istemci bildirimleri ve kayıt edilen sahne transferi kullanılır; fakat gerçek DB initialization, `ResourceLoader.loadAll()` ve reward loader çağrılır. Test oyuncusu UID 990000001. Bu entegrasyon için oyun istemcisi gerekmez; gerçek oynanış ayrı gerçek istemci gerektirir.

Paylaşılan unit fixture sadece statik başlangıç kontrollerini geçirmek için boş `BinOutput` ve `ExcelBinOutput` klasörleri oluşturur. **Kaynak paketi değildir.** Klasör varlığı gerçek data kanıtı değil. Kaynak kodunun beklediği örnekler:

- `ExcelBinOutput/`: `QuestExcelConfigData.json`, `ChapterExcelConfigData.json`, `PersonalLineExcelConfigData.json`, `GivingExcelConfigData.json` dahil annotation ile belirtilen tablolar ve loader'ın karakter/envanter/ödül/dünya tabloları.
- `BinOutput/Quest/`: ana görev dosyaları; ayrıca scene noktası, ability/karakter/talent ve initialization configleri.
- `Scripts/`, `ScriptSceneData/`, `Server/`: uyumlu, izinli sahne mantığı, spawn ve bağlantılı runtime verileri; `TextMap/` görüntü metinleri. Klasör yokluğu bazen warning olur, bu kapsamın tamam olduğunu göstermez. Sabit v7.3.0-13+ spawn/sandık/drop verilerini paketten alıyor, eski uyumsuz klasör yeterli değil.
- Kaynak deposundaki izlenen açık kaynak kod/kurallar ile gerçek tam paket farklıdır. Boş veya sahte veriyle gerçek Story Walk başarısı iddia etme. Kamuya açık olmayan anahtar/betik alma yok.

`ResourceLoader` tablo/görev hatalarını loglayıp bazı başlangıç yollarına devam edebilir. Gerçek loader hata/sayılarını kontrol et; başlangıç mesajı veya boş fixture kabul kanıtı değil. Her bölüm için eksiksiz resmî dosya listesi/schema belgelenmemiştir.

### JVM / Gradle / veritabanı

- JDK 21 (yalnız JRE değil), Gradle wrapper 9.9.3, [wrapper metadatasındaki](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/gradle/wrapper/gradle-wrapper.properties) SHA-256 `4f2135b741f272acc88c168a52202a0a63fceee0cd61ee753da79694cd2b1e4b`. Sabit build.gradle test heap 4 GB, derleyici fork max 6 GB. Ağır Java derlemesini kullanıcının 8 GB cihazına taşıma; boş RAM/disk ölçülmüş bulut kullan.
- Pinned Gradle Morphia 2.5.3. Resmî Maven [core POM](https://repo.maven.apache.org/maven2/dev/morphia/morphia/morphia-core/2.5.3/morphia-core-2.5.3.pom) ve [parent POM](https://repo.maven.apache.org/maven2/dev/morphia/morphia/morphia/2.5.3/morphia-2.5.3.pom), MongoDB sync driver 5.7.0 bildiriyor. Bu aşamada çözümlenmiş dependency ağacı/runtime ölçümü değil, ilan edilmiş metadata.
- [MongoDB resmî Java driver uyumluluk tablosu](https://www.mongodb.com/docs/drivers/compatibility/?driver-language=java&java-driver-framework=java-sync) bu driver ailesinin MongoDB 7.0 ve 8.0 ile, Java 21 ile uyumlu olduğunu bildiriyor; Grasscutter oynanış/schema doğrulaması değil.
- Upstream launcher için 8.0 hedefi öncelikli yerel runtime. Önceki [save güvenliği deneyinde](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/experiment/save-safety/docs/SAVE_SAFETY_TR.md) MongoDB **7.0.24**, Database Tools 100.12.2, PyMongo 4.13.2 ile gerçek izole yedek ve restore doğrulandı. MongoDB **8.0.13** cloud'da tcmalloc'un gerektirdiği CPU sysfs metaverisi erişilemediğinden başlayamadı. Bu bulut ortam engelidir, modelin/uygulamanın/Mint'in MongoDB 8 ile uyumsuz olduğu kanıtlanmadı.
- 7.0.24 izinli kaynaklar hazır olursa ayrı etiketli, geçici bulut Story Walk adayıdır; **henüz bu aşamada gerçek Story Walk çalıştırmadı**. Gerçek koşu ortamı/yöntemi ayrıntılı kaydedilmeli. 8.0 doğrulandığı söylenemez, canlı MongoDB sürümü değiştirilmez/düşürülmez. Önceki save aracı restore-test için manifestteki tam MongoDB build sürümünü ister.

### Rastgele DB isimleri izolasyonun yerini tutmaz

İki test `databaseInfo.game/server` collection değerlerini rastgele `grasscutter_storywalk_<uuid>` ile değiştiriyor; bağlantı URI'ları ise yapılandırmadan korunuyor. Gerçek DB initialization yapılıyor ve teardown'da **bu DB drop ediliyor**. Salt-okunur test değil. Mutlaka ayrı geçici loopback MongoDB süreci, yeni DB dizini ve boş port; kullanıcı verisi/varsayılan servis kullanılmaz. İki URI da test endpoint'ine yönlendirilir, ilgili süreç ve başka kullanıcı DB'si bulunmadığı teyit edilir. Ayrı geçici checkout/config kullan; oyun/gerçek sunucu dizinine yazma. Rastgele isim tek başına izolasyon kanıtı değil.

Snapshot modu aynı game URI üzerinde kalıcı `grasscutter_storywalk_snapshot_<name>` oluşturur. Save/copy hedef DB'yi önce drop eder; aynı isim önceki snapshot'ı değiştirir. Benzersiz 1–40 karakter alfanumerik/_/- isimler kullan, önceki deneyi koru. Bu yöntem belgeleri kopyalar, tam üretim yedeği değildir (koleksiyon seçenekleri/indeksler birebir restore edilmez). Save, son hata assertion'ından önce gerçekleşir; snapshot varlığı test geçiş kanıtı değildir. Gerçek oyuncu save'i için kullanma.

## 4. İleride izin kapısı geçerse bulutta tekrar üretim — çalıştırılmadı

Önce sabit kaynak commit'li ayrı checkout, geçici test MongoDB, iki URI'nın boş ve açıkça seçilmiş loopback portuna baktığı özel config; `folderStructure.resources` doğrulanmış izinli seti göstermeli. Gerçek kayıt yoluna dokunma. Kaynak sürümü/kökeni ve dosya/hash manifest kimliği (özel, varlık yayımlamadan), JDK/Gradle, çözümlenen Mongo driver, MongoDB build/FCV, commit, zaman, boş disk/RAM kaydı al.

Yalnız zaten **yetkilendirilmiş** kaynak kökünde gereken tablolar ve klasörler dolu mu kontrol et; boş fixture yeterli değil. Hak ve manifest doğrulamasını ayrı yap. Gereken belli izinli veriyi oku, kullanıcının cihazında tarama veya eksik kaynak çıkarma yok. Eksik/belirsiz köken, boş tablo, revizyon uyuşmazlığı veya güvensiz DB => tam walk durur, sentetik test sürer.

Gradle dağıtımı/bağımlılıklar yetkili kaynaktan hazır ve doğrulanmış olmalı. `--offline` yalnız cache tamamlandıysa; wrapper eksikse dağıtım çekebilir, Gradle bayrağı ağ sandbox'ı değildir. JDK21, sınırlı worker, temiz test checkout. Yeni XML/rapor zamanlarına bak, eski cache ile sahte başarı olmasın. Bu komutlarda `-PexcludeTags=integration` **kullanma**.

Upstream başlangıç komutu (prologue'dan baseline):

```sh
GRASSCUTTER_STORY_TEST=1 sh ./gradlew test -PskipHandbook=1 \
  --tests '*StoryWalkTest' --no-daemon --max-workers=2
```

Beklenen `build/story-walk.txt`. Stdout/stderr ve JUnit XML özel saklanır; ham kaynak, log, snapshot DB, oyun verisi public yayınlanmaz.

Prologue'dan ayrı journal deneyi (snapshot istiyorsan yeni ad):

```sh
GRASSCUTTER_STORY_FROM=prologue GRASSCUTTER_STORY_SAVE=stage4_prologue_a \
  sh ./gradlew test -PskipHandbook=1 --tests '*StoryWalkFromChapterTest' \
  --no-daemon --max-workers=2
```

Beklenen `build/story-walk-from.txt` ve `build/story-walk-from.json`; sonraki koşu bu isimlere yazdığı için önceden özel sakla. Önceki koşu ve tüm rapor doğrulanınca, isteğe bağlı **farklı** snapshot adına devam:

```sh
GRASSCUTTER_STORY_FROM=snapshot:stage4_prologue_a GRASSCUTTER_STORY_SAVE=stage4_resume_b \
  sh ./gradlew test -PskipHandbook=1 --tests '*StoryWalkFromChapterTest' \
  --no-daemon --max-workers=2
```

Upstream örneği `GRASSCUTTER_STORY_FROM=1001-1306,2031` verilen bölümleri **bitmiş işaretleyen seed** ayarıdır, onları doğal biçimde oynamaz. AR40 ayarlar; atlanan eşya/unlock'lar yeni bir tıkanma yaratabilir. Teşhis kısayolu olabilir, doğal ilerleme baseline'ı değildir; kullanıcı kampanyasında kullanılmaz.

## 5. Sonuçların anlamı ve yarınki plan

- İki test max 6.000 round. Sahne/savaş gerektiren adımları test force yolu ile bitirip skipped olarak kaydedebilir; eşya teslimi/AR simüle edilir. Gerçek render, NPC etkileşiminin ekranda görünümü, savaş, trial karakter, gerçek istemci sahne scripti ve zamanlaması doğrulanmaz.
- `StoryWalkTest` final assertion: action hatası yok ve Prologue ana görev bitmiş. **JUnit PASS tüm hikâye assertion'ı değil.** `StoryWalkFromChapterTest` final assertion sadece hatasızlığı denetler. Journal `done`, `seeded`, `forced`, `unplayable` ayrımı yapar (sunucunun otomatik atladıkları dahil). `done` bile sunucu tarafı simüle ilerleme, gerçek oyun değil.
- Upstream [26 Aralık 2026 hikâye durumu](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/story.md) gerçek oynanışta Liyue Act III sonuna kadar, otomatik testte daha geniş atlamalı bölüm yürüyüşü bildiriyor. [Geliştirici walk notları](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-walk.md) yaklaşık 6.900 adım/AR51 bildiriyor; daha eski Nod-Krai Act VI'da 602731 tıkanması ve sonraki aktlara henüz erişilmediğini de yazıyor. Tarih/kapsam farklı, tam kaynak/runtime revizyonu kaydedilmemiş. Bu sayıları birleştirip yeni baseline gibi raporlama. Yeni sahnelerin orijinal sunucu scriptleri public paketlerde bulunmayabilir; meşru client bunları tek başına sağlamaz.
- Gerçek koşu olduğunda tam ortam/revizyonlar, taze test XML sayıları (geçti/hata/atlandı), chapter bazlı biten main ID, bekleyen/bitirilemeyen adım, hata, durma nedeni ve journal'daki simülasyon kategorilerini ayrı raporla. Force/seed/unplayable doğal oynanış sayılmaz. Gerçek oyun yalnız ileride kullanıcının onayladığı testte, admin/skip müdahalesi olmadan ayrı ölçülür.
- Bu checkpoint'te Teyvat-Offline tam Story Walk sonucu **çalıştırılmadı / kaynak kullanım yetkisi engelli**. Sentetik fixture, force adım sayıları veya önceki test paketi tam walk yerine geçemez.

**Yarınki öncelik:** önce yasal kullanım hakkı/kökeni ve kaynak setinin sürüm uyumunu doğrula. Kapı geçilirse yukarıdaki güvenli bulut baseline/journal prosedürüyle gerçek kanıtı ve ortamı kaydet. Geçilmezse özgün sentetik hikâye state machine, spawn/quest regresyonu ve save güvenliği devam eder; engel açık korunur. Kullanıcının meşru istemcisi/runtime ve çevrimdışı yaşam döngüsü ayrıca izinle [önceki kurulum planına](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/docs/linux-mint-offline-install/docs/teyvat-offline/LINUX_MINT_INSTALL_TR.md) ve [operasyon rehberine](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/experiment/offline-diagnostics-v3/docs/teyvat-offline/OFFLINE_OPERATIONS_TR.md) göre değerlendirilir. Tam çevrimdışı RPG hazır veya hikâye eksiksiz iddiası yok.
