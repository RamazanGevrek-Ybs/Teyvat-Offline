# Bölgesel hikâye kanıt panosu — 7.3.0

**Referans:** Grasscutter 7.3.0-15, upstream `d39e7352260b8962eec408096401da895a0aa840`. Fork aday `62d678fb030e5f11e7d9eeabf2ffb57e197c4bd3`. Tarih: 28 Aralık 2026.

Sekiz bölge, üç ayrı kategori (Archon, Story, World). Bu **belgelere dayalı kanıt envanteri**, tam görev veritabanı veya yeni tam Story Walk değildir. Sekiz bölgenin de bizim gerçek istemci/tam bölgesel yürüyüş durumumuz NOT_TESTED. Tam Walk burada doğrulanmış izinli sahne verileri ve gerçek çalışma önkoşulları sağlanmadığından engelli. Oyun istemcisi/varlığı, kullanıcı bilgisayarı veya ücretli kaynak kullanılmadı.

Bölgesel World kategorisi **ayrı etiketlenen dünya sistemi bağlamı** da içerir (sandık, bulmaca, balık, hava vb.); bunlar tamamlanmış World Quest sayılmaz. JSON kapsam türünü ayırır. ID yalnız sabit belgede açıkça belirtilmişse kullanılır; adından kimlik uydurulmaz. Sayılar ait oldukları belge kapsamıdır, bölge tamamlanma yüzdesi değildir.

**Gerçek fork kanıtı:** Stage3 Java 2.210 başarılı / 0 başarısız / 6 atlanan (toplam 2.216), Python 67/67; hikâye raporu sentetik öncesi 0/2, sonrası 2/2. Düzeltilen rapor yardımlı/atlanan/zorlanan/kayıtsız tamamlanmayı ayırıyor. Hiçbiri gerçek oyun oturumu değildir.

| Durum | Anlam |
|---|---|
| NOT_TESTED | Bu kapsamda kanıt yok veya bizim istemci/yürüyüş denenmedi. |
| BLOCKED | Açıkça eksik veri/script veya gözlenmiş engel; tüm bölgenin kitlendiği anlamına gelmez. |
| SKIPPED | Bildirilmiş bypass/atlama; doğal tamamlanma değildir. |
| FORCED | Komut vb. zorla tamamlanma; oynanmış değil. |
| SOURCE_FIXED | Kaynakta uygulama/düzeltme var; bu kayıt için canlı doğrulama iddiası yok. |
| AUTOMATED_VERIFIED | Sunucu yürüyüşü veya belirli otomatik test bildirildi; görüntü/dövüş doğrulaması değil. |
| CLIENT_VERIFIED | **Upstream geliştiricinin** belirli kapsamda gerçek istemci gözlemi; kendi fork sonucumuz değil. |

Köken `UPSTREAM_REPORTED` (upstream raporu), `FORK_SYNTHETIC` (bizim sentetik kaynak testi), `NO_REGIONAL_EVIDENCE` (bölgesel kanıt yok). P0 ilk kritik gerçek istemci zinciri; P1 sıradaki ilgili kontrol; P2 sonraki bölge/bağımlılıklar. Kapsam ve payda eksik olduğundan ilerleme yüzdesi üretilmedi.

## Karışan belge kapsamları

