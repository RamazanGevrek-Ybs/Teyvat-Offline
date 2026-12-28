# Çevrimdışı kayıt güvenliği deneyi (7.3.0-15)

**Durum:** Kaynak düzeyindeki araç ve gerçek geçici MongoDB yedekleme/geri yükleme deneyi geçti. Genshin istemcisi, gerçek oyuncu kaydı, oyun içi kayıt davranışı veya iki farklı oyun sürümü arasında geçiş test edilmedi. Ana güncelleme aracı değiştirilmedi.

## Neden gerekli?

Upstream [kurulum rehberinde](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/setup.md) güncellemenin eski JAR, başlatıcı ve data dosyalarını yedeklediği, veri tabanına dokunmadığı belirtiliyor. Manuel eski sürüme dönüşte mevcut kayıtları silebilecek bir geri yükleme seçeneği var. [DatabaseManager](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/src/main/java/emu/grasscutter/database/DatabaseManager.java) yapılandırmadaki game ve hybrid dışı modlarda dispatch veri tabanlarını kullanıyor; iki veri deposu aynı veya farklı ad/port olabilir.

Yeni araç `databaseInfo.game/server` ayarlarını okuyor, birebir aynı depo varsa tekrar yedeklemiyor. Orijinal ayarlara dokunmadan yeni özel bir klasör oluşturuyor. Arşiv boyutu/SHA256, MongoDB ve sunucu sürümü, yapılandırma sürümü; koleksiyon başına belge sayısı, _id sırasındaki ham BSON özeti, indeks tanımı ve koleksiyon seçenekleri özeti kayıt altına alınıyor. Kaynak döküm öncesi ve sonrası karşılaştırılıyor. Manifest en son yazılıyor; yarım yedek başarı sayılmıyor.

## Kullanım

