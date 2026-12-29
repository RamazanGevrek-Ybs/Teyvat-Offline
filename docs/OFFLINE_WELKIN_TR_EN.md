# Offline Welkin / Çevrimdışı Welkin — experimental candidate / deneysel aday

**Status / Durum:** NOT DEPLOYABLE / KURULMADI. No actual player, real database, client, payment, password, local computer, or Colab operation was used. Gerçek oyuncu, veritabanı, istemci, ödeme veya yerel kaynak kullanılmadı.

## Türkçe

- Tek izinli çevrimdışı istisna: 30 günlük Welkin döneminin başlangıcında 300 Genesis Crystal, her gün ilk girişte 90 Primogem. Bu aday mevcut ilk 300 kristali veya mevcut kartın kalan günlerini ikinci kez vermiyor. Geçmiş giriş tarihlerini saklıyor. Çevrimdışı kaçırılan günler birikmiyor. Birden fazla dönem çevrimdışı kalınmışsa yalnızca güncel dönem açılır; eski dönemler için kristal telafisi yoktur. Dönem çizelgesi önceki bitiş tarihinden 30 gün katlarıyla devam eder.
- Varsayılan/QA MoonCard akışı aynıdır. İki kapı gerekir: NaturalProfilePolicy ve ayrı TEYVAT_OFFLINE_WELKIN_EXPERIMENT=1. Üretim için bu bayrağı **şimdilik etkinleştirmeyin**. Deney aktifken manuel MoonCard uzatma/ödeme ve gece yarısı cron ödülü devre dışı. Günlük ödül girişte verilir; giriş yapılmadan açık kalmış bir oturum gece yarısında otomatik günlük ödül almaz.
- Mevcut Player belgesindeki properties, moonCardStartTime, moonCardDuration, moonCard ve moonCardGetTimes alanları kullanılıyor. Envanterin asenkron geçmiş kayıt yolunu kullanmak yerine aynı Player nesnesinde kesin sabit tutarlar hazırlanıyor. Async Player saveWithRetry yazımları aynı doğal deney kilidinden geçiyor. Sıkı yazım Morphia InsertOneOptions ve Mongo WriteConcern.JOURNALED kullanıyor; hata yutulmuyor. Başarı bildirimleri ancak yazım dönüşünden sonra gönderilir. Belirsiz ACK halinde aynı bellekteki ödül+makbuz durumu tekrar yazılır, tekrar artırılmaz.
- Mevcut 7.3 CardProductRewardNotify paketi kullanılıyor ve testte 30 kalan gün doğrulanmıştır. Gerçek istemcide Welkin animasyonu/arayüzü doğrulanmadı. Yerel sunucu saati/tarih dilimi sabit tutulmalıdır.
- Deneyin sınırı: Mongo/driver gerçekten kurulmadığı için BSON biçimi, journal ACK, süreç çökmesi, iki session yarışması, back-up restore, sürüm migrasyonu ve gerçek istemci kabulü henüz kanıtlanmadı. Aynı nesne kilidi farklı Player örneklerini/süreçlerini kilitlemez. Geçişte iki ayrı örneğin save yarışması ayrıca test edilmeli. Plugin olayları bu özel sabit ödülde tetiklenmez; ItemAddHint/obtained history yolunun atlanması yalnızca bu mekanizmaya özeldir. Giriş başarısız/ACK belirsiz olduğunda normal oturumun güvenle kapatılması henüz kabul edilmemiştir. Bu yüzden kalıcı hesabına/test sunucularına yüklenmedi.

## English

The sole approved offline benefit is 300 Genesis Crystals at each current 30-day subscription period's beginning and 90 Primogems on first login per server-calendar day. Existing active legacy term and recorded dates are retained. Missed days and elapsed offline periods are not backfilled. The next active period maintains the original 30-day cadence. No payment is made.

The opt-in requires both NaturalProfilePolicy and TEYVAT_OFFLINE_WELKIN_EXPERIMENT=1. Leave the experiment disabled until acceptance tests pass. QA/default purchase and daily behavior is unchanged; the experimental profile suppresses manual card extension and the midnight cron so payout is login-only.

A single Player document stages both virtual balances and existing MoonCard receipt fields. All ordinary Player saves acquire the same per-object lock when the experiment is enabled. A strict journaled Morphia write returns or throws before success packets; ambiguous acknowledgements retry staged values rather than increment again. Native CardProductRewardNotify was decoded in the fixture. This does **not** certify real Mongo durability, concurrent sessions, serialized mapping, process-kill recovery, migrations, backup restore, or client UI. The same-object lock does not cover different objects/processes. Plugin changes and obtained-item-history events are deliberately bypassed for this exact approved grant. The live feature remains blocked pending isolated acceptance.

## Evidence / Kanıt

- Source base upstream clean 1d231a994471056276f3277542a971ea75efcf83, integration parent f27b9f6769d808198a71df1ea378cda5771936e6.
- Official v16 server JAR SHA256 63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5; Java 21 overlay compilation, no dependency download.
- Before/sonrası: exact pinned PersistentBenefitsTest + OfflineWelkinTest baseline 5 pass / 7 fail; candidate 12/12 pass. All 5 existing pinned tests pass before and after; all 7 new requirements pass on candidate. Two independent gate runs (flag 0, 1): 1/1 each, verifying QA/default disabled and natural profile opt-in routes through login hook and rejects manual recharge. Total candidate executed 14/14, all CPU fixtures.
- The seven cases exercise 30-day renewal, repeated login, missed days, fixed monthly cadence after long gap, reconstructed persisted state, simulated lost acknowledgement (no success message/duplicate), preservation of an active legacy card, clock rollback/malformed receipt, integer overflow. Reconstructed state is not Mongo reload.
- Explicit acceptance before deploying: isolated disposable Mongo with fixed timezone and synthetic account, confirm exactly one document commit containing receipt and both currency changes; kill process immediately before/after acknowledgement and relog; duplicate/concurrent login sequence and stale-object save rejection; run next-day and 30-day boundaries, time rollback, backup/restore and actual upgrade trial; inspect accepted client UI/payment-free behavior and unchanged QA accounts.
b74a3dc3c6ec690d90f1e0197f866c0ffbeb7569aadd64d65def9399c333e38f  v16-permanent-offline-welkin/baseline.log
9a6f1db784f63658f7f8a99bb95edb1010e1bb0e24a130656a5782859afb1a1b  v16-permanent-offline-welkin/candidate.log
460f9fee69532177a641eab3798e4d20f62e0bef6d343ae1e62e27dd02bcac18  v16-permanent-offline-welkin/gate-0.log
2eebe3876c0cae91eb3e13ea7b06b1ea24792eeda276befe0689a6f14a9f0290  v16-permanent-offline-welkin/gate-1.log