- Sabit story.md (26 Aralık) ve changelog Nod-Krai VI–X sunucu yürüyüşünün atlamalarla sona ulaştığını bildirir. Daha eski dev/story-walk.md 602731'de durma ve VII–X'e ulaşılmama kaydı taşır. Yeni raporu upstream'in sonraki beyanı olarak al, eski engel notunu koru; güncel kesinlik için izinli, sürümlü yeni yürüyüş gerekir.
- status.md **149** bozuk World Quest açılmadı diyor. dev/quest-data-gaps.md 7.2 taramasında **470** bozuk World Quest'in **345**'i kapalı, 125'i tutulmuş diyor. Farklı belge kapsamlarından çıkarma/toplama yaparak düzeltme veya bölgesel oran bulma.
- 7.2 taraması: Archon 303 ana (106 sorunlu ana, 1.114 oynanamaz adım); Story 467 ana (102 etkilenmiş, 684 oynanamaz); World 3.118 ana (470 etkilenmiş, 1.826 oynanamaz). Yeni status belgesi 49 Story Key görevini otomatik menü/yürüyüşte, 18 Tribal Chronicles act'i sunucu testinde, 102 Hangout sonunu sunucu testinde bildirir. Bunlar kapsamı sınırlı genel sayılardır.
- Prologue–Sumeru Act V ortak aralığındaki bir gizli oynanamaz adım, her bölgeye bir sorun diye yazılamaz. Sonraki act tarama sayıları bölgesel benzersiz payda değildir, körlemesine toplanmamalı.
- Snezhnaya 7025, 7026, 7027, 7029 ana görevleri Act VI chapter taşısa da o act'in parçası değildir ve act tarafından başlatılmıyor. Tamamlanma/engel uydurulmadı.
- Upstream kesintisiz gerçek hikâye *The Fond Farewell* (Liyue Act III) sonuna kadar. Tamamlandığı bildirilen 18 hikâye/yan görev adı [JSON](REGIONAL_PROGRESS.json) içinde; belge bölge/tür belirtmediği yerde atama yapılmadı.


Kanıt envanteri: 8 / 24 / 71. Bölge / kategori paneli / kanıt maddesi (tamamlanmış görev sayısı değil).

Durum sayıları: 
AUTOMATED_VERIFIED=11, BLOCKED=9, CLIENT_VERIFIED=17, FORCED=1, NOT_TESTED=15, SKIPPED=8, SOURCE_FIXED=10.

## Mondstadt

### Archon görevleri

| Öncelik | Durum / köken | Kapsam | Kaynak |
|---|---|---|---|
| P0 | CLIENT_VERIFIED / UPSTREAM_REPORTED | Upstream yeni hesapta Prologue I–III'ü geçici yöntemlerle tamamladı. Bizim koşumuz değil; hikâye savaşında tırmanma ve mühür davranışı hâlâ eksik. | [story](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/story.md) [playtest](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-playtest.md) |
| P0 | AUTOMATED_VERIFIED / UPSTREAM_REPORTED | Upstream sunucu yürüyüşünde Act I, II, III sonlarına ulaşıldı. | [walk](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-walk.md) |
| P0 | SKIPPED / UPSTREAM_REPORTED | Yürüyüş Act II'de iki, Act III'te iki dövüşü atladı; özetten yöntem belirlenemiyor. | [walk](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-walk.md) |
| P0 | BLOCKED / UPSTREAM_REPORTED | Hikâye Dvalin tırmanışı başarısız; yay ile zayıf noktaya vurma upstream geçici yöntemi. Mühür ışıkları uzaklaşınca kayboluyor, kullanımdan sonra kalıyor; savaş sayacı görünmüyor. IDs: gadget 42901069. Hikâye tırmanışının tasarımda bulunup bulunmadığı kesinleşmedi. Haftalık boss tırmanışı test edilmiş; hikâye savaşıyla aynı sayma. | [story](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/story.md) [playtest](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-playtest.md) |
| P2 | BLOCKED / UPSTREAM_REPORTED | AR40 sonraki Mondstadt 1004 bölümü: taramada 8/9 ana görev, 64/97 adım oynanamaz. IDs: chapter 1004. | [gaps](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/quest-data-gaps.md) |

### Karakter hikâyeleri

| Öncelik | Durum / köken | Kapsam | Kaynak |
|---|---|---|---|
| P1 | AUTOMATED_VERIFIED / UPSTREAM_REPORTED | Amber ve Razor karakter hikâyelerinde sunucu yürüyüşü sona ulaştı. | [walk](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-walk.md) |
| P1 | SKIPPED / UPSTREAM_REPORTED | Amber/Razor yürüyüşünde toplam dört dövüş atlandı. | [walk](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-walk.md) |
| P1 | CLIENT_VERIFIED / UPSTREAM_REPORTED | Upstream story.md'de adı geçen Kaeya bağlantılı içerik ve planör görev zincirini bitirdi. Yalnız adı geçen görevler; bölgedeki tüm karakter hikâyeleri değil. | [story](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/story.md) [playtest](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-playtest.md) |

