# Linux Mint 22.3 — sabit 7.3.0 yerel kurulum hazırlığı (TR)

**Durum: kaynak ve yayın metadatası doğrulandı; gerçek kurulum/oynanış henüz test edilmedi.** 28 Aralık 2026. Hedef: ASUS TUF A15 FA506NC, Ryzen 5 7535HS, RTX 3050 Laptop 4 GB, 8 GB RAM, Linux Mint 22.3 x86-64. Kullanıcı bilgisayarına, internetine ve Colab'a dokunulmadı; ücretli kaynak kullanılmadı. Oyun istemcisi, oyun varlıkları ve kaynak paketi indirilmedi. İnceleme sırasında bulut diski yaklaşık 19 GiB boştu; istemciye uygun değil.

## 1. Sabit sürümler ve bağımlılıklar

- Resmî istemci **7.3.0**: kullanıcı yasal kaynaktan temin edecek. Başka oyun sürümü ile değiştirme veya güncelleme; ilk testte tek ses dili, modsuz ve Android aynası olmadan ilerle.
- Sunucu: [upstream v7.3.0-15](https://github.com/propanisen/Grasscutter/releases/tag/v7.3.0-15), kaynak commit `d39e7352260b8962eec408096401da895a0aa840`, GPLv3. Temiz upstream yayınını deneysel derlemelerden ayır.
- Başlatıcı adayı: [GCLauncher v0.11.4](https://github.com/propanisen/GCLauncher/releases/tag/v0.11.4), GPL-3.0-or-later. Bazzite/NVIDIA ve 7.3.0 desteği geliştirici beyanı; Linux Mint üzerinde biz doğrulamadık. Uyum bileşeni, istemciye ve izin verilen kullanıma uygun olmalı. Resmî oyun hesabı bilgilerini deneysel istemcide kullanma; resmî servislere bağlanma. Yetkisiz değişiklik veya teknik kısıtları aşma şartı ortaya çıkarsa ilgili yolu durdur. Böyle bir aşma talimatı verilmemektedir.
- MongoDB Community **8.0**, yalnız loopback. Başlatıcının sabitlendiği sürümün kaynak kodu, Linux Mint 22.x `UBUNTU_CODENAME=noble` olduğunda Ubuntu 24.04 paketini seçiyor. [MongoDB resmî Ubuntu kılavuzu](https://www.mongodb.com/docs/v8.0/tutorial/install-mongodb-on-ubuntu/) yerel Ubuntu desteğini doğrular, Mint için ayrı gerçek test değildir. Bulut DB yok.
- Java **21** JRE çalıştırma için; yalnız derleme gerekiyorsa JDK 21. [Eclipse Temurin](https://adoptium.net/temurin/releases/) veya dağıtımın resmî paketi. Mevcut uygun Java'yı tekrar kullan. Yayın ZIP'i yerel Gradle/derleme bağımlılıklarını yeniden indirmeyi gerektirmez. [Upstream derleme belgesi](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/README.md#building-from-source).
- Vulkan destekli NVIDIA sürücüsü, sabit uygun Proton/umu çalıştırma ortamı. [umu projesi](https://github.com/Open-Wine-Components/umu-launcher) Steam istemcisi olmasa da Steam Linux Runtime konteyneri kullanır. Yetkili ilk kurulumda gereken yasal runtime önbelleğe alınmalı; eski bir Wine prefix'inin yeterli olduğu varsayılmamalı. AppImage/FUSE uyumluluğu da doğrulanacak. Çevrimdışı başlangıcın gerçek testini henüz yapmadık.

## 2. İnternet ve depolama bütçesi

Aşağıdaki değerler yayın API'lerinin **tam dosya boyutu ve yayıncının bildirdiği SHA-256 değerleridir**; indirilmiş gerçek dosya hash doğrulaması değildir.

| Bileşen | Bayt | MB (ondalık) | SHA-256 |
|---|---:|---:|---|
| Sunucu ZIP v7.3.0-15 | 120.367.191 | 120,37 | `8b4b2cf189822e5638ea834eee3ad017508340062fdda33456245d8a14a792f4` |
| Ayrı JAR (ZIP alternatifi, ikisini alma) | 128.594.455 | 128,59 | `966181dd2b979b200c5cc20a8535c34fee5a68bdfdada1e8b599d6aec831eaee` |
| GCLauncher v0.11.4 Linux AppImage | 100.354.552 | 100,35 | `f51b3086d7087104ce797202169dc94b8503d2016621e10cadac3bd109c4b54b` |
| Yayıncı uyum bileşeni v0.4.0 (yalnız metadata) | 721.408 | 0,72 | `66d154e490765c58f0d7e027be727ecf977c1bf5c65c17d8b8dc72662dec9b3a` |

ZIP+AppImage toplamı **220.721.743 bayt = 220,72 MB**. Yetkili uyum bileşeni gerekirse ölçülen boyut ayrıca değerlendirilir. Kaynaklar: [sunucu yayın API](https://api.github.com/repos/propanisen/Grasscutter/releases/tags/v7.3.0-15), [başlatıcı yayın API](https://api.github.com/repos/propanisen/GCLauncher/releases/tags/v0.11.4), [uyumluluk yayın metadatası](https://api.github.com/repos/propanisen/hk4e-patch-universal/releases/tags/v0.4.0).

[Başlatıcının yerel sunucu belgesi](https://github.com/propanisen/GCLauncher/blob/v0.11.4/docs/local-server.md) MongoDB için ~100 MB, Java 21 JRE için ~50 MB tahmini veriyor; varsa yeniden indirilmez. MongoDB Database Tools, Proton/umu, Steam Linux Runtime, grafik sürücüsü/bağımlılıkları ve açılmış prefix miktarları **henüz bilinmiyor**. Mevcut yerel kurulum ve seçilecek yayınlar görülmeden 0 sayılmaz. Adoptium metadata talebi HTTP 503 döndü; Java miktarı bu nedenle yalnızca tahmin. İzinli gerçek indirme öncesinde metadata tekrar kontrol edilir.

**Zorunlu kaynak/lisans kapısı:** sunucu `resources/` altında oyun sürümüne bağlı tabloları/sahne betiklerini ister. [Upstream kılavuzu](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/setup.md) ve [kaynak belgesi](https://github.com/propanisen/Grasscutter-Resource/blob/main/README.md) bunu açıklıyor; oyun verilerinin hak sahiplerine ait olduğunu da belirtiyor. Başlatıcının referans paket tahmini ~500 MB indirme/~3 GB açılmış disk; **indirme önerisi değildir**. Depo lisansı üçüncü taraf oyun verileri veya sızdırılmış betiklerin kullanım/dağıtım yetkisini tek başına kanıtlamaz. Bunları indirme, aktarma, GitHub'a koyma, ayna oluşturma yok. Yasal ve kullanım yetkisi doğrulanmış uyumlu kaynak seti temin edilene kadar tam kurulum **engelli**; bu arada sentetik testler yapılabilir. Başlatıcının otomatik “Download everything” adımı kaynak paketini de indirdiği için körlemesine kullanma.

### İstemcinin depolama planı

[Sabit upstream indirme aracı kaynak kodu](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/tools/windows-client-7.3.0.py) resmî CDN manifestlerine göre şu parça baytlarını kaydediyor. Bunlar bildirilen parça/dosya boyutu, ölçülmüş ağ aktarımı değildir. Sıkıştırma, geçici dosyalar ve launcher yöntemi gerçek aktarımı/tepe disk tüketimini değiştirir.

| Seçim | Bayt toplam | GB | GiB |
|---|---:|---:|---:|
| Temel, ses yok | 142.786.177.719 | 142,786 | 132,98 |
| İngilizce ses | 162.203.962.182 | 162,204 | 151,06 |
| Japonca ses | 160.633.217.637 | 160,633 | 149,60 |
| Korece ses | 158.608.743.559 | 158,609 | 147,72 |
| Çince ses | 157.811.930.171 | 157,812 | 146,97 |
| Tüm sesler | 210.899.320.392 | 210,899 | 196,42 |

Son ölçülen laptop boş alanı 248,4 GB idi; **kurulumdan önce yeniden ölç**. İngilizce tek ses nominal ~86,2 GB, tüm sesler ~37,5 GB bırakır; bu değerlerden runtime, DB, yedek, önbellek ve geçici açma alanı henüz düşülmedi. Tek ses seç; mühendislik önlemi olarak kurulum aşamasından sonra en az 20 GiB boş alan bırak, açma/yedek için ayrıca alan ayır. İndirilmiş arşiv ile çıkarılan oyun aynı anda diskte duracaksa tepe kullanımı yeniden hesapla. İkinci tam istemci kopyasını sırf yedek olsun diye bu diskte tutma; mevcut yasal harici depolama varsa değerlendir. Otomatik silme yapılmayacak.

## 3. İlk kurulum adımları (ileride kullanıcı talimatıyla)

1. İndirme öncesinde hedef ve geçici dosya diski (`df -h /oyun/yolu /sunucu/yolu`), RAM (`free -h`), sürücü/Vulkan (`nvidia-smi`, kuruluysa `vulkaninfo --summary`), `java -version`, `command -v mongod mongodump mongorestore umu-run`, portlar (`ss -ltnup`) okunur. İstemci sürümü yayıncı/başlatıcı metadatasıyla doğrulanır; değiştirilmez. Bu komutlar kullanıcı cihazında araştırma aşamasında çalıştırılmadı.
2. Yetkili kaynak seti yoksa bütünleşik kurulum durur. Set doğrulandığında, sabit yayın ZIP'i ayrı dizine hazırlanır; SHA-256 yayın metadatası ve SHA256SUMS ile karşılaştırılır. Oyun, runtime, sunucu ve yedek dizinleri birbirinden ayrılır; hash, sürüm, commit ve izinli kaynak revizyonu özel dağıtım manifestine yazılır.
3. Yeni deneysel veritabanı kullan. 27017'de başka MongoDB yanıt veriyorsa bağlanma: başlatıcı mevcut yanıt veren servisi tekrar kullanabiliyor. Açıkça seçilen ayrı test örneği/port ve veritabanı kullan; `databaseInfo` değerlerini doğrula. Orijinal save üzerinde deney yok.
4. Tek bilgisayarda haricî erişim açma, firewall portlarını internete açma. Sabit sunucu kodunda HTTP/game bind varsayılanı `0.0.0.0`, access ise `127.0.0.1`; ikisini de loopback `127.0.0.1` yap ve başlangıçtan sonra kontrol et. Beklenen TCP 8088, UDP 22101, TCP 27017 (veya özel test portu). Yerel hesap bilgileri kullan, resmî hesabı kullanma. Sunucu dizini oyunun resmî klasöründen farklı olsun.
5. **RAM riski:** upstream start script ve [GCLauncher v0.11.4 kodu](https://github.com/propanisen/GCLauncher/blob/v0.11.4/gclauncher/local_server.py) `-Xms2g -Xmx6g` içerir; 8 GB RAM'de oyun+OS+DB ile bunun sığması kanıtlanmış değil. İzinli kaynaklar varsa ayrı standalone deney sunucusu için keşif ayarı `JAVA_OPTS="-Xms512m -Xmx2g"` denenebilir, garanti değildir. Java/MongoDB gerçek RSS, boş RAM, swap, GPU belleği, FPS ölç. OOM olursa güvenli dur; kontrolsüz heap/swap artırma veya donanım sınırlarını zorlayan çözüm yok. Önce sunucu tek başına, sonra istemciyle test.
6. Normal oynanış doğrulandıktan sonra, `community/f2p-baseline` dalında hazırlanan adil ilerleme profili, kopya save üzerinde ayrı denenebilir. Deneysel kod veya kişisel ayarlar otomatik uygulanmaz.

## 4. İnternetsiz çalışma kabul testleri (hiçbiri henüz geçmedi)

Gerekli bileşenler yasal biçimde hazırlandıktan sonra ilk kayıt, istemci/sunucu sürümü ve hashleri, ağ durumu not edilir. Kullanıcı uygun gördüğünde normal ağ ayarlarıyla/fiziksel olarak WAN bağlantısını kapatır; loopback kalır. Hazırlık sırasında kullanıcının ağını değiştirme.

| Test | Kanıt |
|---|---|
| O1 Soğuk çevrimdışı başlangıç | Tam kapanıştan (izinli yeniden başlatma da olabilir) sonra DB, sunucu, launcher açılır; indirme, haricî kimlik doğrulama veya zorunlu güncelleme yok. |
| O2 Yerel sınır | `ss -ltnup`: ilgili bileşenlerin beklenen dinleme portları yalnız yerel, halka açık bind yok. Loglarda gizli bilgi yok. |
| O3 Yeni test hesabı | Yerel giriş, karakter oluşturma, ilk spawn, dünyaya giriş. Resmî giriş yok. |
| O4 Normal ilerleme | Yürüme, düşman spawn/savaş, ödül, sandık, görev, ışınlanma/bölge değişimi. Give/skip/admin müdahalesi yok. |
| O5 Save bütünlüğü | Kazanılan eşya, konum, görev ve zaman bilgisi kaydı; güvenli çıkış/durdurma ve internetsiz yeniden başlatmada korunur, ödül tekrarı yok. |
| O6 Uzun test | 30–60 dakika normal oynanış, ulaşılabilen spawn/yeniden doğma/günlük görev senaryoları ve kaynak kullanımı. |
| O7 Ağ bağımsızlığı | İnternet hâlâ kesikken yeniden başlat; isteğe bağlı launcher haber/arka plan/güncelleme servisleri başarısız olsa da oyun engellenmemeli. Runtime/prefix daha önce önbelleğe alınmalı. Yetkisiz değişiklik veya internet zorunluysa engel olarak işaretle. |

Kaynak doğrulaması, sentetik test, gerçek uçtan uca çevrimdışı test ve engeli ayrı raporla. Java testlerinin geçmesi bu tabloyu doğrulamaz.

## 5. Oyunu tekrar indirmeden güncelleme

Normal güncellemede istemci **hep 7.3.0** kalacak. Sadece uyumlu sunucu bileşenleri değişir, istemciye dokunulmaz. [Sabit ServerUpdate.sh](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/ServerUpdate.sh), GitHub `releases/latest` çağırıyor, tam sunucu ZIP'i indiriyor (~bu sürümde 120 MB); kaynak Git kopyasını da pull yapıyor. Bu sabit sürüm güncelleyicisi değildir; ilk çalıştırmada değişmiş data dosyalarının yerini alabilir. Körlemesine, `--yes` veya otomatik launcher güncellemesiyle kullanılmayacak: sürüm değiştirebilir, deneysel dosya üzerine yazabilir veya izinsiz veri çekebilir.

Daha güvenli yöntem:

- Belirli `v7.3.0-N` yayın notunu incele, oyun sürümünü doğrula, sadece seçili sunucu artifaktını ve gerekiyorsa uyumlu değişiklikleri indir; SHA-256 doğrula. Java/MongoDB/runtime mevcutsa tekrar indirme. Otomatik kaynak pull yok; izin ve revizyonu kontrol et, eski yetkili paketi koru. Uyumsuz kaynakları karıştırma.
- Uygulama güvenle durdurulduğunda bağımsız DB yedeği al ([MongoDB araçları](https://www.mongodb.com/docs/manual/tutorial/backup-and-restore-tools/)); MongoDB sürüm/FCV, sunucu ve oyun DB bağlantı kimlikleri, özel yapılandırma, eklentiler, anahtarlar, değiştirilmiş data, hashleri sakla. Bunları public GitHub'a koyma. Aynı major/FCV ile geri yükleme yap.
- Yeni yayını ayrı sürümlü dizine aç. Önceki yayın manifestiyle data farkını incele, yerel değişiklikleri koru. Save'in **geri yüklenmiş kopyasını** ayrı DB/portlarla adayda test et; orijinal save'in üzerine yazma. O1–O7 ve görev/spawn/gacha/günlük görev testlerini yap. Başarısızlıkta eski dizin+orijinal DB'ye dön; ters migrasyon deneme. Başarılı olursa onayla terfi ettir.
- En az bir doğrulanmış geri yüklenebilir eski runtime/save çifti sakla. 7.4+ geçişi yeni uyumlu resmî istemci gerektirir, bu projenin sabit sürüm hedefi dışında. Sürümler arası save uyumluluğu garanti değil.

## Kaynaklar ve karar

- [Linux Mint 22.3 sürüm notları](https://linuxmint.com/rel_zena_whatsnew.php): Ubuntu Noble tabanı.
- [Upstream kurulum](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/setup.md), [durum](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/status.md), [başlatıcı kılavuz](https://github.com/propanisen/GCLauncher/blob/v0.11.4/docs/guide.md): kaynak ve geliştirici beyanları, ölçüm değil.
- [MongoDB araçları](https://www.mongodb.com/docs/database-tools/) ve [dump uyumluluğu](https://www.mongodb.com/docs/database-tools/mongodump/).
- Orijinal geliştiricinin haklarına ve lisansına saygı duyulur.

**Karar:** Bugün yalnız izinli açık kaynak sunucu mühendisliği ve hazırlık yapılır. Gerçek kurulum, yasal kaynak temini ve cihaz/runtime doğrulaması olmadan hazır sayılmayacaktır. Hikâyenin eksiksiz veya tamamen internetsiz çalıştığı henüz kanıtlanmadı.
