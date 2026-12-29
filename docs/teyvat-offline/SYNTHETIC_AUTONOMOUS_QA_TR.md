# Sentetik özerk QA — mimari ve doğrulama (TR)

**Teslim:** 02_Synthetic_Autonomous_QA.ipynb, synthetic_qa_bot.py, test_synthetic_qa_bot.py, raw synthetic-run, doğrulama logları ve SHA256 manifesti. Bu çalışma yalnızca küçük özgün sentetik görev dünyasıdır. Genshin istemcisi, varlıkları, protokolü, hesapları, otomatik gerçek oyun kontrolü, ekran yakalama veya bağlanma yolu içermez. Gerçek oyun botu veya oyunun tamamlandığı iddiası değildir.

## Kullanım

1. Özel Drive klasöründeki 02_Synthetic_Autonomous_QA.ipynb dosyasını Google Colab'da açın.
2. CPU çalışma zamanı seçin (Donanım hızlandırıcı=None), ücret/plan durumunu Colab panelinde doğrulayın ve ilk kod hücresinde yalnız `FREE_CPU_CONFIRM = False` satırını `True` yapın. Aksi halde notebook güvenli biçimde durur. GPU/TPU env veya cihaz belirtisi görülürse çalışmaz; bu ücret/kredi garantisi değil, manuel plan kontrolüne ek korumadır. GPU gerekmiyor. Herhangi bir pip kurulumu, model indirmesi, ücretli API veya ağ işlemi hücrelerde yok.
3. Dört kod hücresini sırayla çalıştırın. Bağımsız testler başarısızsa sonraki hücreye geçmeyin. Notebook kaynak ve test kodunu içinde taşıdığı için GitHub veya başka dosyaya ihtiyaç duymaz.
4. Son satırlarda beklenen sonuç 16/16, birim testi 9/9 ve arşivin tam yolu, hash'i görünür. Her çalıştırma farklı tmp dizinine yazılır; eski veriye dokunmaz.
5. Colab Dosyalar panelinden bu ZIP'i isteğe bağlı alın; veya notebook'ta verilen isteğe bağlı files.download satırını kendiniz çalıştırın. Drive mount otomatik yapılmaz. ZIP'i özel Teyvat_Cloud_QA klasörünüze kendiniz taşıyabilirsiniz. Başka Drive dosyalarına, yerel PC'ye, GPU kredisine dokunulmaz.

Cloud Python 3.12 ortamında gerçek CLI ve notebook dört kod hücresi ayrı çalıştırıldı. Yaklaşık 0.5 s CLI+9 test, 0.4 s notebook tüm kod. Colab başlatma süresi değişebilir; CPU hazırken birkaç saniye, toplam giriş süresi ölçülmedi. Colab üzerinde henüz çalışma yapılmadı. Uygulama Jupyter kernel çalıştırıcısı mevcut olmadığı için notebook JSON içindeki **gerçek kaynak hücreleri** Python compile/exec ile sıralı, yeni namespace içinde çalıştırıldı (4/4). Cloud test harness yalnız notebook onay literalini testte True yaptı (teslimde False kaldı); default kapı ve yapay GPU/TPU env reddi ayrıca ölçüldü. UI/browser/kernel uyumluluğu ölçülmedi. Arşivin ZIP CRC/SHA geri okuması gerçek.

## Mimari