### World Quest'ler ve ayrı etiketli dünya bağlamı

| Öncelik | Durum / köken | Kapsam | Kaynak |
|---|---|---|---|
| P1 | CLIENT_VERIFIED / UPSTREAM_REPORTED | In the Aftermath, engel/totemlerin kırılabilirliği düzeltildikten sonra oynandı ve bitirildi (tarihsel test). | [story](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/story.md) [playtest](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-playtest.md) |
| P1 | CLIENT_VERIFIED / UPSTREAM_REPORTED | **Dünya sistemi bağlamı (görev tamamlaması değil):** Mondstadt itibar görevleri/seviye ödülleri/haftalık istekler ve oculus toplama/sunma test edilmiş. | [status](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/status.md) [changelog](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/CHANGELOG.md) |
| P1 | NOT_TESTED / NO_REGIONAL_EVIDENCE | **Kapsam açığı:** Bu bölgede kapsamlı World Quest yürüyüşü veya tüm dünya grupları istemci kanıtı yok. | [status](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/status.md) [stage3_story](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/62d678fb030e5f11e7d9eeabf2ffb57e197c4bd3/docs/teyvat-offline/STORY_AUDIT.md) |

## Liyue

### Archon görevleri

| Öncelik | Durum / köken | Kapsam | Kaynak |
|---|---|---|---|
| P0 | CLIENT_VERIFIED / UPSTREAM_REPORTED | Upstream Chapter I Act I–III'ü The Fond Farewell'e kadar ve Turning Point'te üç Guizhong Ballista savaşını tamamladı. | [story](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/story.md) [status](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/status.md) |
| P1 | AUTOMATED_VERIFIED / UPSTREAM_REPORTED | Upstream yürüyüşü Chapter I Act I–IV, Liyue Chapter II Act IV (Jade Chamber Rising) ve belgelenen ara bölüm sonlarına ulaştı. | [walk](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-walk.md) |
| P1 | SKIPPED / UPSTREAM_REPORTED | Yürüyüş Act I ve II'de birer, Act III'te üç dövüş atladı. | [walk](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-walk.md) |
| P1 | BLOCKED / UPSTREAM_REPORTED | The Fond Farewell sonrası Rex Lapis'in bedeni Yujing Terrace'ta kalır; upstream istemci çizimi olarak tanımlıyor, sunucu grubu değil. | [story](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/story.md) |

### Karakter hikâyeleri

| Öncelik | Durum / köken | Kapsam | Kaynak |
|---|---|---|---|
| P1 | CLIENT_VERIFIED / UPSTREAM_REPORTED | Xiangling Cooking Showdown upstream tamamlanan hikâye/yan görev listesinde; malzeme teslimi test edilmiş. Yalnız isim bazlı; bölgeler arası geçebilir; tüm Liyue hikâyeleri kapsanmış değil. | [story](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/story.md) [changelog](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/CHANGELOG.md) |
| P2 | NOT_TESTED / NO_REGIONAL_EVIDENCE | Sabit kaynaklarda tam Liyue karakter hikâyesi kapsam haritası yok. | [story](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/story.md) [walk](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-walk.md) |

### World Quest'ler ve ayrı etiketli dünya bağlamı

| Öncelik | Durum / köken | Kapsam | Kaynak |
|---|---|---|---|
| P1 | CLIENT_VERIFIED / UPSTREAM_REPORTED | **Dünya sistemi bağlamı (görev tamamlaması değil):** Liyue Jueyun Karst turna heykeli bulmacası, Luhua Pool balık noktası ve Liyue Harbor crafting denendi. | [status](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/status.md) [changelog](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/CHANGELOG.md) |
| P1 | NOT_TESTED / NO_REGIONAL_EVIDENCE | **Kapsam açığı:** Upstream adı geçen dünya/yan görevleri bitirdi; bölgesel tüm World Quest kanıtı veya sayısal kapsam yok. | [story](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/story.md) [status](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/status.md) |

## Inazuma

### Archon görevleri

