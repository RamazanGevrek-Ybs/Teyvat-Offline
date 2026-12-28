# 7.3 Investigation ödül yönlendirmesi ve Natlan dolum regresyonları

Bu dal doğrudan upstream `d39e7352260b8962eec408096401da895a0aa840` üzerinden oluşturuldu. Yalnızca iki Java test sınıfı değişir; üretim oyun kodu, paket handler'ları, kayıtlar ve kaynak dosyaları değiştirilmez. Değişiklikler eski test wire fixture'larının taşınmasıdır, oynanış düzeltmesi değildir.

## Gerçek RED/GREEN kanıtı

28 Aralık 2026 bulut Java koşularından gerçek JUnit tabanlı kanıt:

| Sınıf | Önce (7.2 beklentisi) | Sonra (7.3 kaynak şeması) |
|---|---:|---:|
| InvestigationTargetRewardRoutingTest | 0/3 PASS, 3 FAIL | 4/4 PASS |
| PhlogistonTransPointReplenishTest | 1/2 PASS, 1 FAIL | 2/2 PASS |
| **Toplam** | **1/5 PASS, 4 FAIL** | **6/6 PASS** |

Eklenen tek GREEN vaka eski 7.2 alanı reddi regresyonudur. RED aşamasında üç investigation paketinin yanıtı gelmedi ve eski waypoint fixture'ı 42 yerine 0 nokta ID'si çözdü. [RED kesin hata kanıtı](RED_RESULTS.json) ve [GREEN vaka bazlı JUnit özeti](GREEN_RESULTS.json) hata ve dosya hash'lerini korur. GREEN birleşik stage-3 bulut checkout'unda başka deneylerle beraber çalıştı; yayımlanan iki test kaynağı derlenen kaynakla bayt bazında birebir eşleşir. Birleşik koşuda 62 test, 61 başarılı, 1 ilgisiz hikâye fixture başarısızlığı vardı. Bu iki sınıfın kendi sonuçları 0 başarısız, 0 hata, 0 atlanan. Bu koşu yalnız bu daldaki tam CI veya bütün test setinin başarılı olduğu iddiası değildir.

## Investigation hedef ve chapter yönlendirmesi

Sabit 7.3 kaynakta `PacketOpcodes.java` ve elle request okuyucuları şu yolları açıkça tanımlar:

| Yol | Eski fixture → güncel opcode | Eski alan → güncel alan | Güncel cevap opcode |
|---|---|---|---:|
| Investigation target | 29063 → 3038 | 15 → 2 | 3362 |
| Investigation chapter | 9056 → 20195 | 3 → 13 | 7075 |

Sentetik 60001/60002 hedefleri bağımsız hesaplanan `10e1d403` ve `10e2d403`; chapter 6 ise `6806` ham baytlarını kullanır. Gerçek paket router'ı, doğru yanıt sayısı ve ID, oyuncu yokken başarısızlık kontrolleri korunur. Yeni test iki gerçek 7.3 opcode ile eski 7.2 alanını gönderir; cevapta uydurulmuş ödül isteği yerine sıfır ID ve sıfır olmayan hata bekler. Bu, gerçek istemci veya kalıcı hesapla başarılı ödül işlemine dair oynanış kanıtı değildir.

## Phlogiston waypoint

Güncel sabit `EnterTransPointRegionNotify.proto`, point_id alanını 1, scene_id alanını 14 olarak tanımlar. Eski ham `182a2003` (3/4), bağımsız sentetik `082a7003` (1/14) olur. Gerçek sentetik davranış testine dokunulmadı: kilitli waypoint dolmaz; Natlan dışındaki açık nokta dolmaz; Natlan açık waypoint/statue 100'e doldurur; zorla kilitlenen nokta dolmaz.

Hiçbir assertion kaldırılmadı veya gevşetilmedi. Test edilen handler'ın kendi çıktısı beklenen değer diye alınmadı. Kaynak şeması bağımsız 7.3 istemci paket yakalaması değildir; gerçek oynanış doğrulaması bekliyor.

## Yeniden üretim

Sabit Java 21/Gradle, yetkili bulut ortamı, ek oyun varlığı yok:

```bash
# Orijinal upstream checkout (pending73 dahil):
bash gradlew test -PskipHandbook=1 -PexcludeTags=integration \
  --tests '*InvestigationTargetRewardRoutingTest' \
  --tests '*PhlogistonTransPointReplenishTest'

# Bu test-only dal:
bash gradlew test -PskipHandbook=1 -PexcludeTags=integration,pending73 \
  --tests '*InvestigationTargetRewardRoutingTest' \
  --tests '*PhlogistonTransPointReplenishTest'
```

Yalnız Gradle exit koduna değil JUnit XML'e bakılmalı. Bu dal için tam CI eşdeğeri koşu daha sonra yapılmalı. PR gönderilmedi.

[244 tarihsel test borcu](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/community/legacy-test-debt-audit/docs/teyvat-offline/test-debt) içinden 9 günlük giriş + 13 dört protokol + 4 investigation/phlogiston eski başarısızlığı ayrı doğrulanmış portlarla ele alındı: **26**. Kalan **218** vakanın çözüldüğü gösterilmedi. Yeni eski-alan reddi vakası kapsama ekler ama 244 tarihsel başarısızlık içinde sayılmaz.
