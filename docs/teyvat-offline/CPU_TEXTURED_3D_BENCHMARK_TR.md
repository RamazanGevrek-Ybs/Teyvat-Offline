# 05 — CPU dokulu 3B benchmark: gerçek ölçüm ve kullanım (TR)

**Bu bir Genshin performans testi değildir.** Özgün prosedürel 3B ortamın CPU yazılımsal çizim maliyetini ölçer. Gerçek oyun istemcisi, asset, harita, ağ, oyun motoru, fizik, animasyon iskeleti, shader derleme çeşitliliği, karakterler ve oyun botu içermez. Oyun FPS'i tahmin edilmez.

## Taze Colab CPU kullanımı

1. 05_Colab_CPU_Textured_3D_Benchmark.ipynb dosyasını açın. Donanım hızlandırıcısı **None**, plan/ücret panelini ücretsiz CPU olarak kontrol edin.
2. İlk kod hücresindeki `FREE_CPU_CONFIRM = False` satırını yalnız bu kontrolden sonra True yapın. GPU/TPU çevre göstergesi veya /dev/nvidia*/accel* bulunursa durur. Bu, ücret/kredi garantisi değil teknik korumadır.
3. `INSTALL_MISSING_DEPS = True` varsayılan. Python standard library + ctypes, açık Mesa runtime soname'ları EGL/GLES2 ve swrast sürücüsü aranır. Eksikler resmi mevcut apt kaynaklarında `libegl1`, `libgles2`, `libgl1-mesa-dri` ile giderilir. No upgrade/remove, mevcut imzalı apt konfigürasyonu korunur, başka repo eklenmez, apt update yok, resmi URI host allowlist ve 80 MiB paket-planı sınırı, işlem süresi 15+15+60+60 s. Ağ/kurulum yalnız mevcut Colab çalışma zamanında (yerel cihaza değil). Eksik indeks, root izin yok, süre/byte/URI/plan hatası SKIP; fake FPS yok. Cloud'da gerekli kütüphaneler zaten bulundu; gerçek apt indirmesi yapılmadı. Sentetik URI/plan kontrolleri 6/6; gerçek fresh Colab install yolu henüz çalıştırılmadı.
4. Bütün hücreleri çalıştırın. EGL Mesa surfaceless pbuffer ile gerçek GPU kullanmadan çizim; Xvfb/ekran/uzaktan erişim şart değil. Kendi oluşturduğu `/content/teyvat_cpu3d_...` dizini; eski veriye dokunmaz. 3 ısınma + 12 frame, vaka başına 15s hard subprocess timeout, toplam render 120s bütçe, notebook dış timeout 135s. Bağımlılık kurulum süresi ayrı. CPU çalışması bittiğinde runtime'ı kendi tercihinizle kapatın.
5. Son tablo PASS/SKIP/FAIL ve `CPU_TEXTURED_3D_RESULTS.json` yolunu verir. Küçük JSON'u Colab Dosyalar panelinden alıp DOT'a gönderin veya son hücrede yorumlanan files.download satırını elle çalıştırın. 12 PNG otomatik transfer edilmez.
6. İsteğe bağlı `SAVE_TO_DRIVE = True` yalnız siz isterseniz Drive mount ve mevcut özel `Teyvat_Cloud_QA/results/<benzersiz-run>` altına JSON, manifest, dependency report yazar, SHA256 readback kontrolü yapar. Varsayılan False; mevcut dosyaların üzerine yazmaz. Drive klasörü yoksa durur.

## Gerçek teknik tasarım