| Öncelik | Durum / köken | Kapsam | Kaynak |
|---|---|---|---|
| P0 | AUTOMATED_VERIFIED / UPSTREAM_REPORTED | Upstream yürüyüşü Chapter II Act I–III sonuna ulaştı; Act I sonrası Ayaka/Yoimiya ücretsiz hikâyeleri Act II geçişini sağlamak üzere tasarlandı. Act I–III doğal istemci tamamlaması bildirilmemiştir. | [walk](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-walk.md) [changelog](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/CHANGELOG.md) |
| P0 | SKIPPED / UPSTREAM_REPORTED | Sunucu yürüyüşü Act I bir, Act III iki dövüş atladı. | [walk](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-walk.md) |
| P0 | SOURCE_FIXED / UPSTREAM_REPORTED | RequiredStoryChapterSupport gerekli ücretsiz karakter hikâyelerini Story Key harcamadan başlatır; v7.2.0-2 kaynak düzeltmesi. | [changelog](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/CHANGELOG.md) [stage3_story](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/62d678fb030e5f11e7d9eeabf2ffb57e197c4bd3/docs/teyvat-offline/STORY_AUDIT.md) |
| P0 | NOT_TESTED / NO_REGIONAL_EVIDENCE | Act I→Ayaka/Yoimiya→Act II/III doğal canlı geçiş, yeniden giriş ve dövüşleri kontrol et. | [story](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/story.md) [stage3_story](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/62d678fb030e5f11e7d9eeabf2ffb57e197c4bd3/docs/teyvat-offline/STORY_AUDIT.md) |

### Karakter hikâyeleri

| Öncelik | Durum / köken | Kapsam | Kaynak |
|---|---|---|---|
| P0 | AUTOMATED_VERIFIED / UPSTREAM_REPORTED | Ayaka ve Yoimiya ilk karakter hikâyeleri upstream yürüyüşünde sona ulaşıyor. | [walk](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-walk.md) |
| P0 | SOURCE_FIXED / FORK_SYNTHETIC | Fork Stage3 kaynak/sentetik bölüm sınırı desteği; bölgesel istemci doğrulaması yok. | [stage3_tests](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/62d678fb030e5f11e7d9eeabf2ffb57e197c4bd3/docs/teyvat-offline/STAGE3_TESTS.json) [stage3_story](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/62d678fb030e5f11e7d9eeabf2ffb57e197c4bd3/docs/teyvat-offline/STORY_AUDIT.md) [stage3_candidate](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/62d678fb030e5f11e7d9eeabf2ffb57e197c4bd3/docs/teyvat-offline/STAGE3_CANDIDATE.md) |

### World Quest'ler ve ayrı etiketli dünya bağlamı

| Öncelik | Durum / köken | Kapsam | Kaynak |
|---|---|---|---|
| P1 | CLIENT_VERIFIED / UPSTREAM_REPORTED | **Dünya sistemi bağlamı (görev tamamlaması değil):** Bir Inazuma Electroseelie sandığına kadar takip edilmiş; Tsurumi sisi denenmiş. | [changelog](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/CHANGELOG.md) |
| P1 | SOURCE_FIXED / UPSTREAM_REPORTED | **Dünya sistemi bağlamı (görev tamamlaması değil):** Daha önce boş script alanlarına upstream kaynak düzeltmesi Inazuma/Enkanomiya'yı kapsıyor; bölgesel sayı yok. 377 toplam birkaç bölgeye ait; Inazuma'da 377 değil; changelog ilerleme istemci test edilmedi diyor. | [changelog](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/CHANGELOG.md) |
| P2 | NOT_TESTED / NO_REGIONAL_EVIDENCE | **Kapsam açığı:** Tüm bölgesel World Quest kapsamı bilinmiyor. | [status](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/status.md) |

## Sumeru

### Archon görevleri

