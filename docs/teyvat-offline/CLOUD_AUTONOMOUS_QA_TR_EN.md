# Teyvat-Offline — Bulut Otonom QA / CPU fizibilitesi
**Tarih:** 30 Aralık 2026 · **Durum:** Aşama 1 laboratuvarı; gerçek oyun istemcisi çalıştırılmadı.

## Önce karar
Ücretsiz Colab, kısa notebook içi programlama ve sentetik QA deneyleri için değerlendirilebilir. **Tam gerçek Genshin istemcisini ücretsiz Colab'da sürekli çalıştırmayı şu aşamada önermiyoruz.** Donanım/depoma uyumsuzluğu ve kullanım izni ayrı kapılardır; biri geçse diğerinin geçtiği anlamına gelmez.

| Kapı | Ölçüm / kaynak | Şimdiki karar |
|---|---|---|
| Ücretsiz CPU | Colab VM CPU/RAM/disk dinamik, kullanıcı kendi notebook'unda ölçer | Bekliyor; GPU/TPU seçilmeyecek |
| Grafik | Wine, Xvfb (yalnız kısa yerel sanal görüntü), OpenGL yazılım render ve Vulkan özellik/sentetik çizim ayrı | Bekliyor; çizim başarılı olsa bile DX11 oyun uyumluluğu kanıtlanmaz |
| Sunucu | Java ve MongoDB geçici, loopback, sentetik kayıtlar | Kısa QA işi; gerçek Teyvat kaynakları/oyun dosyaları yok |
| Drive | Küçük sentetik dosyalarda yaz/oku, SHA, çoklu dosya gecikmesi | Ölçülecek; oyun dosyalarını yükleme yok |
| Otonom bot | Kendi oluşturduğumuz sentetik görüntü ve olay ortamı | Prototip; gerçek istemcide kullanım yok |
| Yetki | Colab ve oyun lisansı/kullanım şartlarını ayrı incele | Uzak kontrol, resmi sunucu, koruma aşma yok |

