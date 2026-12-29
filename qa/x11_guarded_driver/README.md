# Guarded X11 real-window adapter / Kontrollü X11 pencere adaptörü

**Experimental branch, cloud-tested with stubs only · 2026-12-29.** This standalone Python 3 script uses existing normal X11 OS utilities, never root access, game memory, security bypass, injected code, game assets, or official servers. Root operator must independently confirm the correct loopback QA server and separate disposable test save before enabling any real key. The adapter itself cannot verify that a game window is connected to the right server. Do not use on the natural-play save or official servers.

## Türkçe

Bu sürüm **sentetik görsel P0'dan ayrı** bir deney dalıdır. Basit, tek hareketli X11 komut satırı sürücüsü. Pencere adayları görünür PID eşleşmesiyle sınırlandırılır (en çok 8), tam başlık tek aday olmalı; aynı kullanıcıya ait /proc PID ve başlangıç tick'i, XID, aktif pencere, geometri kontrol edilir. Her tap ve capture öncesinde kontrol, işlem sonrasında yeniden kontrol. Odak alınmaz, kullanıcı başka pencereye geçtiyse STOP. Varsayılan dry-run hiç tuş göndermez; açık `--execute` yalnız tek tuş, 15–600ms hold, izinli tuş listesi. Hata/normal kesme/SIGTERM'de finally keyup, gerekirse bir bırakma-only tekrar. SIGKILL, makine kilitlenmesi ya da sistem komutu hatasında bırakma garantisi yok. Kontrol ve tuş arasında küçük focus yarış penceresi vardır; bu nedenle kullanıcı aynı anda kontrol etmemeli. Oyun penceresi kapanır ya da kimlik değişirse sonraki eylem engellenir; otomatik tekrar/playback yok.

`observe` yalnız belirtilen XID'nin ImageMagick import çıktısını alır; masaüstü/root yakalamaya dönüşmez. 2560×1440 sınırı, 16MiB PNG sınırı, başlık/geometri doğrulaması (tam PNG decode değildir); gözlem yalnız özel yerel yeni dosyaya yazılır, var olan dosyayı ezmez veya yüklemez. Aktif pencere bile overlay/örtülme/boş kare olabilir; ekran durumu otomatik sınıflandırılmaz. Görünürlük doğrulanmadığı için UNCLASSIFIED. Inspector raporu oyun başarısı değildir.

### Örnek komutlar (yalnız root operatörün yetkili QA oturumu)
Önce gerçek oyun pencere PID ve **tam** X11 başlığını güvenli biçimde belirle. Varsayımsal değer kullanma. Oyun QA sunucusuna bağlı mı, ayrı save mi, fiziksel klavye/fare kullanıcı kontrolünde değil mi doğrula. Şu komutlar kendi başına ağ/hesap kontrolü yapmaz. Program ve bağımlılıklar mevcut değilse BLOCKED, paket indirme veya koruma aşımı yapılmaz.

```sh
python3 x11_guarded_driver.py --pid "$PID" --title "$EXACT_TITLE" inspect
# Inspect JSON'dan xid ve start_ticks'i kopyala:
python3 x11_guarded_driver.py --pid "$PID" --title "$EXACT_TITLE" --window-id "$XID" --start-ticks "$START_TICKS" tap --key w --hold 0.05
# İlk satır dry-run. Yalnız ayrı test kaydı, açık izin, oyun penceresi odakta ve güvenli senaryo olduğunda:
python3 x11_guarded_driver.py --pid "$PID" --title "$EXACT_TITLE" --window-id "$XID" --start-ticks "$START_TICKS" tap --key w --hold 0.05 --execute
# Yeni, kişisel ve paylaşılmayan dosya:
python3 x11_guarded_driver.py --pid "$PID" --title "$EXACT_TITLE" --window-id "$XID" --start-ticks "$START_TICKS" observe --out /tmp/qa-private-unique.png
```

