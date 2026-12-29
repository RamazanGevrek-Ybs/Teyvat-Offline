# Synthetic visual dry-run P0 / Sentetik görsel kuru koşum P0

**2026-12-29 · isolated experiment only**  
This is an intentionally small proof of a classifier/guard contract, not a game bot. All frames are generated from abstract original 80×50 grayscale patterns. Nothing was captured from or sent to Genshin, any real application, the user's PC, or the server. No network, paid API, GPU, Colab, game assets or data used. No input capability exists in the code.

## Türkçe

Bu prototip üç soyut durum (BUTTON, LOADING, ERROR) ve UNKNOWN sınıfını test eder. Üç özgün şablon, normalize ortalama mutlak piksel farkı, en düşük fark ve ikinci aday arası marj. Şablon eşiklerinin (en fazla 0.025 fark ve en az 0.060 marj) anlamı yalnız sentetik desenlerde geçerli; gerçek oyuna taşınamaz. İlk 0.020 marj taslağında kararsızlık dalı örneklerde çalışmamıştı; sentetik tasarım analiziyle 0.060 ve iki yakın karışım eklendi, sonuçlar aşağıda. Odak kaybı ve 500ms üstü/eski, negatif, sonsuz, NaN yaşlar güvenli UNKNOWN; bu değerler dışarıdan **sentetik olarak sağlanır**. Gerçek X11 odak doğrulaması veya saat/karesel yaş ölçümü yapılmamıştır. Dosya biçimi P5 PGM'nin yalnız sabit 80×50×8-bit alt kümesi; bozuk giriş UNKNOWN veya parser uyarısı. 

### Ölçülen sonuç

Ortam: Dot bulut CPU, x86_64, Python 3.12.16; Python standard library only. 9/9 birim testi. İki farklı seed ile her biri 65 örnek, 25 tekrar (toplam 130 vaka satırı, birbirine benzer sentetik şekiller; 3.250 çıkarım çağrısı). 39 etiketli temiz/az gürültülü durum + 26 bilinmeyen her seed. Aynı şablonlar kullanıldığı için bağımsız gerçek dünya genelleme testi değildir.

| Ölçüm | seed 20261229 | seed 13057393 |
|---|---:|---:|
| Sentetik vaka doğru | 65/65 | 65/65 |
| UNKNOWN olması gereken vakada etiket atanması | 0/26 | 0/26 |
| Açık kararsızlık reddi | 2 | 2 |
| Odak yok reddi | 3 | 3 |
| Eski/geçersiz kare reddi | 6 | 6 |
| Eşleşme yok | 15 | 15 |
| Median karar (ms) | 0.546427 | 0.530533 |
| P95 karar (ms) | 0.885520 | 0.837858 |

İki benchmark'ı içeren tek Python işleminde zirve RSS **12416 KiB (12.125 MiB)**. Süre sadece 80×50 sınıflandırma, capture/OCR/X11/oyun/FPS gecikmesi değildir. Testler sınırlı dosya biçimi, geometrik boyut, bilinmeyen durum, odak ve yaş guard'ı ve belirsiz eşleşmeyi kapsıyor. Hiç gerçek oyun PASS'i yok. Gerçek ekran yakalama, focus ve zaman damgası bağlama, ekran örtülmesi/kararması, çözünürlük/locale çeşitliliği, kalibrasyonun bağımsız gerçek fixture'lar üzerindeki false positive oranı, gerçek kullanıcı donanımı ve CPU performansı **doğrulanmadı**.

### Yeniden çalışma
```sh
cd qa/visual_dry_run
python3 -m unittest -v
python3 visual_dry_run.py evaluate --seed 20261229 --repeat 25
python3 visual_dry_run.py evaluate --seed 13057393 --repeat 25
python3 visual_dry_run.py fixture BUTTON /tmp/qa-button.pgm
python3 visual_dry_run.py classify /tmp/qa-button.pgm --synthetic-focus-asserted --synthetic-age-ms 10
python3 visual_dry_run.py classify /tmp/qa-button.pgm  # default UNKNOWN, exit 2
```
Ölçüm ham vaka satırları ve confusion matrix: [evaluation.json](evaluation.json). Hash'ler:
```
ef33f46c675cc3dbc7e67e9b2f106472ce30c876745569669a773579bad28f18  visual_dry_run.py
49cb8d37e93a0aa7ec6e949418ea7a4b92337e5fbfdadae3fb3a594d9a5924e0  test_visual_dry_run.py
e7fc587b63294956ad69d506231efcc3829af43df0bad23c22a4ac565af30b29  evaluation.json
```

İleriye dönük küçük adım: ayrı cloud mock-window ya da bağımsız üretilen sentetik görüntü fixture'ları ile gerçek capture adapter (salt okunur, no input), zaman damgası/odak kaynağı guard'ı. Bu denenmeden kullanıcının bilgisayarına kurulum yok. Sonra ayrı izinle kullanıcıya en az müdahale gerektiren kısa gerçek ekran dry-run. Yalnızca görsel etiket "PASS" değil; gerçek mekanik için bağımsız sunucu ve istemci kanıtı zorunlu.

## English

The P0 proves that a small classifier can label three original abstract shapes and reject stale, invalid, unfocused, mismatched or near-ambiguous synthetic frames. The detector is deliberately fail-closed and has no input, real screenshot or network API. Its focus/age parameters are synthetic caller assertions, not real X11 validation. The cutoff and margin were chosen with knowledge of synthetic template geometry; not tuned/validated on game data. A near-mixture negative tests the ambiguity branch explicitly.

Actual measurements: x86_64 cloud CPU, Python 3.12.16, 9/9 unit tests, 65/65 synthetic cases at each of two seeds, zero label assignments on the 26 negative cases per seed, 1,625 classifier calls per run, medians 0.546427 and 0.530533 ms, p95 0.885520 and 0.837858 ms; combined process peak 12,416 KiB RSS. The two fixture seeds reuse the same three simple patterns and are not independent gameplay coverage. Benchmark excludes capture, OCR, full-screen image processing and the client. See raw rows and reasons in the adjacent JSON. PGM parser is intentionally limited to our generated format. CLI returns code 2 on UNKNOWN. No live client evidence, no real input simulation, no user save access and no gameplay fix claimed.

Reproduce using the commands in the Turkish section. Follow with a bounded read-only synthetic-window capture test (no input), then a separately authorized actual X11 dry run using genuine focus/time metadata, capture health and independent representative frames, before ever adding controlled ordinary game-client input. Do not bypass rejected input or security controls. Real visual QA must correlate client observations with independent read-only server events; unknown or disagreement is not success.
