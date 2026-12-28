# Çevrimdışı yerel başlatma, durdurma, güncelleme ve güvenli hata raporu (TR)

**Durum:** prosedür kaynak koduyla incelendi, tanı aracı yalnız sentetik testlerle doğrulandı. Linux Mint gerçek kurulum, oyun ve WAN bağlantısı kesikken çalıştırma henüz test edilmedi. Kullanıcının bilgisayarı, interneti, Colab, ücretli kaynak, oyun istemcisi veya varlıkları kullanılmadı. [Linux Mint kurulum planındaki](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/docs/linux-mint-offline-install/docs/teyvat-offline/LINUX_MINT_INSTALL_TR.md) izinli kaynak/runtime kapısı geçerli.

## 1. Günlük başlatma ve durdurma (ileride yerel uygulama)

Tam seçilmiş 7.3.0 yayın/commit, hash doğrulamalı sunucu, yetkili kaynak seti, gerekli meşru önbelleğe alınmış runtime, Java 21 ve MongoDB 8.0 hazır olmalı. Her açılışta indirme/güncelleme sihirbazı çalıştırma. Temiz kurulum ile ayrı deneysel sunucu/veritabanı bulunsun; kişisel ayarlar ve upstream düzeltmeleri ayrı tutulmalı.

**Başlangıç öncesi** normal terminalde yalnız kontrol (örnek yolları değiştir):

```sh
df -h /sunucu/yolu /oyun/yolu
free -h
java -version
ss -ltnup
```

Portları ilgili süreçlerle karşılaştır. Başkasına ait süreçleri öldürme, 27017'de var olan MongoDB'ye otomatik bağlanma.

**Sadece ilk ayrı test veritabanı için:** yeni bir boş, özel dizin oluştur. Terminal A'da doğrulanmış MongoDB ikilisini kullanılmayan yerel test portunda (örnekte 27018) önde başlat:

```sh
# Örnek: yolu değiştir, port boş olmalı.
TEST_DB_DIR="$(mktemp -d /ozel/dizin/teyvat-test-db.XXXXXX)"
printf 'Bu test DB yolunu sonraki açılış için özel olarak sakla: %s\n' "$TEST_DB_DIR"
mongod --bind_ip 127.0.0.1 --port 27018 --dbpath "$TEST_DB_DIR"
```

Sonraki başlatmalarda aynı test DB dizini kullanılmalı, yeni mktemp oluşturulmamalı. Yol ve terminal özel kalsın; aynı dizinde ikinci mongod çalıştırma. Test DB de kişisel yerel hesap/save bilgisi içerebilir; sıradan geçici dosya gibi silme.

**Mevcut oluşturulmuş test yapılandırmasını kontrol et.** Sabit Java kodunda iki DB bağlantısı bulunuyor. Aşağıdaki yalnız **kısmi örnek**; alanları mevcut tam test config içine birleştir, diğer değerleri ve config schema sürümünü değiştirme. Kaynak dağıtım iki ayrı veritabanı kullanıyorsa iki benzersiz test adı; paylaşılan DB kullanıyorsa aynı benzersiz test adıyla bu ilişki korunmalı.

```json
{
  "databaseInfo": {
    "server": {"connectionUri": "mongodb://127.0.0.1:27018", "collection": "teyvat_stage3_test"},
    "game":   {"connectionUri": "mongodb://127.0.0.1:27018", "collection": "teyvat_stage3_test"}
  },
  "server": {
    "http": {"bindAddress": "127.0.0.1", "accessAddress": "127.0.0.1", "bindPort": 8088},
    "game": {"bindAddress": "127.0.0.1", "accessAddress": "127.0.0.1", "bindPort": 22101}
  }
}
```

Tam config yerine yapıştırma. Doğrulanmış tam config yoksa gerçek MongoDB veya başka servislerin erişilebilir olmadığı izole ortamda oluştur; durdurup kontrol et. Upstream varsayılan bind tüm ağ arayüzlerine açık, tek bilgisayar için firewall/port yönlendirme gerekmez. DB isimleri, config, anahtarlar, yedek ve gerçek hesaplar özel kalmalı. Başlangıçtan sonra beklenen TCP/UDP portlarını doğrula.

**Terminal B:** doğrulanmış standalone test sunucu dizininde önde çalıştır. 8 GB hedef cihaz için aşağıdaki RAM sınırı **ölçülmemiş deneme ayarıdır**, çalışma garantisi değil:

```sh
cd /ayri/test-sunucu/yolu
JAVA_OPTS="-Xms512m -Xmx2g" sh ./ServerStart.sh
```

Yerel logları kontrol et, hazır ve loopback'e bağlı olduğundan emin ol; istemciden önce gerçek RAM ölç. OOM, heap/swap/ısınma problemi varsa dur ve değerlendir; aynı port/veride ikinci sunucu veya launcherin varsayılan 6 GB heap'ini körlemesine kullanma. Yetkili uyumlu istemci kullanımı/kaynak seti yoksa dur; resmî hesap bilgileriyle giriş veya teknik kısıt aşma yok.