Normal foreground XTEST yalnız standart OS davranışıdır, istemci kabul etmezse test BLOCKED; başka giriş tekniği/bypass yok. Bir hareket algılanmıyorsa tekrar tekrar tuş gönderme. Bu araç doğrudan oyun teleportu, görev tamamlama, DB düzenleme, gacha veya mouse girdisi barındırmaz. Güvenli otomasyon için process/scene/test fixture uyumu ayrı kontrol gerekir.

### Test kanıtı

Dot bulut CPU, Python 3.12.16. X11 DISPLAY yok, xdotool ve Xvfb kurulu değil; `import` var. Gerçek X11 fake window açılamadı. Bu nedenle **19/19 test** Python stub'ları, gerçek /proc sahiplik ve başlangıç okuması, izole gerçek subprocess CLI sınırı (geçici sahte xdotool executable, fake DISPLAY, sadece log) ile doğrulandı. CLI stub'da dry-run sıfır giriş; execute tam bir keydown + keyup; odak kaybı/pin uyumsuzluğu sıfır ilave giriş. Unit testte odak kaybı ve keydown hatasında finally keyup, ilk release hatasında bir release-only retry, KeyboardInterrupt cleanup, geçersiz key/hold, çoklu aday, yanlış PID/title, geometri, no-DISPLAY ve stub PNG metadata doğrulaması. Final test 1.934s toplam; önceki başarılı tekrar 2.434s. Bir salt-okunur sandbox tekrarı TemporaryDirectory açılamadığından 18 geçip 1 hata verdi; geçici yazma yetkili izole bulut tekrarında 19/19. Bu ortam kısıtı, gerçek X11 sonucu değildir. `python3 -m unittest -v` geçici yazılabilir dizin gerektirir. [Final ham log](test.log). Kullanıcının bilgisayarını/oyununu/kaydını bu prototipin yazarı açmadı.

**Gerçek pencere kontrolü/oyun girdisi ve gerçek screenshot hâlâ test bekliyor.** Root tarafından user-authorized ayrı testte ölçülmesi gerekenler: doğru PID/XID, loopback izolasyon, odak kontrolü, normal input kabulü, release, fiziksel kullanıcı giriş rekabeti olmaması, PNG dekode ve görüntü doğrulaması. Önce safe read-only, sonra dry-run ve yalnız bir hareket. Game UI/quest oracle yok.

## English

This guarded adapter is a separate incremental experiment. It requires a unique exact-title visible X11 window of the expected current-user PID, matching process start ticks, active XID and bounded geometry. The operator must independently confirm the local QA server and disposable save. It never focuses a window, alters game memory/files or bypasses rejected input. A dry-run is the default; explicit execute permits a single whitelisted key held 15–600 ms. Identity rechecks wrap input/capture. Key release is attempted in finally on ordinary failure/interruption, with one release-only retry. Forced termination or failed OS release cannot be guaranteed, and the check-to-action interval is not atomic, so the user must not interact concurrently. Block rather than retry unknown input.

Capture uses ImageMagick's explicit window ID only, no root/full-desktop fallback. It checks bounded PNG metadata, not full decoding, and saves to a new private file. Visibility/occlusion, frame freshness, recognition, and all gameplay semantics remain unverified. Capture output is UNCLASSIFIED and not a game PASS.

Tests: 19/19 on cloud Python 3.12.16, no X11 display, no xdotool or Xvfb installed. Unit stubs plus actual CLI subprocess boundary using a temporary logging stub verified identity checks, no input on default dry-run or identity/focus rejection, only one press/release on allowed execution, release behavior on failure and interruption, geometry/key limits, PNG header metadata checks, and actual local /proc PID identity. The test creates no real key events. A default read-only sandbox repeat failed to create a temp directory; authorized writable cloud rerun succeeded. Actual capture, regular X11 input acceptance, resource use and live game behavior require separately authorized QA verification. Commands in the Turkish section provide the exact interface for this review; never treat test stubs as real game evidence. No personal PC, game, data, save, Colab or paid service was used by this experiment.