## 1. Resmî gereksinimler
HoYoverse [PC sistem gereksinimleri](https://support.hoyoverse.com/hc/en-us/articles/52089402685593-What-are-the-system-requirements-to-play-Genshin-Impact) Windows 10 64-bit, 6. nesil Intel i5 veya eşdeğer Ryzen, 8 GB RAM, GTX 1050 sınıfı ya da Iris Xe eşdeğeri ve DX11 minimum; Windows 10/11, 7. nesil i7 veya Ryzen 5000 sınıfı, 16 GB RAM, GTX 1060 6GB öneriyor. Sayfa 110 GB boş PC depolaması belirtiyor ve güncellemelerle artabileceğini söylüyor. [7.3 duyurusu](https://genshin.hoyoverse.com/m/en/news/detail/168312) PC ön yükleme için 10 GB diyor; **bu tam istemci boyutu değildir**. Projenin daha önce kaydedilmiş tek ses paketli 7.3 istemci boyutu yaklaşık 162,2 GB; bu tur herhangi bir dosya okunmadı, yeniden ölçülmedi. Yerel kurulum için planlama hedefi (resmî minimum değil) 200–220 GB boş SSD, sunucu+istemci için en az 16 GB RAM, desteklenen GPU; gerçek sürüm/kurulum boyutunu ayrıca doğrulamadan indirme yapılmaz.

Wine bir Windows API uyumluluk katmanıdır ([WineHQ](https://www.winehq.org/)); oyun desteği veya anti-cheat uyumluluğu garanti etmez. Mesa [LLVMpipe](https://docs.mesa3d.org/drivers/llvmpipe.html) CPU'da OpenGL; [Lavapipe](https://docs.mesa3d.org/sourcetree.html) CPU'da Vulkan sağlar. Yazılımsal rasterizer API desteği GPU'ya eşit hız anlamına gelmez. Xvfb grafik sürücüsü değildir; sadece yerel sanal görüntü hedefi. Küçük Vulkan cihaz listesi/çizimi ya da Wine PE testi Genshin'in çalıştığını göstermez; resmi olarak Linux istemci belirtilmiş değildir.

## 2. Kendi bulut ortamımızda ilk ölçüm (30 Aralık)
| Değer | Ölçülen |
|---|---|
| Mimari / OS | x86_64, Debian 13 |
| Görünür CPU | 9 mantıksal işlemci, affinity 9; fiziksel model/kota doğrulanamadı |
| RAM | 9.7 GiB toplam, örneklemde ~9.1 GiB kullanılabilir |
| Disk | 20 GiB, 19 GiB kullanılabilir |
| GPU render cihazı | /dev/dri/renderD128 veya /dev/nvidia* yok |
| Java | OpenJDK 21.0.13.1 çalışıyor; javac binary yok |
| Mongo/Wine/Xvfb/glxinfo/vulkaninfo | PATH üzerinde yok |

Bu gerçek Dot bulut ölçümüdür, **Colab ölçümü değildir**. 20 GiB disk, tam 7.3 oyunu için yetersiz. Kullanıcı cihazında komut/işlem yapılmadı, eski save ve çalışan adaylar korunuyor. Bulut oturumları kalıcı donanım garantisi vermez.

## 3. Depolama ve aktarım kararı
Drive bir arşiv/rapor/checkpoint deposu olarak kullanılmalı, MongoDB'nin canlı veritabanı veya oyunun 2.000+ varlığı için çalışma diski olarak değil. [Colab FAQ](https://research.google.com/colaboratory/faq.html) Drive mount'ta çok sayıda küçük I/O, kota, bölgesel gecikme ve kesinti riskleri olduğunu; veriyi gerekirse arşivleyip yerel VM diskinde açmanın daha uygun olabileceğini belirtir. Büyük dosya yok. Sentetik benchmark, 1/10/32 MiB ve küçük dosya I/O'yu yerel disk ile karşılaştırır, hash doğrulaması yapar. İlk okuma/ikinci okuma önbellek farkını ayrı raporlamak gerekir; mount'un cache ölçümü ağ throughput'ı sayılmaz. Örnek kaba 162,2 GB aktarım hesabı: 10 MB/s ~4,5 saat, 25 MB/s ~1,8 saat, 50 MB/s ~54 dk, 100 MB/s ~27 dk. Bunlar tek yön, ideal ardışık transfer; gerçek ölçüm/proje indirmesi değildir; oyun başlangıç/FPS tahmini değildir.

## 4. Uyum ve sınırlar
- [Colab kullanım kuralları](https://research.google.com/colaboratory/faq.html#which-activities-are-restricted-in-colab) ücretsiz yönetilen oturumlarda uzak masaüstü/SSH, notebook arayüzünü baypas eden web arayüzü ve dağıtık worker'lara izin vermiyor; tüm yönetilen oturumlarda kötüye kullanım, proxy bağlantısı, torrent/P2P, dosya/medya hizmeti ve kısıtları aşma yasak. Kısa notebook içi sentetik test, ayrı GUI uzaktan erişimi veya hizmeti yok. Colab ücretsiz kaynaklarını garanti etmiyor ve oturumu sonlandırabiliyor; sürekli otonom gerçek istemci için izinli bir ortam ve ayrı değerlendirme gereklidir.
- [Colab Ek Koşulları](https://research.google.com/colaboratory/tos_v6.html) ve [HoYoverse koşulları](https://genshin.hoyoverse.com/en/company/terms) dikkate alınmalı. HoYoverse lisansı yeniden üretme/uyarlama, tersine mühendislik ve izinsiz kullanım kısıtları içeriyor. Açık kaynak sunucu kodunun lisansının, oyun istemcisine veya varlıklarına uygulanacağını varsaymıyoruz. Gerçek istemci/otomasyon yalnızca yetki ve lisans uygunluğu açıkça doğrulanırsa farklı bir araştırma konusu olabilir. Bu aşama bağımsız, özgün sentetik testlerdir; orijinal veri/assets, koruma aşma, resmi hizmetler veya oyun dosyası aktarımı yok. 
- Kullanıcı CPU **None** seçmeli, ücretli CU satın almamalı/harcamamalı. Runtime donanım kontrolü ücret durumunu ispatlamaz; Colab hesap arayüzünden ücretsiz çalıştığını kontrol etmek gerekir. Oturumları uzatmaya dönük keepalive yok. Testler sonlu ve temiz kapanır.

## 5. Çalıştırma sırası
1. Drive'daki 01 notebook: donanım ve grafik/Drive ölçümleri. Opsiyonel paket yükleme sınırları notebook içinde gösterilir; izin verilmeden büyük indirme yok.
2. 02: sentetik otonom bot ve kontroller. Gerçek istemciye hiçbir komut göndermez.
3. 03: izole Java/Mongo smoke, sentetik kayıt/geri yükleme. Mevcut araç yoksa sonuç SKIP/BLOCKED; PASS uydurulmaz. 
4. Notebookların ürettiği JSON raporlarını gönder. Runtimeların sonuçlarını ayrı karşılaştıracağız.

**Kabul ölçütü:** FAIL/SKIP/PASS ve TESTED/SIMULATED/UNRUN ayrımı, yerel ve Drive SHA eşleşmesi, sentetik botun normal senaryo ilerlemesi ve hata halinde güvenli duruşu, izole DB'nin veri bütünlüğü. Bir grafik probe PASS sonucu gerçek oyun için GO değildir. Şimdilik tam istemci denemesi için NO-GO; ücretsiz CPU ile sunucu/sentetik test verimini ölçelim.

## English summary
Short interactive CPU notebook tests only. No game assets, remote-control service, protection bypass, paid compute, or user's machine. Current Dot cloud runtime has 9 visible logical CPUs, 9.7 GiB RAM and 19 GiB free disk, no GPU render device; not a Colab measurement. Full client remains out of scope pending rights, platform permission, and adequate compatible hardware/storage. Synthetic QA is not native gameplay proof.