**Durdurma sırası:** varsa yerel istemciden kaydet/çık, test sunucusunun kendi konsoluna `stop` yaz, güvenli çıkışı bekle, ardından Terminal A'daki MongoDB'yi Ctrl+C ile güvenle durdur. İlgili portların kapanmasını kontrol et. Java/MongoDB'yi `kill -9` ile kesme, aniden sistemi kapatma ya da canlı DB dosyalarını taşıma. Beklenmedik kapanışta orijinali koruyup kopyadan incele. Mantıksal DB yedeklemesinde oyun sunucusu ve tüm diğer yazıcılar durduktan sonra MongoDB açık kalmalı; yedek alıp doğrula, ardından MongoDB'yi durdur. Özel kurulum dosyası snapshot kopyası için tüm sistemin durmuş olması gerekir.

## 2. Sabit sürümde güncelle, doğrula, geri dön

Normal aynı sürüm güncellemesinde oyun istemcisi yeniden indirilmez; yasal 7.3.0 istemcisi dokunulmadan kalır. Bu prosedür manuel, onaylıdır; otomatik indirme aracı değildir.

1. Tam upstream tag, Git commit, artifact SHA-256, Java/MongoDB sürümü ve FCV, kaynak manifest/revizyon, özel DB kimlikleri ve config/data hashlerini kaydet. Upstream updater GitHub'ın en son yayınına bakıyor ve kaynak clone'u güncelleyebiliyor; körlemesine veya `--yes` ile çalıştırma.
2. Aktif oyunu güvenli durdur, MongoDB açık kalsın, tüm diğer yazıcılar dursun. [Save güvenliği aracı](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/experiment/save-safety/docs/SAVE_SAFETY_TR.md) ile iki DB store için backup/verify/restore-test prosedürünü uygula; araç yalnız major/FCV değil MongoDB'nin **tam build sürümünün** eşleşmesini ister. Manifest SHA'yı ayrı kaydet. Restore-test boş test örneğindeki yeni rastgele isimli veritabanlarına yazar, orijinale değil. Yazdırılan rol/veritabanı eşlemesini config kopyasında kullan. Restore doğrulamasında adayın değil kaydedilmiş eski yayının kimliğini gir. Gerçek geçici MongoDB 7.0.24 geri yüklemesi geçti; 8.0.13 bulut başlangıcı engellendi, kullanıcı cihazındaki 8.0 testi bekliyor. Gereken özel config/data/plug-in/anahtarları ayrıca sakla; yedek, kimlik bilgisi veya anahtar GitHub'a/tanı raporuna girmez. Kurulum dosyaları snapshot aracı yalnız ayrıca doğrulandıktan ve tüm sistem durduktan sonra isteğe bağlı kullanılabilir; henüz bekleyen araç için başarı iddiası yok.
3. Seçili yeni `v7.3.0-N` artifaktını ayrı kardeş dizine koy, hash doğrula. Önceki/yeni yayın data farklarını incele, yerel düzenlemeleri kontrollü birleştir. Eski yayın, orijinal DB ve izinli kaynak setine dokunma. Kaynak lisansı/sürüm uyumu ayrı teyit edilir; izinsiz dosya çekme.
4. Önce kaydedilmiş eski yayını doğrulanmış test restore ile başlat; aday için yeni doğrulanmış restore kopyası hazırla. Sadece yeni aday ve o ayrı test DB kopyasını belirlenmiş özel isim/portlarla çalıştır. Önceki Linux Mint kılavuzundaki O1–O7 testleri: başlangıç, loopback, yerel giriş, normal ilerleme, save/yeniden giriş, uzun test, WAN kapalı yeniden başlatma. Düzeltmeler ayrıca kendi regresyon testlerini geçmeli. Kaynak kod testlerinin geçmesi oyun testi değildir.
5. Aday başarısızsa durdur, eski sunucu + orijinal DB'ye ters migrasyon olmadan dön; hatayı belgeleyip koru. Geçtiğinde kullanıcı kararıyla terfi ettir. En az bir geri yüklenebilir eski runtime/save çiftini sakla. 7.4+ geçişi başka istemci/sürüm uyumluluk projesidir, sıradan güncelleme değil.