| Öncelik | Durum / köken | Kapsam | Kaynak |
|---|---|---|---|
| P1 | AUTOMATED_VERIFIED / UPSTREAM_REPORTED | Upstream Chapter III Act I–V, Caribert/Inversion of Genesis sunucu yürüyüşü sonuna ulaştığını bildiriyor. Tam canlı oyun Liyue'de duruyor; sonraki yürüyüş oynanamaz adımlar içeriyor. | [walk](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-walk.md) [story](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/story.md) |
| P1 | BLOCKED / UPSTREAM_REPORTED | Caribert Destined Encounter küre grubu eksik, ev boş; sadece sunucuda olan içerik mevcut değil. IDs: subquest 800907; subquest 800911; scene 20180; group 133302739. | [gaps](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/quest-data-gaps.md) [playtest](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-playtest.md) |
| P1 | SKIPPED / UPSTREAM_REPORTED | Caribert test hesabı sohbetle duyurulan sahne atlamalarıyla ilerledi. Mağara 801214 kuralı da atlıyor; orası henüz oynanmamış. IDs: subquest 800909, 801018, 801214. | [story](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/story.md) [playtest](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-playtest.md) [gaps](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/quest-data-gaps.md) |
| P1 | FORCED / UPSTREAM_REPORTED | Caribert iki tarihsel adımı kural geliştirilirken quest finish ile bitirildi; doğal tamamlanma değil. IDs: subquest 800909, 800917. | [playtest](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-playtest.md) |
| P1 | SOURCE_FIXED / UPSTREAM_REPORTED | Inversion of Genesis 303125 deadlock giderildi; 303102 tüccar konuşması ayrı upstream denenmiş. Taramada hâlâ 3/69 oynanamaz adım. IDs: chapter 1307; subquest 303125, 303102, 303103, 303123, 303124. | [gaps](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/quest-data-gaps.md) [walk](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-walk.md) |

### Karakter hikâyeleri

| Öncelik | Durum / köken | Kapsam | Kaynak |
|---|---|---|---|
| P2 | NOT_TESTED / NO_REGIONAL_EVIDENCE | Genel Story Quest menüsü/yürüyüşü kanıtı var; Sumeru özelinde tam karakter hikâyesi listesi sabit belgede belirlenmedi. | [status](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/status.md) [story](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/story.md) |

### World Quest'ler ve ayrı etiketli dünya bağlamı

| Öncelik | Durum / köken | Kapsam | Kaynak |
|---|---|---|---|
| P1 | CLIENT_VERIFIED / UPSTREAM_REPORTED | **Dünya sistemi bağlamı (görev tamamlaması değil):** Withering Zone koruyucu/tümör/sandık upstream denenmiş; dallara vurma henüz test edilmemiş. | [changelog](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/CHANGELOG.md) |
| P2 | SOURCE_FIXED / UPSTREAM_REPORTED | **Dünya sistemi bağlamı (görev tamamlaması değil):** Daha önce boş script alanları (ortak 377), Sumeru eksik başlangıç aksiyonları kaynakta düzeltildi; beam emitters ve geniş bölgesel kapsam denenmedi. | [changelog](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/CHANGELOG.md) |
| P2 | NOT_TESTED / NO_REGIONAL_EVIDENCE | **Kapsam açığı:** Sumeru tüm World Quest sayısı/doğal oynama kanıtı burada yok. | [gaps](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/quest-data-gaps.md) [status](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/status.md) |

## Fontaine

### Archon görevleri

| Öncelik | Durum / köken | Kapsam | Kaynak |
|---|---|---|---|
| P1 | AUTOMATED_VERIFIED / UPSTREAM_REPORTED | Upstream sunucu yürüyüşü Chapter IV Act I–VI sonlarına ulaştı; 1403–1405 ve 1406 belirtilmiş. IDs: chapter 1403, 1404, 1405, 1406. | [walk](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-walk.md) [story](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/story.md) |
| P1 | BLOCKED / UPSTREAM_REPORTED | Fontaine kaynak taraması 137/458 oynanamaz adım (20/29 ana görev); sadece sunucuda olan script istemci verisinden sağlanamaz. | [gaps](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/quest-data-gaps.md) [story](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/story.md) |
| P1 | SOURCE_FIXED / UPSTREAM_REPORTED | Act I 400518/400618 ve Act II 400223 deadlock kaynakta giderildi; Fontaine heykeli açılınca gizli 74668 görev başlıyor. IDs: subquest 400518, 400618, 400223; quest 74668. Dalış açılması için istemci testi raporlanmadı. | [gaps](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/quest-data-gaps.md) [walk](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-walk.md) [changelog](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/CHANGELOG.md) |