Linux, Python 3.11+, PyMongo (4.13.2 ile test edildi), resmi MongoDB Database Tools (100.12.2 ile test edildi) ve yerel MongoDB gerekir. İnternet kapatılmadan önce [resmi araç doğrulama rehberine](https://www.mongodb.com/docs/database-tools/verify/gpg/) uygun hazırlanmalı. Araç yalnızca kimlik bilgisi gerektirmeyen loopback MongoDB bağlantıları için tasarlandı. Uzak sunucu, kullanıcı adı/parola, özel URI seçenekleri, sistem veri tabanı ve standart dışı koleksiyonlar reddedilir. Arşivler oyuncu kayıtları içerir, özel tutulmalı; GitHub'a yüklenmemeli.

1. Grasscutter'ı ve tüm kayıt yazıcılarını düzgün durdur; MongoDB açık kalsın. JAR, commit, oyun istemcisi ve MongoDB sürümünü not et. Sunucu klasörünün veya JAR, data, config, plugin, anahtarların ayrı özel kopyasını koru. Yalnızca yetkili kaynakları kopyala. Araç sadece veri tabanını kapsıyor.
2. Depo kökünde:
   ```sh
   python3 tools/teyvat-save-safety.py backup --config /sunucu/config.json \
     --output /ozel/yedekler/guncelleme-oncesi --release v7.3.0-15 --confirm-stopped
   ```
   Çıktı klasörü önceden var olmamalı. Yazdırılan manifest SHA256'yı **ayrı güvenli yere kaydet**:
   ```sh
   python3 tools/teyvat-save-safety.py verify /ozel/yedekler/guncelleme-oncesi \
     --manifest-sha256 <kaydedilen-sha256>
   ```
   Manifest özeti olmadığında yalnız arşiv bütünlüğü kontrol edilir. İkinci doğrulanmış kopya önerilir. Araç eski verileri otomatik silmez.
3. Farklı, boş bir test MongoDB örneği başlat. Sürüm yedekle aynı olmalı; port kaynaklardan ve varsayılan 27017'den farklı, kullanılmıyor olmalı:
   ```sh
   TEST_DB="$(mktemp -d)"
   mongod --dbpath "$TEST_DB" --bind_ip 127.0.0.1 --port 37017 \
     --nounixsocket --wiredTigerCacheSizeGB 0.25
   ```
   Ayrı terminalde çalıştır. Gerçek veri tabanının portunu veya dosyalarını kesinlikle kullanma.
4. Başka terminalden:
   ```sh
   python3 tools/teyvat-save-safety.py restore-test /ozel/yedekler/guncelleme-oncesi \
     --test-port 37017 --expect-release v7.3.0-15 --manifest-sha256 <kaydedilen-sha256>
   ```
   Bu komut yalnızca boş test sunucusundaki yeni rastgele isimli `teyvat_restore_test_*` veri tabanlarına yazar. `--drop` kullanmaz, orijinal adlara geri yüklemez. Geri yüklenen belge, indeks ve koleksiyon özeti yedek anıyla birebir karşılaştırılır. Yarım test verisi inceleme için kalır, orijinal kayıt etkilenmez.
5. Güncelleme deneyi ancak yedek doğrulanınca, orijinali koruyarak yapılmalı. Sunucu ayarının **kopyasını** test aracının yazdırdığı rol/veri tabanı eşlemelerine yönlendir; önce aynı eski sürümde aç; sonra yeni sürümü ayrı doğrulanmış test kopyasında dene. UID, envanter, dilek/pity, komisyon, spawn ve görev ilerlemesini; birkaç temiz kapatma/açma döngüsünü doğrula. Bir hata varsa orijinal kurulum/kayıt korunarak eski sürüm kullanılabilir. Araç uygulama başlatmaz, geçiş yapmaz. Başarılı BSON geri yüklemesi, oyun sürümü uyumluluğunun kanıtı değildir.

## Gerçek test sonuçları — 28 Aralık 2026

- Upstream referansı: `d39e7352260b8962eec408096401da895a0aa840`.
- Önce: kaynak güncelleme aracı veri tabanı checkpoint'i üretmiyordu. Sonra: SHA manifestli ayrı yedek ve yeni rastgele isimli test geri yüklemesi; geri alınabilir bağımsız araç. Upstream güncelleme mantığı değiştirilmedi.
- **18/18** birim/CLI testi geçti: kaynak bağlantısı, depo ayrımı ve tekilleştirme, hash bozulması, yol geçişi/symlink, kaynak portu reddi, eksik SHA/sürüm uyuşmazlığı, kaynak değişikliği, yedek üzerine yazmama ve sunucuyu durdurma onayı.
- **1/1 gerçek geçici MongoDB entegrasyon deneyi PASS.** MongoDB 7.0.24 + Database Tools 100.12.2, PyMongo 4.13.2; 2 farklı kaynak veri tabanı, 4 koleksiyon (1 boş dahil), 5 sentetik belge, birleşik ve benzersiz indeksler. Belge/indeks/koleksiyon hashleri birebir eşleşti; kaynak veri değişmedi. Test hedefindeki eski isimler kullanılmadı. Dolu test sunucusu ve bozuk arşiv güvenli biçimde reddedildi. İki geçici sunucu da durduruldu ve sentetik veriler silindi.
- MongoDB 8.0.13 bulut ortamında CPU sysfs metaverisi olmadığı için başlatılamadı. 7.0.24 ilk denemede bulut izin engeline takıldı; yalnız bu geçici loopback deneyi için tanılama verisi ve Unix soketi kapatıldığında gerçek test tamamlandı. Kullanıcının sistemi ve gerçek MongoDB kurulumu test edilmedi.
- Resmi MongoDB 7.0.24 arşiv SHA256'sı eşleşti: `5ca152e055704619fdc6dc693b003b416570bead3a990df09870e3ce00b3b981`.
- Database Tools arşiv SHA256: `9a756be92b1de0a2578eceb4483fb1ba3e2ebecb45820cd46977edbdb084506b`; resmi MongoDB CLI Tools açık anahtarı `D4E45C292A5C94962F0D10E13132835C1D925D5B` ile imza doğrulandı.
- Tüm işlemler ayrı bulut bilgisayarında, sentetik verilerle yapıldı. Kullanıcının bilgisayarı, interneti, hesabı, kayıtları veya oyun dosyaları kullanılmadı; binary ve veriler GitHub'a yüklenmedi.

Tekrar üretim:
```sh
python3 -m unittest discover -s tests -p test_teyvat_save_safety.py -v
# mongod, mongodump, mongorestore PATH üzerinde ve PyMongo kurulu olmalı.
python3 tests/integration_save_safety.py
```
İngilizce teknik açıklama: [SAVE_SAFETY_EN.md](SAVE_SAFETY_EN.md).
