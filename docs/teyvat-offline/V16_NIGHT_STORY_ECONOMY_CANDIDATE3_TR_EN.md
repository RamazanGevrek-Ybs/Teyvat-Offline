# v16 clean night story/economy candidate 3 — TR/EN

2026-12-30 03:17 TRT. Source 2bc2593c3c8448f4b233b9c9047e29c3f2c04590; clean candidate 2 parent 8c93f39. Original upstream v7.3.0-16 remains unchanged. No main-branch or production changes; no local PC, client, Colab, game resources or actual player record used.

## TR — Değişiklikler ve kanıt

Bu sekiz bağımsız düzeltme önce gerçek sunucu Java kodu ve kontrollü girdilerde yeniden üretildi, sonra sadece doğrulanmış kaynak ve test dosyaları önceki temiz adayın üzerine alındı. 18/18 GitHub blob eşleşmesi.

| Mekanik | Bağımsız kaynak | Önceki birleşik sürümde hata veren / yeni testler |
|---|---|---:|
| Görev eşya geçmişi: mevcut sahiplikten farklı edinim geçmişini gerçek veriyle değerlendir | 671e697 | 2 |
| Aktif/geçersiz etkinlik önkoşulu: canlı durum yeniden değerlendirilir | 3396d34 | 3 |
| Geçici zindan/ev sahnesinden yeniden girişte doğrulanmış dünya konumu | 422f553 | 12 |
| Açık portalın harita ve gerçek seyahat kabulü tutarlılığı | fa8a1c5 | 3 |
| Burst verisi olmayan karakterlerde geçersiz enerji veya istisna | 31c43cb | 2 |
| Hangout ödülü teslim edilmeden alınmış sayılmaz | 7a1aeef | 7 |
| Reçine doğal yenilenme ve ekleme, fiilen kredilenen miktara göre zamanlayıcı | 8e461cc | 9 |
| Silah yükseltmede eşzamanlı çift ücret ve artık bulunmayan silahın ücretlendirilmesi | 6de6f82 | 2 |

Aynı 486 test eski aday2: 446 başarılı, 40 hatalı; yeni aday3: **486 başarılı, 0 başarısız/atlanan/iptal**. Derlenen 10 üretim kaynak dosyası, 20 yeni/yeniden derlenmiş sınıf; 70 sınıflı bağımsız class-only arşiv 390109 bayt. Arşivi tek başına resmi v16 JAR ile kullanarak aynı 486 test tekrar başarılı. Test fixture bağımlılıkları önceki panelden; testler gerçek istemci oynanışı değildir ve full Gradle testi değildir.

Arşiv SHA256 `8fb9af7fa56aa02cff0c70661246d26f4198accb3ac7a7d6e956f258f89e5939`; resmi temel JAR SHA256 `63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5`.
Log SHA256: paired baseline `76e1bef119651e50ca8cafa74f5645deb459a1a13bf1b3a46b5bc7ab74838a19`; candidate `19af505538cba7c8c33ceecbba9c0a7294261eb8ed44f29c48a7a18f93d229e7`; archive `54c001eb9be6910e782a051b665e03e2b54f39b24109e8440b5bb1280db10759`.

Gerçek istemcide doğal ilerleme, mevcut kayıt kopyasında geçiş ve yeni adayla yeniden yükleme, portal UI, enerji, eşzamanlı istekler, Hangout ve reçine ödüllerinin MongoDB kalıcılığı ayrı kabul testleri gerektirir. Aday kurulu değildir; kalıcı hesap ve banner takvimi değiştirilmedi. Önceki taş/eskort engelinin çözülmüş olduğu iddia edilmez. Bu aday ayrı kalıcı emek profiline henüz entegre edilmedi.

## EN — Scope and limitations

Eight selectively integrated source-backed fixes from the independent commits listed above. Matched panel candidate2 446/486 to candidate3 486/486; a class-only overlay on the official v16 jar independently repeated 486/486. No skipped or aborted tests. The failures by mechanism are listed above, not claims of eight observed native gameplay defects. Existing progression guards, data, saves and original developer history preserved. This is an undeployed clean story/economy candidate, not a native-client acceptance certificate or permanent-profile release. Real-client, native persistence and rollback gates remain open. No copyrighted game assets or hidden banner content are included.
