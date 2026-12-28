# İlk geliştirme kayıtları

## Kaynak

- Upstream: propanisen/Grasscutter, v7.3.0-15, `d39e7352260b8962eec408096401da895a0aa840`.
- Deney dalı: `community/f2p-baseline`.
- Ortam: Linux x86-64 bulut, ~9,7 GiB RAM, 9 sanal CPU, 20 GB disk; kullanıcının cihazı kullanılmadı.
- Temurin JDK 21.0.13.1, resmi JDK arşivi SHA256 `bb8a93f9ae6e7a693b2b721e85dbeff26ae1a77447985a8d7afcdd9c7cf6222e`.
- Gradle 9.9.3, resmi zip SHA256 `4f2135b741f272acc88c168a52202a0a63fceee0cd61ee753da79694cd2b1e4b`.
- JDK eksikliği ve kurumsal ortam TLS güven zinciri çözüldü; mevcut sistem güven deposu kullanıldı, sertifika doğrulaması kapatılmadı.

## Deney 01: ücretsiz doğal ilerleme profili

`tools/teyvat-f2p-profile.py`, varsayılan olarak yalnızca önizleme yapar. İşlenen JSON şeması 20; otuz üç seçili alanın varlığı ve tipi kontrol edilir. Çıktı ayrı, yazma izni 0600 ve mevcut dosyayı üzerine yazmaz. Mevcut geçmiş, ağ ve veritabanı ayarlarına dokunmaz. 7/7 Python testi geçti. Gerçek oyun testi yapılmadı.

## Deney 02: Java referansı

İlk koşuda yalnızca `integration` etiketi dışlandı. 2.545 test: 244 başarısız, 8 atlandı, 2.293 geçti. Kesinlikle bir temiz 7.3 CI sonucu değildir. Upstream CI ayrıca eski 7.2 protokol testlerinin `pending73` etiketini dışlar. Sonuçlar [baseline dosyasında](baseline-all-nonintegration.json) korunmuştur.

## Deney 03: DailyTaskLoginSyncTest 7.3'e uyarlama

Bu sınıf 7.2'nin 26315 ve 27757 opcode'larını bekleyerek test ediyordu. Mevcut 7.3 PacketOpcodes ve gönderim sınıfları sırasıyla 26810 (DailyTaskDataNotify) ve 5059 (WorldOwnerDailyTaskNotify) kullanıyor. İlk koşuda sınıfın 9 testi eski opcode beklediği için başarısızdı; üretim sunucu mantığı değiştirilmeden yeni sayılarla denetim yapıldı. Board içeriği, yeniden giriş, şehir seçimi, ödül durumu, yeniden oluşturma ve kaydetmeme iddiaları aynen korundu. `pending73` etiketi bu sınıftan kaldırıldı.

Hedefli Java koşusu: 24/24 başarılı, 0 atlama. DailyTaskLoginSyncTest 9, DailyTaskRewardRecoveryTest 1, GachaRotationTest 8, SceneFallbackSpawnTest 4 ve WelcomeMailsTest 2. [Sonuçlar](targeted-tests.json).

Bu, mevcut sunucu davranışını doğrulayan bir test katkısıdır, oyun istemcisinde görevlerin eksiksiz çalıştığı iddiası değildir. Upstream'e gönderilecek olası PR yalnız bu küçük testi ve kanıtı içerirse daha kolay incelenir; henüz PR açılmadı.

## Deney 04: upstream CI ile eşdeğer genel koşu

Upstream CI ile aynı etiketler dışlandı: integration,pending73. 9 uyarlanmış test artık CI kapsamına girdi. Toplam 2162 test: 2156 başarılı, 0 başarısız, 6 atlandı. Gradle 1 dakika 32 saniyede başarıyla tamamlandı. [Makine okunur sonuç](ci-suite-results.json). Oyun istemcisi, gerçek MongoDB veya oyun kaynakları kullanılmadı.

## Kurulum öncesi

- Oyunun 7.3.0 sürümü resmi kaynaktan edinilecek, dosyaların sürümü kontrol edilecek. Bir dil paketiyle upstream tahmini yaklaşık 158–162 GB; gerçek boyut istemciye göre doğrulanmalı.
- Açık kaynak Java sunucusu için ayrı bir dizin; Java 21, MongoDB, kaynak gereksinimleri ve launcher uyumluluğu gerçek cihazda daha sonra incelenecek.
- Bu dal oyun istemcisi, oyun varlığı veya yetkisiz sızdırılmış kaynak dağıtmıyor. Gerekli kaynakların edinim ve kullanım yetkisi ayrı doğrulanmalı. Eksik kaynak varsa çevrimdışı oynanış hazır denmemeli.
- İlk save'in yedeği, ayrı test hesabı ve sürüm sabitleme. Şu an kullanıcının cihazına indirme yapılmadı.
