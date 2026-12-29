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

## 6. İlk laboratuvar sonuçları ve teslimat

**Gerçek Dot bulutu, Colab değil:**
- Drive connector üzerinden rastgele, özgün 1 MiB dosya 5,021 sn (0,199 MiB/sn), 10 MiB 7,115 sn (1,405 MiB/sn) uçtan uca upload çağrısı. Google metadata boyutu ve SHA256 2/2 eşleşti; bu ağ linki veya Colab mount hızı değildir. 11 MiB dışında oyun yüklenmedi. 01 yerel I/O: 1, 10, 32 MiB ve 16×4 KiB sentetik dosyaların tümü SHA doğrulandı; cache nedeniyle ham hızlar disk donanımı benchmarkı olarak yorumlanmamalı.
- 01 notebook 6 kod hücresi cloud Python'da çalıştırıldı, Colab varlık işareti testte simüle edildi; ücretsiz CPU onayı/accelerator kontrolleri dahil 8/8. Grafik/Vulkan/Wine araçları olmadığı için SKIP, Colab'da gerçek kurulum/Drive mount henüz yok. İsteğe bağlı apt planı 64 MiB grafik, 128 MiB Wine ve 512 MiB Wine disk üst sınırı; plan belirsiz/uyumsuzsa durur. Builtin Wine cmd ve custom PE ayrı probes.
- 02 sentetik bot: 9/9 bağımsız test, 16/16 beklenen senaryo (8 tamamlanma + 8 güvenli duruş). İki ayrı gözlem kanalı (özgün RGB görüntü / yapılandırılmış olaylar), deterministik rota ve davranışlar, beklenmeyen/eskimiş gözlem, tıkanma, hedef yoksa fail-closed. Dört notebook hücresi gerçek cloud Python'da çalıştırıldı; GPU/TPU olumsuz kontroller ve doğrulama kapısı geçti. 56 dosya ZIP CRC/SHA doğrulandı; gerçek oyunla etkileşim yok.
- 03 Java/Mongo: 7/7 birim testi; Java 21 gerçek source-file compile/run PASS (JDK compiler module), Mongo SKIPPED: mongod+pymongo yok. Debian'da opsiyonel bootstrap güvenli biçimde ağdan önce durdu, 0 bayt. Colab Ubuntu jammy/noble x86_64 için opsiyonel resmi imzalı paket ve hash kontrolleri, en fazla 48 MiB/100 sn; Mongo gerçek CRUD/restart/restore henüz çalıştırılmadı.

| Notebook | SHA256 (Drive metadata ve kaynak eşleşti) | GitHub sabit kaynak |
|---|---|---|
| 01 CPU/Graphics/Drive | 6f31d83b4604d30db7cdc98cbc81d5e9b348350bc34e75fd673d3983ce538db4 | [Notebook](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/ab8caca9b220298e284e4a180aab421ab2bf7b73/qa/cloud-environment/01_Colab_CPU_Graphics_Drive_QA.ipynb) · [rapor](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/ab8caca9b220298e284e4a180aab421ab2bf7b73/qa/cloud-environment/README_TR_EN.md) |
| 02 Sentetik bot | f231426e894b2e765b766b4711755f164c6067cf68e73c2c3ce622e3cc5ae53b | [Notebook/kod/test](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/a715b7af356d1db307eb2dcce5b66eb674a508e1/tools/qa/cloud-synthetic) · [mimari](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/a715b7af356d1db307eb2dcce5b66eb674a508e1/docs/teyvat-offline/SYNTHETIC_AUTONOMOUS_QA_TR.md) |
| 03 Java/Mongo | f466e7a817333055f9d751720ba2fb71f75d66231a46f162cb01f7391831d04d | [Notebook/kod/test/ölçüm](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/3a53dafdd20c662ad15a6ff8a950689fa5402380/qa/cloud_qa_java_mongo) |

### Kullanıcı çalıştırma
Her notebook ücretsiz standart CPU (Hardware accelerator=None) doğrulandıktan sonra ilk hücredeki FREE_CPU_CONFIRM / CONFIRMED_FREE_CPU değerini True yap. 01 tam test için INSTALL_SMALL_GRAPHICS, INSTALL_OPTIONAL_WINE ve MOUNT_DRIVE_AND_TEST True; 03 Mongo eksikse ALLOW_OFFICIAL_BOOTSTRAP True. Kurulumlar ağ/izin/limit nedeniyle BLOCKED/SKIPPED olursa bunu sonuç olarak gönder; kısıt aşımı yok. 02 hiçbir paket indirmez. Sonuç JSON veya notebook çıktılarının tamamını paylaş. Notebooklar sıralı ve bağımsız çalışabilir, mevcut kullanıcı kaydına dokunmaz. 

