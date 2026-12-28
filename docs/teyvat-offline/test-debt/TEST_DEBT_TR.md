# Teyvat Offline — 7.3.0 eski test borcu denetimi

> **Aşama 3 takip sonucu, 28 Aralık 2026:** İki eski sınıfta RED 1/5 PASS (4 FAIL), GREEN 6/6 PASS (bir yeni eski-alan reddi vakası dahil): investigation routing ve Natlan phlogiston doldurma. [Bağımsız test-only dalı ve kesin RED/GREEN kanıtı](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/community/port-investigation-phlogiston-73/docs/teyvat-offline/test-ports-stage3). 244 eski başarısızlığın 26'sı ayrı test portlarında ele alındı; **218'inin çözüldüğü gösterilmedi**. Aşağıdaki önceki 222 sayısının yerini bu ölçüm alır. Yeni oynanış başarı iddiası yok.

> **Takip sonucu, 28 Aralık 2026:** Aşağıdaki dört aday sonradan gerçekten derlendi ve çalıştırıldı: 18/18 PASS (13 önceki başarısız), 0 başarısız/hata/atlanan. [Test-only dalı ve ölçülen JUnit kanıtı](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/community/port-four-protocol-tests-73/docs/teyvat-offline/test-ports). Önceki 9 günlük giriş portuyla birlikte farklı dallarda 22 eski başarısızlık çözüldü; 222 tanesi henüz çözüldüğü gösterilmedi. Aşağıda ilk denetim kaydı, Java koşusu öncesi aday statüsüyle birlikte korunmuştur. Tam birleşik dal ve gerçek oyun hâlâ doğrulanmadı.

**Kapsam:** 28 Aralık 2026 ilk deney sonuçları ve sabit upstream `d39e7352260b8962eec408096401da895a0aa840` kaynak kodu. Oyun istemcisi, özel oyun kaynakları, gerçek MongoDB ve kullanıcının cihazında oynanış kullanılmadı. Bu ayrı deney dalında test borcu denetlenir; üretim sunucu mantığı değiştirilmez.

## 244 başarısızlığın anlamı

| Deney | Toplam | Başarılı | Başarısız | Atlanan | Dışlanan etiketler |
|---|---:|---:|---:|---:|---|
| İlk geniş yerel Java testi | 2.545 | 2.293 | 244 | 8 | integration |
| Günlük görev giriş testi portundan sonra CI eşdeğeri | 2.162 | 2.156 | 0 | 6 | integration,pending73 |

Sonuçlar [ilk ölçüm](../baseline-all-nonintegration.json) ve [CI ölçümü](../ci-suite-results.json) dosyalarında korundu. İkinci ölçümde 0 hata görülmesi **244 testin düzeltildiği anlamına gelmez**.

İlk geniş koşudaki başarısızlık içeren 47 sınıfın **tamamı**, upstream kaynakta sınıf seviyesinde `@Tag("pending73")` taşır. Başarısızlıkların 244/244'ü bu sınıflardadır. Bu 47 sınıfta toplam 392 test (244 başarısız, 146 başarılı, 2 atlanan) bulunur; bu sayı bütün pending73 test grubunun tamamı olmayabilir. Upstream [build workflow](../../../.github/workflows/build.yml) ve release workflow zaten `-PexcludeTags=integration,pending73` kullanır. [7.3.0-1 değişiklik günlüğü](../../../CHANGELOG.md#v730-1-2026-12-17) eski 7.2 mesaj ve alan numaralarının taşınması gerektiğini açıkça belirtiyor.

Saklanan ilk sonuçlar test sınıfı toplamlarıdır, tek tek assertion/hata mesajları değil. Etiket, her testin kök sebebini kanıtlamaz. Eski 7.2 protokol beklentileri, gerçekten bozuk sunucu davranışı ve yetersiz fixture birbirinden ayrılmalıdır. **Bu denetimin doğruladığı yeni üretim hatası: 0** (hata bulunmadığı garantisi değil). Hiçbir test silinmedi, kapatılmadı veya gevşetilmedi.

## 244 başarısızlığın tekil sınıflandırması

| Kategori | Sınıf | İlk başarısız sayı |
|---|---:|---:|
| Önceden doğrulanan günlük görev giriş testi portu | 1 | 9 |
| Kaynakla karşılaştırılan dar kapsamlı port adayları; yeni Java testi henüz yok | 4 | 13 |
| Opcode anlamı/türü belirsiz; beklet | 1 | 3 |
| Upstream'in erken 7.3 geçiş uyarılarıyla örtüşen alanlar; ayrıntılı doğrula | 12 | 100 |
| Ayrıntılı hata kaydı olmadan çözülmemiş diğerleri | 29 | 119 |
| **Toplam** | **47** | **244** |