Kaynak: [sabit config kodu](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/src/main/java/emu/grasscutter/config/ConfigContainer.java), [başlatma scripti](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/ServerStart.sh), [updater](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/ServerUpdate.sh), [MongoDB yedek/geri yükleme](https://www.mongodb.com/docs/manual/tutorial/backup-and-restore-tools/), [sabit launcher belgesi](https://github.com/propanisen/GCLauncher/blob/v0.11.4/docs/local-server.md).

## 3. Tamamen yerel, sınırlı tanı aracı

`tools/teyvat-diagnostic.py` kullanıcının açık girdiği gözlemi alıp küçük JSON rapor hazırlar. Python standart kütüphanesi, Linux dosya güvenlik kontrolleri; ağ çağrısı, otomatik upload, GitHub issue açma yok. Özyinelemeli tarama, DB okuması, varsayılan sunucu/oyun logu okuması yok. Girilen ID ve sürümün doğru olduğunu kendi başına kanıtlamaz.

Sentetik ID/zaman ile örnek; gerçek hatada doğrulanmış değerler kullan:

```sh
python3 tools/teyvat-diagnostic.py \
  --server-release v7.3.0-15 \
  --server-commit d39e7352260b8962eec408096401da895a0aa840 \
  --event quest --outcome missing --scene-id 3 --quest-id 1234 \
  --observed-at 2026-12-28T13:00:00+03:00 \
  --output diagnostic-report.json
```

Raporda referans sürüm/commit sabit, bildirilen gerçek sürüm/commit ise açık girilmesi gereken (doğrulanmamış) alandır. Yalnız tam 40 hex Git SHA ve numaralı 7.3.0 yayın kabul edilir. Deneysel sürümde gerçekten çalıştırılan commit'i gir; orijinal upstream SHA'yı varsayma. Olay/sonuç seçenekleri `--help` ile görünür. Scene/quest ID verilmezse uydurulmaz; gözlem zamanı verilmezse mevcut UTC kullanılır. Saat dilimi belirtilen ISO zaman UTC'ye çevrilir.

### İsteğe bağlı sınırlı, arındırılmış gözlem metni

Sadece kullanıcının açıkça hazırladığı gözlem metnine `--diagnostic-file observations.txt` ile erişilir. Bu bir ham log parser değildir; **tam log, kimlik dosyası, save, DB veya config verme.** Aşağıda yalnız izinli format (sentetik örnek):

```text
time=2026-12-28T10:00:00Z event=spawn outcome=missing scene_id=3
time=2026-12-28T10:02:00Z event=quest outcome=unexpected scene_id=3 quest_id=1234
```

Zaman, olay, sonuç, isteğe bağlı scene_id ve ardından isteğe bağlı quest_id tek alanlar. Fazladan alan/serbest metin, geçersiz tarih/saat dilimi, uygunsuz ID, IP, yol, sohbet, URL ve ham gizli metin çıktıya alınmaz. Araç açıkça seçilmiş normal .txt dosyasının sonundan en fazla 8.192 bayt okur, son 40 satıra bakıp en çok 12 geçerli kaydı yeni yapı olarak oluşturur. Kesilmiş başlangıç satırını tedbiren atar. Reddedilen satır, atlanan geçerli kayıt ve kesilme sayıları raporlanır; içerikleri tutulmaz. Normal dosya olmayan girişler, son yol bileşenindeki sembolik link ve .log uzantısı reddedilir. Dosyanın .txt olması içeriğe/kullanıma yetki kanıtı değildir; özel hazırlanmış gözlem dosyasını seç. Başka oyuncunun ilgisiz kimliklerini koyma.

`--output` yoksa sadece arındırılmış JSON yerel terminale basılır. Varsa yeni .json dosyası en çok 0600 izinle oluşturulur; mevcut dosya/link üzerine yazılmaz. Geçersiz argüman hata mesajı ham girilen değeri yansıtmaz. Raporda ham dosya yolu bulunmaz. Yine de rapor zaman, build ve gözlem bilgisi içerir; **isteyerek paylaşmadan önce elle gözden geçir.** Kaynak metin, tam log, save, kullanıcı/hesap adı, kimlik bilgisi, IP ve özel dosya yolları eklenmesin. Upstream geliştiriciye gerektiğinde kişisel bilgiden arındırılmış gerçek yeniden üretim adımları, beklenen ve gerçekleşen sonucu elle ekle. Otomatik gönderim yok.

## 4. Sentetik test kanıtı ve sınırlar

Bulut çalışma dizininde gerçek çalıştırılan komut:

```sh
PYTHONDONTWRITEBYTECODE=1 python3 -m unittest discover -s tools/teyvat-offline-tests -p test_diagnostic.py -v
```

12/12 test geçti: saat dilimi, ID/build sınırları, kesin format, özel metin eleme, bayt/satır/kayıt sınırları, normal dosya/link/FIFO kontrolleri, argüman hatasında bilgi yansıtmama, .json dışı çıktı reddi, özel çıktı oluşturma ve üzerine yazma/link koruması. Gerçek kullanıcı logu/oyun dosyası okunmadı. Bu yalnız aracın sentetik davranışını doğrular; tam anonimlik, gerçek yerel kurulum veya oynanış kanıtı değildir.
