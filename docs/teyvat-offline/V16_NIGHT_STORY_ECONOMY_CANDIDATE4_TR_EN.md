# v16 clean night story/economy candidate 4 — TR/EN

## TR — 30 Aralık gece, bulut
Kaynak d27293c61438a34e044a384ddc90392761ccab78; aday3 rapor 31015bc. Beş bağımsız değişikliğin aynı kaynak/test blobları ayrı temiz adayda birleştirildi, GitHub 10/10 birebir. Eski orijinal kod ve geçmiş korunuyor.

| Mekanik | Kaynak | Eski aday3 kırmızı vaka |
|---|---|---:|
| Zindan yeniden doğma: geçersiz checkpoint geçerli olanı ezmez; kayıp konumda mevcut güvenli fallback | 3e7a832 | 6 |
| NPC yükleme bildiriminde doğrulanan aktif suite yerine yanlış son adayın gönderilmesi giderildi | fdddba8 | 3 |
| Dinamik görev grubunu kaldırma asenkron işlemi gerçek kaldırma sonucunda üst görevi kaydeder, relog sonrası eski grup dönmez | e78b530 | 5 |
| Demirci ücretli kuyrukları geçersiz/eksik ödül verisinde korunur, çoklu çıktı kabulü tam olmalıdır | a88cae8 | 6 |
| Mağaza yenileme zamanı geçerli kayıtlı dönemi satın alırken korur, gerçek süre sonu normal sıfırlanır | 2b362c0 | 2 |

Aynı panel 495/517 → **517/517**, 0 başarısız/atlanan/iptal. Önceki 486 kontrol korunmuştur. Beş üretim kaynak dosyası yeniden derlendi. Arşiv 77 class-only sınıf, 419062 B; aynı arşiv resmi v16 tabanıyla tekrar 517/517.
SHA256 arşiv `bc63f60aa98fe7e5c03954633c10782ef5f075ac2bd7856dd900892f5f75e5cf`; loglar baz `4eb29d3996dcaf2fb2518fdb490ccb413e83d691a0c6713449e59bdc2a2b22f8`, aday `cf73082aba07ca615a0b46d9b83eec9c491fa61537cba04ca87eeb27c9c17a54`, arşiv `56ce2146a75183bbec8619908a7004e98687dec91e7b2cb959023cb2c7cba75e`.

Gerçek oynanış / MongoDB / kayıtlar arası native kabul ayrı. Kalıcı emek hesabı açılmadı, hiçbir aday kurulmadı. Taş ve eskortun birebir kullanıcı hatası henüz gerçek istemcide doğrulanmadı; bu panel otomatik sunucu davranışıdır, hikâye yüzdesi değildir. Yerel bilgisayar, Colab ve ücretli hizmet kullanılmadı.

## EN
Five selectively integrated source-backed fixes from the commits above. Matched candidate3 495/517 to candidate4 517/517; class-only archive exact rerun 517/517, all previous 486 controls retained. Invalid dungeon checkpoints cannot overwrite a valid one, actual NPC group advertises its admitted active suite, dynamic group removal persists, forge output preserves paid queues, and purchases honor the active stored shop period. Fixture outcomes are not live 7.3 client or Mongo persistence certification. No production deployment or permanent save/account changes, no protected assets included.