**Kısa sonuç:** bu araştırma için GO, tam gerçek istemci için henüz NO-GO. Kullanıcı PC ve interneti kullanılmadı; ücretli CU yok; gerçek Colab sonuçları bekleniyor. 

## 7. İlk gerçek Colab CPU sonuçları (30 Aralık 00:50 TRT)
[Ham rapor, byte-exact SHA doğrulaması](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/d0f9278cbf94baa95ffea93b967bc9e721d6d5d0/qa/cloud-environment/results/20261230_cpu01_report.json), SHA256 d987173a3d4ef84658ec1fd0c5886c8e5176f294bf617b55b6935b334337b89a; Drive metadata ve cloud readback eşleşti, kişisel kimlik/credential bulunmadı. Kullanıcı ücretsiz CPU seçtiğini bildiriyor; notebook billing otomatik ispatlamıyor. 2 görünen CPU, 12.67 GiB toplam RAM (11.57 GiB available), 225.73 GiB boş disk. Önceki Dot bulutundan farklı. Sistem Ubuntu Noble, Mesa install başarılı (19.1 MB indirme, 103 MB disk, 6 yeni paket, upgrade0). Xvfb geçici ekranı çalıştı, OpenGL Mesa25.2.8 llvmpipe LLVM20.1.2 OpenGL4.5/ES3.2; Vulkan1.4.318 fiziksel cihaz API, cihaz CPU llvmpipe, 20 kare demo PASS0.317s. GLXgears5s 1062.342 FPS: yalnız küçük sentetik demo, planlı timeout; gerçek oyun FPS'i değildir. Wine SKIP, apt planı 107MB download/688MB installed, 12 yeni, upgrade0; önceki512MiB diskte BLOCKED; kullanıcı 1GiB üst sınırı istedi, daha büyük/uncertain durumda yine durmalı.

| Boyut | Yerel yaz / okuma doğrula MiB/sn | Drive yaz / okuma doğrula MiB/sn | SHA |
|---|---:|---:|---|
| 1MiB | 78.901 / 221.847 | 81.536 / 68.031 | eşleşti |
| 10MiB | 261.655 / 278.476 | 267.955 / 149.683 | eşleşti |
| 32MiB | 284.390 / 282.556 | 361.049 / 169.029 | eşleşti |
| 16×4KiB | 0.638 / 91.879 | 0.339 / 2.478 | eşleşti |

Mount cache ölçümüdür, bağımsız uzak depolama/network throughput kanıtı değildir. Küçük dosya gecikmesi daha büyük fark yaratır. 225.73GiB boş disk nominal olarak önceki yaklaşık162.2GB istemci + başlatma alanına yaklaşsa bile CPU2, RAM12.67GiB ve gerçek GPU yok: tam istemci için izin/donanım NO-GO kararı değişmez. Kullanıcı önceki oturumu bitirdi; ayrı 04 Wine ve 05 dokulu 3D notebookları sıfırdan standard CPU'da bağımlılıkları sınırlı kuracak. Oyun indirilmez.