### Karakter hikâyeleri

| Öncelik | Durum / köken | Kapsam | Kaynak |
|---|---|---|---|
| P2 | NOT_TESTED / NO_REGIONAL_EVIDENCE | Yaklaşık 4.0 sonrası hikâyelerde bazı adımlar hedef göstermeyebilir; Fontaine özelinde istemci tamamlanma kapsamı yok. | [status](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/status.md) |

### World Quest'ler ve ayrı etiketli dünya bağlamı

| Öncelik | Durum / köken | Kapsam | Kaynak |
|---|---|---|---|
| P2 | CLIENT_VERIFIED / UPSTREAM_REPORTED | **Dünya sistemi bağlamı (görev tamamlaması değil):** Upstream Fontaine müzik kayıtları ve tekrar oluşmama davranışı test edilmiş. | [changelog](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/CHANGELOG.md) |
| P2 | SOURCE_FIXED / UPSTREAM_REPORTED | **Dünya sistemi bağlamı (görev tamamlaması değil):** Yeni bölge sandık/oculi çiftleme ve yer düzeltmeleri Fontaine'i içeriyor; bölge çapında istemci kontrolü yok. | [changelog](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/CHANGELOG.md) |
| P2 | BLOCKED / UPSTREAM_REPORTED | **Dünya sistemi bağlamı (görev tamamlaması değil):** Balık durumu Fontaine ve sonrası spot verisi olmadığını söylüyor; spot uydurma veya tüm görevleri buna göre sınıflandırma. | [status](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/status.md) |
| P2 | NOT_TESTED / NO_REGIONAL_EVIDENCE | **Kapsam açığı:** Fontaine tüm World Quest kanıtı yok. | [status](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/status.md) |

## Natlan

### Archon görevleri

| Öncelik | Durum / köken | Kapsam | Kaynak |
|---|---|---|---|
| P2 | SKIPPED / UPSTREAM_REPORTED | Sunucu yürüyüşü Chapter V 1500–1506 sonuna çok sayıda script atlamasıyla ulaştı; canlı tamamlanma yok. IDs: chapter 1500, 1501, 1502, 1503, 1504, 1505, 1506. | [walk](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-walk.md) [story](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/story.md) |
| P2 | BLOCKED / UPSTREAM_REPORTED | Kaynak taraması 234/531 oynanamaz adım, 23/33 ana görev etkilenmiş. | [gaps](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/quest-data-gaps.md) [story](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/story.md) |

### Karakter hikâyeleri

| Öncelik | Durum / köken | Kapsam | Kaynak |
|---|---|---|---|
| P2 | AUTOMATED_VERIFIED / UPSTREAM_REPORTED | 18 Tribal Chronicle act upstream sunucu testinde başladı/bitti. | [status](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/status.md) [changelog](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/CHANGELOG.md) |
| P2 | CLIENT_VERIFIED / UPSTREAM_REPORTED | Bir Tribal Chronicle baştan sona oynandı ve sonraki başladı; act kimliği belirtilmemiş. | [status](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/status.md) |
| P2 | NOT_TESTED / NO_REGIONAL_EVIDENCE | Kalan Tribal Chronicle act'leri ve Natlan genel karakter hikâyeleri canlı doğrulanmamış. | [status](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/status.md) |

### World Quest'ler ve ayrı etiketli dünya bağlamı

