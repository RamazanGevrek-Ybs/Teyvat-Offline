# Gerçek oyun için ilk test planı

Referans: upstream v7.3.0-15, 28 Aralık 2026. Şimdilik bu liste bir **test planıdır**, tamamlanmış oyun testleri değildir.

Upstream kendi durum belgesinde giriş, ışınlanma, sandıklar ve bazı hikâye adımlarını oyun içinde doğrulamıştır. Günlük görevler ve yaklaşık 6.900 içe aktarılmış açık dünya grubu ise henüz oyunda doğrulanmamış olarak işaretlidir. Bu nedenle önce yeni bir yerel test hesabıyla, normal ilerleme koşullarında çalışacağız.

| ID | Deney | Geçiş ölçütü |
|---|---|---|
| W01 | Yeni Mondstadt bölgesinde yürüyerek yaklaşma | Yaratıklar doğru konum ve tek kopya olarak belirir. |
| W02 | Aynı gruba yaklaşıp uzaklaşma, tekrar dönme | Canlı yaratıklar yinelenmez. |
| W03 | Grubu yenme, ganimeti alma, yeniden giriş | Ödül bir kez; grup doğru yeniden doğma koşulunu izler. |
| W04 | Işınlanma, sahne geçişi, tekrar yaklaşma | Çift spawn, boş konum veya bağlantı kopması yok. |
| W05 | Hikâye görev alanına girme, görevi bitirme | Görev yaratıkları kalır; alan koruması sonrasında açık dünya normalleşir. |
| D01 | Günlük görevleri doğal biçimde açma | Doğru görevler, geçerli hedefleriyle görünür. |
| D02 | Görevi tamamlama ve ödülü alma | Görev ilerlemesi kaydedilir, ödül yinelenmez. |
| D03 | 4/4 günlük görev ve son ödül | Tek seferlik toplam ödül ve yeniden girişte tutarlılık. |
| D04 | Günlük sıfırlamadan önce/sonra giriş | Eski durum doğru kapanır; yeni görevler açılır. |
| R01 | Resin harcama ve doğal yenilenme | Tek harcama, beklenen limit ve bekleme. |
| G01 | Normal oynanmış para/kaderle tekli ve çoklu dilek | Paranın doğru düşmesi, pity ve ödül kaydı. |
| G02 | Banner değişimi ve yeniden giriş | Önceki pity durumu ve başlangıç tarihi korunur. |
| Q01 | Doğal hikâye adımı, yeniden giriş | Doğru görev/ilerleme ve ödül; atlama başarı sayılmaz. |
| S01 | Sunucuyu düzgün kapatma, aynı sürümde tekrar açma | Envanter, görevler ve konum korunur. |
| S02 | Ayrı test kopyasında yedek geri yükleme | Orijinal save bozulmadan geri yükleme yapılır. |

İlk hata raporu: sürüm ve commit, test ID, sahne/bölge, görev veya grup kimliği (varsa), yeniden üretme adımları, beklenen ve gerçek sonuç, gerekli kısa log, tekrarlanma oranı. Kişisel veri, hesap bilgisi, save veya oyun dosyası paylaşılmayacak. Hatalar bir kez gözlemlendi diye kesin genelleme yapılmayacak.

## Kaynak kodunda başlangıç noktaları

- `SceneFallbackSpawnTest`: script hazırlığı sırasında fallback spawn başlamamasını ve iki sistemin yan yana çalışmamasını amaçlayan mevcut testler.
- `OpenWorldRefreshLookupTest`, `SceneGroupReplacementTest`: grup yenileme ve değiştirme regresyonları.
- `DailyTaskGroupLifecycleTest`, `DailyTaskRewardRecoveryTest`: günlük görev yaşam döngüsü ve ödülün yeniden girişte yalnızca bir kez ödenmesi.
- `GachaRotationTest`, `GachaBannerStateTest`: zamanlanmış banner ve kayıt davranışı.

Bu testlerin var olması gerçek istemci oynanışının doğrulandığı anlamına gelmez. Hataları görmeden çalışan spawn veya görev sistemlerine kapsamlı değişiklik yapılmayacak.