## 8. Fresh-runtime follow-up teslimatı
- 04 standalone Wine notebook [c61f103](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/c61f1037b98f23c147114d3b5f0f96d80052dd56/qa/cloud-wine-continuation/04_Colab_Wine_Continuation.ipynb), SHA256 1d6e5954f9b4b301d1211f323c1803e64586f365c3226b21be973463198dba32, Drive SHA eşleşti. Fresh CPU onayı ardından gerekli bağımlılıklar varsayılan kurulur: Wine 128MiB download/1GiB ek disk, compiler 96MiB/512MiB, graphics64MiB; 0 upgrade/remove ve güvenilir paket planı, disk headroom ve zaman limitleri; index refresh ayrı opt-in. Wine cmd, gerçek küçük özgün Win32 GDI pencere/bitmap FillRect+BitBlt/piksel kontrolü ve ayrı D3D11 WARP device creation. 7/7 plan/guard testleri, dört kod hücresi cloud ortamında yürütüldü (kurulum yalnız testte devre dışı); gerçek Wine/GDI/D3D Colab pending. [Rapor](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/c61f1037b98f23c147114d3b5f0f96d80052dd56/qa/cloud-wine-continuation/README_TR_EN.md).
- 05 standalone CPU textured3D notebook [0aa9020](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/0aa90207848f65bc3515a7c7da5103246005fa5b/tools/qa/cloud-textured-3d), SHA256 8d31374d9a93f049b5b3b580933918f61e373ff7e6dbe90f87599185af409395, Drive SHA eşleşti. Actual Dot cloud llvmpipe Mesa25.0.7 EGL1.5 GLES3.2, 24-bit depth, 2064/6096/18336 triangles, original textured floor/walls/geometric objects, lighting/fog, per-frame motion and glFinish/valid pixel readback. 4 resolutions ×3 density, 12/12 real draw PASS (CLI and complete notebook entrypoint); 1280×720 high 26.34–31.2 FPS across short runs, Dot 9 visible CPUs, llvmpipe4 threads; Colab2 not comparable. Fresh installer missing official Mesa libs only, 80MiB cap, no upgrades, no large package/game, CPU guard/refusal controls. [TR report](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/0aa90207848f65bc3515a7c7da5103246005fa5b/docs/teyvat-offline/CPU_TEXTURED_3D_BENCHMARK_TR.md). Both notebook artifacts direct Drive verified; resulting Colab JSONs pending. No game installation or local user resources.

## 9. Son gerçek Colab ölçümleri ve kapanış (30 Aralık 01:03 TRT)
04 gerçek CPU raporu [arşiv](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/0c1fe4579b0133a47209d3846236a29491afb402/qa/cloud-environment/results/20261230_04_wine_graphics_report.json) SHA f60491c1ad44faf31b5608ca5c5ac66faeb2dc2f0b9ed649ad0106376f44c10e: Wine kurulum planı 107,398,822 bayt, ek disk 688MB; MinGW planı65,046,196 bayt, ek disk401MB; OpenGL ve Vulkan PASS; Wine cmd PASS, Win32 GDI compile+memory/window pixel verify PASS, D3D11 WARP device creation HRESULT 0 PASS. Wine prefix'te 32-bit syswow64 rundll32 c0000135 uyarısı vardı; 64-bit testleri başarılı, 32-bit veya 3D Direct3D çizimi doğrulanmadı. WARP device creation oyun FPS kanıtı değildir.

05 gerçek Colab: [ham 12 satır](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/e977cbfdcb7962a5ec8754d93afcd0ddd90f90e6/qa/cloud-environment/results/20261230_05_CPU_TEXTURED_3D_RESULTS.json), [manifest](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/065fe11fd9cc53801fea2509b0cfc8367a403529/qa/cloud-environment/results/20261230_05_MANIFEST.json), [bağımlılıklar](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/6609d37fbaf3dd3c333fe0903375b16946bdc522/qa/cloud-environment/results/20261230_05_DEPENDENCY_REPORT.json). 12/12 draw+validation PASS, 144 ölçülen frame, 11.90s total, 2 logical CPU Intel Xeon 2.20 GHz, 12.67 GiB RAM, Mesa25.2.8 llvmpipe 2 threads. All 12 image SHA references consistent within manifest; actual user PNGs not uploaded and thus not independently read. All JSON bytes match Drive metadata SHA and GitHub readback.

| Resolution | Low FPS | Medium FPS | High FPS | High p95 ms |
|---|---:|---:|---:|---:|
|320×240|181.87|114.52|58.55|20.97|
|640×360|103.75|66.24|38.17|28.54|
|960×540|53.21|37.43|22.76|46.17|
|1280×720|18.70|13.31|9.70|123.94|

Only procedural scenes; 720p high 9.70 FPS at 18,336 triangles, not actual Genshin quality/performance. Colab user explicitly ended research at 01:03 and will not use Colab further. No full-game download/launch. Previous exact notebook files 01–05 plus sources, original 01/04/05 JSONs, 06 & 07 incomplete drafts (not delivered or run in Colab) archived with SHA/ZIP CRC verification: 29 entries, 294,927 bytes, SHA256 5ef1bce83e11914d1655a0ec454efc7dc4db0d643c5d313f1f3ec82f25d247a5. Private Drive archive verified, originals unchanged. No more Colab tasks planned. New priority lightweight local client QA, cloud-side development and permitted tests only. Do not confuse this archive with a real-client acceptance report.