| Öncelik | Durum / köken | Kapsam | Kaynak |
|---|---|---|---|
| P2 | CLIENT_VERIFIED / UPSTREAM_REPORTED | **Dünya sistemi bağlamı (görev tamamlaması değil):** Natlan çift sandık oluşumu düzeltmesi upstream denenmiş; oculi vakası henüz test edilmemiş. | [changelog](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/CHANGELOG.md) |
| P2 | SOURCE_FIXED / UPSTREAM_REPORTED | **Dünya sistemi bağlamı (görev tamamlaması değil):** Altı kabile itibar ve ödülü kaynakta var; oyunda henüz denenmedi. | [changelog](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/CHANGELOG.md) |
| P2 | AUTOMATED_VERIFIED / FORK_SYNTHETIC | **Dünya sistemi bağlamı (görev tamamlaması değil):** Stage3 phlogiston protokol/fixture test portu kilitli/dış bölge/dolum kontrollerini korudu; upstream canlı durumu hâlâ test edilmemiş. Sentetik Java fixture; dünya görevi oynanışı değil. | [stage3_tests](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/62d678fb030e5f11e7d9eeabf2ffb57e197c4bd3/docs/teyvat-offline/STAGE3_TESTS.json) [status](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/status.md) |
| P2 | NOT_TESTED / NO_REGIONAL_EVIDENCE | **Kapsam açığı:** Bölgesel tam World Quest canlı kanıtı yok. | [status](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/status.md) |

## Nod-Krai

### Archon görevleri

| Öncelik | Durum / köken | Kapsam | Kaynak |
|---|---|---|---|
| P2 | AUTOMATED_VERIFIED / UPSTREAM_REPORTED | Prelude–Act V sunucu yürüyüşü sona ulaştı; act/handoff kuralları kullanılmış. IDs: chapter 1602, 1600, 1601, 1603, 1604, 1605. | [walk](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-walk.md) [story](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/story.md) |
| P2 | SKIPPED / UPSTREAM_REPORTED | Yeni story raporu ve sabit changelog Act X'e ulaşıldığını ve VI–X arasında 16 atlanan adımı söylüyor; eski dev walk 602731'de duruyordu. IDs: chapter 1606, 1607, 1608, 1609, 1610, 1611; subquest 602731. 1607–1611 aralığı dev belgesindeki VII–X kapsamıdır; birebir chapter/act eşlemesi uydurulmadı; burada yeni yürüyüş yok. | [story](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/story.md) [walk](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-walk.md) [changelog](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/CHANGELOG.md) |
| P2 | CLIENT_VERIFIED / UPSTREAM_REPORTED | Upstream Act VI test hesabı Columbina konuşmasına (Nasha Town gece girişine) ulaştı; yalnız 602703/602704. IDs: subquest 602703, 602704. | [story](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/story.md) [changelog](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/CHANGELOG.md) |
| P2 | BLOCKED / UPSTREAM_REPORTED | Where the Moon Rises ve sonrası kaynak taraması 304/863 oynanamaz adım, 26/39 ana görev etkilenmiş. | [gaps](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/quest-data-gaps.md) [story](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/story.md) |

### Karakter hikâyeleri

| Öncelik | Durum / köken | Kapsam | Kaynak |
|---|---|---|---|
| P2 | NOT_TESTED / NO_REGIONAL_EVIDENCE | Nod-Krai özelinde tam karakter hikâyesi kanıtı yok; yukarıdaki Columbina adımları Archon, karakter hikâyesi kapsamı değil. | [story](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/story.md) [status](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/status.md) |

### World Quest'ler ve ayrı etiketli dünya bağlamı

| Öncelik | Durum / köken | Kapsam | Kaynak |
|---|---|---|---|
| P2 | SOURCE_FIXED / UPSTREAM_REPORTED | **Dünya sistemi bağlamı (görev tamamlaması değil):** Ortak sandık/oculi çift kayıt temizliği Nod-Krai'yi kapsar; bölge genelinde istemci testi kayıtlı değil. | [changelog](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/CHANGELOG.md) |
| P2 | CLIENT_VERIFIED / UPSTREAM_REPORTED | **Dünya sistemi bağlamı (görev tamamlaması değil):** Serenitea Nod-Krai realm değişim ve inşa/kayıt denenmiş; World Quest değildir. | [status](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/status.md) |
| P2 | NOT_TESTED / NO_REGIONAL_EVIDENCE | **Kapsam açığı:** Tam doğal Nod-Krai World Quest kanıtı yok. | [status](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/status.md) |

## Snezhnaya

### Archon görevleri