- SyntheticWorld: seed'li 9×7 ızgara, 8 px uniform hücreler, ayrı HUD, özgün sabit palet. Görev sırası move → npc → combat → escort → puzzle → done. Hareket dört yönde ve engellere göre, etkileşim hedefe komşuluk koşulu ile. NPC konuşma adımı, soyut savaş (oyun silahı veya gerçek savaş mekaniği değil), eskorta yaklaşma ve hareket, üç bulmaca adımı; her aşamanın farklı sayaç/konumu vardır.
- İki bağımsız gözlem: StructuredObserver yalnız tanımlı JSON anahtar/tiplerini ve sınırları doğrular; ImageObserver yalnız RGB piksel matrisini ve frame sıra numarasını okur; HUD/palet/tekil oyuncu/hedef/engeller. Görüntü yolu structured verileri veya dünya iç durumunu çağırmaz. Sentetik palet bilinir, gerçek karmaşık görsel algı, OCR, object detection veya oyun haritası değildir.
- Her görev türünün ayrı adaptör girişi vardır. İlk prototipte beşi ortak güvenli BFS komşuluk/INTERACT politikasını kullanır; ayrı karmaşık savaş karar modeli, NPC dil işleme veya gerçek bulmaca eylemi geliştirilmiş değildir. Adaptörler normalized Observation alır; gizli simülasyon durumu ve işletim sistemi komutları yok.
- Watchdog: sıralı ve monoton frame; yalnız ardışık aşama geçişi; max_steps100, stuck_limit3, max_retries2. İlerleme fingerprint'i phase/player/target/remaining, zaman veya seq değil. Tekrar durumunda WAIT + yeniden planlama; süre/adım sınırı, eksik/bozuk gözlem, erişilemeyen hedef, aşama atlama, aksiyon reddi/malformed cevabı halinde FAIL. Script veya quest state zorlanmaz. Gözlem/step sentez çağrısı anında döner; dış çağrı takılmasına karşı gerçek duvar saati timeout veya watchdog prosesi yoktur çünkü gerçek dış çağrı yok. Gelecekte izinli servis tabanlı QA için process-level timeout eklenmesi gerekir.
- Eylem listesi N/E/S/W/INTERACT/WAIT dışındaki her şey reddedilir. Bu yalnız sentetik dünyada soyut eylemdir; klavye, fare, ADB, SSH, uzak masaüstü, gerçek oyun veya sistem komutu değildir.
- JSONL rapor: sequence, aşama, action, normalized observation SHA256, accepted/changed/retry, terminal summary. Kaynak veya dış kullanıcı verisi yok. Aynı seed ve modda olay kayıtları, ekran görüntüsü hash'leri tekrar üretilebilir. Terminal/failure için en fazla bir 72×64 RGB PNG; açık bir ekran programı yok. Limit ile 0 screenshot seçilebilir. Dosya üzerine yazma yok, her run farklı klasör. PNG standart kütüphane PNG encoder ve CRC; binary dosya yalnız sentetik görüntüdür.
- Dış sistem entegrasyonu veya gerçek headless oyun bağlantısı yoktur. Gerçek istemciye geçme kararı ayrı izin/teknik/uyumluluk ve kaynak incelemesi gerektirir. Bu prototip yalnız mimari kararlar, otomatik test koşullarının işleyişi ve fail-closed alıştırmasıdır.

## Ölçümü yapılmış sentetik sonuçlar

4 seed × 2 bağımsız observation modu = 8 olumlu test, her iki modda aynı işlem sayısı: 11=68, 29=60, 47=64, 83=62. Sekiz olumsuz vaka beklenen FAIL:

| Fault | Mod | Sebep | Adım |
|---|---|---|---:|
| Hareket donmuş | image | stuck_retry_limit | 9 |
| Eskort donmuş | structured | stuck_retry_limit | 55 |
| Hedef erişilemez | image | no_reachable_target | 0 |
| Hedef eksik | structured | observation_invalid | 0 |
| Bir piksel bozuk | image | observation_invalid | 0 |
| JSON counter bozuk | structured | observation_invalid | 0 |
| Eski seq | image | stale_observation | 1 |
| Bilinmeyen phase | structured | observation_invalid | 0 |

**16/16 beklenen sonuç**, 8/8 sentetik olumlu, 8/8 kontrollü güvenli başarısızlık; **9/9 bağımsız unittest**, pozitif mod eşliği, illegal action, malformed response, exception, phase jump, schema/pixel corruption, watchdog, deterministic raw log, no overwrite/screenshot CRC ve sınır testleri. "FAIL" beklenen negatif vakalarda doğru sonuç; gerçek oyun ilerlemesi değil.

## Sonraki güvenli adım

1. Bu bağımsız harness'e daha çok özgün senaryo (rotation, camera viewpoint, moving obstacles, ambiguity, event reordering) ekle ve yanlış pozitif/negatifleri ölç.
2. Gözlem hatası, event replay ve state machine sınırlarını gerçek istemciden bağımsız doğrula.
3. Elde bulunan yetkili offline server loglarının yalnız numeric/sanitized sözleşme crosswalk testlerini ayrı çalıştır; botu gerçek oyun yerine kullanma.
4. Gerçek oyun ortamına yönelik sonraki çalışma ancak izinli ve koşulları doğrulanmış iş akışıyla, ayrı araştırma/test planı olarak değerlendirilir.

Yeniden üretim: Python3, standart kütüphane.
```sh
python3 -B -m unittest -v test_synthetic_qa_bot.py
python3 -B synthetic_qa_bot.py --output synthetic-run-new
```
Notebook aynı kodu embed eder ve doğrudan çalıştırır. Cloud ölçümü, simülasyon sonucu ve henüz yapılmamış Colab/gerçek oyun testleri ayrılmıştır.