- CPU only: `LIBGL_ALWAYS_SOFTWARE=1`, `GALLIUM_DRIVER=llvmpipe`, EGL_PLATFORM=surfaceless. Renderer llvmpipe/softpipe değilse vaka reddedilir. LP_NUM_THREADS=min(4, görünür CPU affinity); gerçek thread ayarı ve affinity kaydedilir. Shader/GL draw CPU'nun gerçek Mesa pipeline'ında yürür.
- 4 çözünürlük: 320×240, 640×360, 960×540, 1280×720. Üç tier 2,064 / 6,096 / 18,336 gerçek üçgen (tiled floor, walls, columns, procedural wood/stone/vegetation boxes, hareketli kutu), procedural 256×256 atlas, vertex normals/UV, perspective camera, directional & point lighting, texture sampling, distance fog, depth/culling. Mesh ve UV'ler tamamen özgün, seed'li; gerçek oyun asset'i yok.
- Gerçek GL ES2 shader ve VBO/texture kullanımı; actual software context glGetString, depth bits ve glGetError doğrulanır. Kamera ve hareketli nesne frame'e göre değişir, ilk/son gerçek RGBA SHA256 farklı olmalı, renk örnek çeşitliliği >16, PNG hash doğrulaması. Screenshot çiziminin görseli cloud smoke'ta incelendi: görünür taş zemin, duvarlar, sütunlar, kutular ve yeşil nesneler.
- FPS = 12 / ölçülen toplam frame süresi, frame glFinish ile senkron; shader compile/context init, ilk/son readback ve PNG encoding FPS dışında ayrı wall/readback ölçülür. p50 medyan; p95 nearest-rank, 12 örnekte en yavaş frame'e yakın olduğundan kısa test jitter'ına duyarlı. VSYNC/display yok. Kalabalık yüksek tier ve çözünürlük sonucu kabaca GPU/CPU yük trendi dışında kesin oyun çıkarımı vermez.
- CPU modeli, görünür core/affinity, RAM total/available, per-worker Python+Mesa peak RSS, actual configured llvmpipe threads, EGL/GL renderer/version/property, local PNG ve raw RGBA hashes, frame times JSON. PASS yalnız gerçek render ve nonblank/animation check. Timeout/SKIP/FAIL hiçbir FPS değeri içermez.

## Cloud ölçümleri — Colab değil

Gerçek cloud CPU AMD EPYC 9V74, 9 görünür affinity CPU, 9.73 GiB RAM, llvmpipe 4 thread, Mesa25.0.7 / LLVM19.1.7 / EGL1.5 / OpenGL ES3.2, depth24. Kullanıcının önceki Colab CPU oturumunda 2 görünür CPU, RAM12.67 GiB, Mesa25.2.8/LLVM20.1.2 raporlanmıştı; farklı donanım/scheduler/driver olduğundan bu iki ortamın FPS değerleri birbirine taşınamaz. Yeni Colab run yapılmadı.

| Çözünürlük | CLI low / med / high FPS | Notebook kod hücreleri low / med / high FPS |
|---|---|---|
| 320×240 | 356.27 / 209.05 / 78.33 | 274.06 / 90.36 / 92.75 |
| 640×360 | 141.79 / 201.26 / 71.96 | 274.88 / 168.77 / 91.56 |
| 960×540 | 111.09 / 70.65 / 36.92 | 154.84 / 85.44 / 55.36 |
| 1280×720 | 82.29 / 58.78 / 31.24 | 111.69 / 63.43 / 26.34 |

CLI 12/12 PASS, 7.325s wall, peak RSS103,052 KiB. Notebook gerçek dört kaynak hücresi 4/4 PASS, 12/12 render, 6.722s render wall, peakRSS103,128 KiB. 1280×720 high p50/p95 CLI30.03/53.44ms, notebook28.74/111.92ms. Kısa örnek ve paylaşımlı ortamda yüksek değişkenlik var, her tier monoton değil; tek FPS sayısı yeterli değildir. Her iki JSON dosyasında 12 actual frame timings ve raw/image hash'leri var. Notebook kernel uygulaması cloud'da mevcut değil, gerçek hücreler yeni Python namespace ile sıralı compile/exec edildi; teslim default False gate değişmedi. Cloud test harness ilk hücre literalini sadece testte True yaparak çalıştırdı; default false + synthetic CUDA/TPU gate 3/3, apt plan guard 6/6. Gerçek Colab, GPU, oyun istemcisi ve gerçek oyun FPS ölçülmedi.

## Yeniden üretim ve hash

```sh
python3 -B textured_3d_cpu_benchmark.py --output benchmark-new
```
No dependencies beyond Python stdlib and actual Mesa libraries. Notebook embeds exact source independent of Git. Source SHA256 24f31b6cb70f3ac5f94ae5601b2e2b588ecda8f8007e74e17bf6c6c4c9866987; notebook SHA256 8d31374d9a93f049b5b3b580933918f61e373ff7e6dbe90f87599185af409395. Cloud results are real CPU benchmark evidence, not Colab proof. No Genshin client, proprietary assets, paid GPU, remote input or security bypass.
