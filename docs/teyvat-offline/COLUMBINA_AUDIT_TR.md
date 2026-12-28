# Columbina ve Lunar reaksiyonları — kaynak denetimi

Upstream referansı: `v7.3.0-15` (`d39e7352260b8962eec408096401da895a0aa840`). Oyun istemcisi, üçüncü taraf oyun varlıkları, kullanıcı hesabı veya izin durumu belirsiz ability JSON dosyaları kullanılmadı. Bu çalışma kaynak kodu denetimidir; oyunda tamamlanmış özellik iddiası değildir.

## Kamuya açık oyun davranışı referansı

HoYoverse [Luna IV güncelleme notlarında](https://www.hoyolab.com/article/43220659) Hydro catalyst karakterinin üç Lunar reaksiyonu desteklediğini açıklar. E aktif karakteri takip eden Hydro etkisini oluşturur; yakın Lunar olayları Gravity biriktirir, sınırda en çok katkıda bulunan reaksiyona bağlı etki oluşur. Q bir alan açar, Lunar hasarı ve reaksiyona göre ek etkileri güçlendirir. Bunlar gerçek oyunda doğrulanacak beklentilerdir, kaynak koddan kanıtlanmış sonuçlar değildir. [Resmi karakter yetenek tanıtımı](https://genshin.hoyoverse.com/en/news/detail/161971) ve [7.3 güncelleme notları](https://genshin.hoyoverse.com/en/news/detail/168359) ek referanstır. 7.3 notlarındaki Columbina değişikliği kart oyunu karakterine ilişkindir; açık dünya savaşına taşınmamalı.

## Mevcut altyapı

| Alan | Kaynak | Gözlenen uygulama |
| --- | --- | --- |
| Göreve özel yetenekler | `ResourceLoader.mergeDynamicAbilitiesIntoEmbryos`, `QuestAbilityFilterTest` | `Avatar_Columbina_MainQuest` normal oynanabilir karaktere katılmamalı; aksi takdirde takımın E/Q slotları kapanabilir. Mevcut test sınıflandırmayı denetliyor. |
| Yetenek/istatistik | `Ability`, `AbilityMaxHpRatioHelper`, `Avatar`, `ActionSetGlobalValueToOverrideMap` | Talent/constellation parametreleri, canlı maksimum HP değişimleri (Columbina C2 dahil), saha dışındaki global değer okuması için altyapı var. Gerçek hasar ve animasyon zamanlaması doğrulanmış değil. |
| Moonsign | `TeamManager.sendMoonsignState`, `AbilityManager.handleAddNewAbility`, `PacketPlayerEnterSceneInfoNotify` | Takımdaki Moonsign karakterleri sayılır, yetenek yüklenince takım seviyesi yeniden bildirilir; Verdant Dew giriş ve güncellemelerde yer alır. |
| Mountain Moon Dew | `ColumbinaMountainDew`, `ActionApplyModifier`, `PredicateEvaluator` | Pasif 2 modifieri ayrı UI sayacını en fazla 3'e yükseltir; takım düzeyinde değer ve dinamik koşul karşılaştırma altyapısı mevcut. |
| Ordinary Verdant Dew | `AbilityManager.handleUpdateMoonOvergrowValue`, `handleGlobalFloatValue` | İstemci güncellemeleri koşullar için sunucuda kaydedilir; doğrudan geri yazılmaya çalışılmaz. |
| Lunar reaksiyonları | `DPSReactionHelper`, `DoActionByElementReactionMixin`, `LaumaC1HealHelper` | Lunar Charged/Bloom/Crystallize adları ve saldırı etiketleri tanınır, reaksiyon eylem zincirleri çalıştırılır. Lauma C1 için pencere/bekleme mekanizması mevcut. DPS etiketi tam hasar simülasyonu değildir. |

## Dar kapsamlı düzeltme — sıfır ile yokluk ayrımı

`PredicateEvaluator.byTargetGlobalValue` Columbina ile ilişkili üç bilinen anahtarı takım entity'sine yönlendiriyor: `_ABILITY_Columbina_IsTeamInField`, `MoonOvergrowPoint_All`, `RGV_TempMoonOvergrowPoint`.

Eski yol takım değerini varsayılan sıfır ile okuyor ve sıfır gördüğünde yerel hedefe geri dönüyor. Takımın açıkça bildirdiği 0 (dew harcanması veya alanın sonlanması) ile anahtarın hiç bildirilmemesi aynı şeymiş gibi kabul ediliyor. Böylece avatarın eski kopyası 2 veya 1 ise yanlış biçimde yeniden geçerli oluyor. Önerilen değişiklik, anahtar yokluğunu null ile ayırıyor: açık takım değeri 0 ise öncelik onda kalıyor; hiç rapor edilmemiş anahtarda eski yerel geri dönüş korunuyor.

Sentetik regresyon testleri gerçek `PredicateEvaluator.evaluate` girişini takım durum haritalarıyla, canlı dünya veya istemci olmadan çalıştırır. İki dew sayacı, biten alan, yoklukta fallback, pozitif takım önceliği ve ilgisiz yerel anahtarlar kapsanır. **RED: 2/4 geçti, bildirilen sıfır hatasında beklenen iki test başarısız. Düzeltme sonrası GREEN: 4/4 geçti, hata veya atlanan test yok.** İki koşu da gerçek JVM testidir; [kayıtlı sonuçlar](COLUMBINA_REGRESSION.json). Bu, istemci içi eşdeğerliği kanıtlamaz.

## İstemci veya izinli veri gerektiren açık sorular

1. **Verdant Dew başlangıcı:** `sendMoonsignState` pozitif Moonsign olduğunda her çağrıda 100f gönderiyor; yetenek yüklenince tekrar çağrılıyor. Girişte takım ve ilgili avatarlar 50f alıyor. Kaynak yorumunda sınır 3. Sayıların protokol ölçeği veya başlangıç işareti olup olmadığı belirsiz; bu nedenle rastgele sayı düzeltmesi yapılmadı.
2. **Takım/yerel raporlar:** `handleUpdateMoonOvergrowValue` invoke içindeki sahne entity'sini, bulunamazsa takım entity'sini seçiyor. Gerçek istemci paketleri görülmeden tüm güncellemeler takıma zorlanmamalı. Anahtar yokken fallback bu nedenle korundu.
3. **Dew tüketim/sona erme:** `grantOne` UI sayacını limitliyor; `mirrorFromOrdinaryDewDelta` çağrısı kaynakta bulunamadı, helper kendi süre mekanizmasını içermiyor. İstemcinin bu davranışı yönetmediği kanıtlanmış değil.
4. **Reaksiyon sınıflandırması:** `DPSReactionHelper` ad ve tag yanında bilinmeyen protobuf int alanlarını tarıyor; element uyuşmasa bile çoklu etiket önceliği var. Gerçek paket kaydı olmadan reaksiyon kodları ve hasar formülleri değiştirilmedi.
5. **Hasar/efekt:** E/Q, gerçek pasif tetiklenme sıklığı, Lunar dönüşümü, C1/C2, co-op hedefleme ve saha dışındaki modifierler uçtan uca denenmeli.

## Gerçek oyun testi planı

- Columbina C0 normal saldırı, E ve Q ayrı; ardından diğer karakter sahadayken aynı koşullar. DPS etiketine değil gerçek can değişimine ve state'e bakılacak.
- Lunar Bloom: alan açık/kapalı/sonlanmış; ordinary ve mountain dew sayaçları ayrı; tüketim sırası, limit, sona erme, karakter ve takım değişimi, teleport/yeniden giriş.
- Lunar Charged ve Lunar Crystallize: uygun elementli olumlu ve reaksiyonsuz olumsuz senaryolar; gerçek hasar/olay ve ekranda görünen reaksiyon ayrı.
- C2 HP bonusu: farklı HP oranlarında artış/azalış, saha dışında, yeniden yetenek oluşumu, yeniden giriş; çift birikim olmamalı.
- Columbina + Lauma C1: 20 saniye pencere içi/dışı ve cooldown; tekrar eden paketler ayrı reaksiyonmuş gibi sayılmamalı.
- Sürüm, takım, constellation/seviye, sahne, zamanlama, beklenen/gözlenen ve tekrar sayısı kaydedilecek; özel save/hesap bilgileri yayımlanmayacak.

Düzeltme adil ilerleme profilinden bağımsız; main dalı ve reaksiyon hasar sabitleri değiştirilmedi.