| Öncelik | Durum / köken | Kapsam | Kaynak |
|---|---|---|---|
| P2 | AUTOMATED_VERIFIED / UPSTREAM_REPORTED | Upstream sunucu yürüyüşü Act I–IV (1700–1703) sonuna ulaştı; tarihsel Act I retry döngüsü giderildi. IDs: chapter 1700, 1701, 1702, 1703; subquest 701139. | [walk](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-walk.md) [gaps](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/quest-data-gaps.md) |
| P2 | SKIPPED / UPSTREAM_REPORTED | Upstream 19 Aralık snapshot yürüyüşü Act V–VIII (1704–1707) sonuna 23 script atlamasıyla ulaştı; yeni koşullar görev dosyası/sıradan türetildi. IDs: chapter 1704, 1705, 1706, 1707; main_quest 7030, 7031, 7023, 7028, 7033, 7034, 7035, 7036, 7037. Snapshot testi daha önceki doğal zinciri doğrulamaz; sıra istemciyle denenmedi. | [walk](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-walk.md) [story](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/story.md) [changelog](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/CHANGELOG.md) |
| P2 | CLIENT_VERIFIED / UPSTREAM_REPORTED | Upstream Snezhnaya Act I başlangıcı denendi; Paimon 701104 adımı sohbetle atlanınca sonraki görev görüldü. IDs: subquest 701104. Kısmi başlangıç/atlama gözlemi; tam act başarısı değil. | [story](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/story.md) [walk](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-walk.md) |
| P2 | BLOCKED / UPSTREAM_REPORTED | Kaynak taraması 198/365 oynanamaz adım, 15/22 ana görev etkilenmiş. 7025–7027 ve 7029 ana görevleri Act VI chapter taşısa da o act parçası değil ve başlatılmıyor; ayrı envanter notu, bu ID'lerin engelli olduğunun kanıtı değil. | [gaps](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/quest-data-gaps.md) [walk](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/dev/story-walk.md) |

### Karakter hikâyeleri

| Öncelik | Durum / köken | Kapsam | Kaynak |
|---|---|---|---|
| P2 | NOT_TESTED / NO_REGIONAL_EVIDENCE | Sabit kaynaklarda tarihli Snezhnaya özel karakter hikâyesi tam istemci kanıtı yok. | [story](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/story.md) [status](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/status.md) |

### World Quest'ler ve ayrı etiketli dünya bağlamı

| Öncelik | Durum / köken | Kapsam | Kaynak |
|---|---|---|---|
| P2 | CLIENT_VERIFIED / UPSTREAM_REPORTED | **Dünya sistemi bağlamı (görev tamamlaması değil):** Upstream bir script sandık/oculus ve Chimeric Shellspinner arena/ödülünü denedi; gerçek ödül miktarı bilinmiyor. | [changelog](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/CHANGELOG.md) |
| P2 | CLIENT_VERIFIED / UPSTREAM_REPORTED | **Dünya sistemi bağlamı (görev tamamlaması değil):** Soğuk/ısı HUD, HP azalması, waypoint sıfırlama ve relog upstream test edilmiş; sonraki bölge hava alanı verileri eksik. | [changelog](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/CHANGELOG.md) [status](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/status.md) |
| P2 | SOURCE_FIXED / UPSTREAM_REPORTED | **Dünya sistemi bağlamı (görev tamamlaması değil):** Güney Snezhnaya önceden yüklenmeyen beş alan kaynakta düzeltildi; yalnız yeni boss arenası istemcide test edilmiş. | [changelog](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/CHANGELOG.md) |
| P2 | NOT_TESTED / NO_REGIONAL_EVIDENCE | **Kapsam açığı:** Tam Snezhnaya World Quest envanteri ve canlı ilerleme kanıtı yok. | [status](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/docs/status.md) |

## Sıradaki oturum

[Gerçek istemci ve izinli/isteğe bağlı hikâye diagnostik planı](PLAYTEST_NEXT_TR.md). [Makine okunur envanter](REGIONAL_PROGRESS.json) `validate_board.py` ile yapısal denetlenir, `render_board.py` ile üretilir. Bu araçlar görev verisi keşfetmez ve gerçek tamamlanma iddiasında bulunmaz. İncelenmemiş oyun kaynaklarını, gerçek kayıtları, kimlikli logları veya istemciyi yayımlama. PR açılmadı.