9 günlük giriş başarısızlığı daha önce [hedefli gerçek Java koşusunda](../targeted-tests.json) 7.3 test portuyla çözülmüştür; bu gerçek regresyon testi kazanımıdır, oynanış hatasının giderilmesi değildir. Geriye 235 tarihsel başarısızlık kalır. 100 riskli kayıt offering, reliquary, Stygian, Miliastra, rank ödülleri, domain restart ve tower takım sistemleri gibi erken sürüm geçiş uyarılarıyla örtüşen sınıflardadır; daha yeni upstream düzeltmeleri olabileceğinden bunlar tek tek incelenmelidir. Bu kategori her testin hâlâ bozuk olduğu iddiası değildir.

47 sınıfın tam listesi, kesin sayıları, kaynak yolları, etiketleri ve sınıflandırması [classification.json](classification.json) dosyasında; yeniden üretim betiği [generate_classification.py](generate_classification.py) dosyasındadır. Bazı sınıflarda method-level integration etiketi bulunur; bu bütün sınıfın integration olduğu anlamına gelmez. `BeyondHallInitializationTest` ve `BeyondPlayerServicesTest` gibi dış kaynak paketi denetimleri için izinsiz kaynak edinilmeyecektir.

## Dar kapsamlı test port adayları

Bu değerler, test hata çıktılarını doğru kabul ederek ezberlenmedi; upstream'in sabit `src/main/proto/*.proto` ve `PacketOpcodes.java` kaynağıyla karşılaştırıldı. Bu kaynak tanımları bağımsız istemci paket yakalaması değildir. Aday 4 sınıf yaması ayrı çalışma klasöründe hazırlanıp `git apply --check` ile kontrol edilmiştir; Java sonucu değildir.

| Aday | Eski 7.2 beklenti | Kaynakta 7.3 | Başarısız / toplam |
|---|---|---|---:|
| MapAreaProtocolTest | Dış alan 12; hex `720408381001` | Alan 6; bağımsız hesaplanan hex `320408381001`; iç alanlar 1/2 korunur | 1 / 2 |
| DecodedPacketLoggerTest | `#5=varint(42)` | EvtBulletDeactiveNotify.entity_id = 15; decoded/raw/malformed/filter kontrolleri korunur | 1 / 5 |
| TeamSwitchResponseProtocolTest | Opcode 8831, takım alanı 2, int32 retcode alanı 14 | Opcode 21023, takım alanı 15, retcode alanı 4; gerçek send sınırı ve negatif sonuç korunur | 5 / 5 |
| PushTipsSchemaTest | 8 eski opcode ve alanlar | 23327, 25924, 5176, 24525, 1112, 8566, 574, 24544; alanlar dokuz güncel proto dosyasından | 6 / 6 |

Örneğin takım 2 ACK paketi `78 02` (15 << 3, wire type 0), -1 hata kodu ise `20` ile başlayıp 10 bayt signed int32 varint ile bitmelidir. Gerçek taşıma ACK'i düşürürse test yine başarısız olmalıdır. Beklenen değerler, test edilen kodun kendi değerleriyle değiştirilerek döngüsel doğrulama yapılmamalıdır.

**MailProtocolTest bekliyor:** 7.3 kaynakta `ReadMailNotify = 8844` ve `GetMailItemReq = 23728` açıkça belirsiz adaylar olarak yorumlanmış. Alanlar değişmiş (is_collected: 8; ReadMailNotify.mail_id_list: 10; GetMailItemReq.mail_id_list: 7; DelMailReq.mail_id_list: 13). Posta okuma ve ödül alma kimliği gerçek anlamıyla doğrulanmadan yeşil test üretmek amacıyla protokol varsayımı kesin kabul edilmemeli. Bir gün meşru istemci hazır olduğunda ayrı sentetik hesapla, istenmeyen ödül vermeden doğrulanmalı.

## Sıradaki somut adımlar

1. Dört aday sınıfı ayrı ayrı sabit Java 21/Gradle ortamında çalıştır; JUnit XML ve hatalı assertion'ları koru. 18/18 geçerse konseptlere göre küçük test-only commit ve tam upstream CI eşdeğeri regresyon.
2. Integration dışındaki tüm testleri ayrı logla çalıştır; açık hata mesajları üzerinden eski protokol, gerçek uygulama kusuru ve eksik kaynak/fixture ayrımını yap. İzinsiz kaynak gerektiren testler engelli olarak korunmalı.
3. Oynanış ve kayıt güvenliği öncelikli: offering/reliquary harcama-ödül atomikliği, rank ödül tekrarları ve domain restart ödülleri. Bu testler gerçek işlem kuralları da içerir; tüm sayıları toplu değiştirerek veya pending73'ü sırf başarı için kaldırarak ilerleme.
4. 7.3 kaynak şeması ve semantik eşleme yeterince kanıtlandığında eski wire fixture'larını taşı; üretim hata düzeltmesi ile test-only güncellemeyi ayrı tut.
5. Meşru 7.3 istemci ve izole kayıt hazır olduğunda öncelikli davranışları gerçek oynanışla sınayacağız.

PR gönderilmemiştir. Ana dal ve upstream aynen korunur.
