# Sıradaki bölgesel oynanış ve koşullu hikâye diagnostik planı

Sonraki yetkili oturum için hazırlandı. **Bu pano ile oyun veya tam Story Walk çalıştırılmadı.** Stage3 adayından başlanacak; orijinal oturum ve kayıtlar korunacak. Yasal, sürüm uyumlu istemci/runtime/sahne verisi doğrulanamazsa dur ve BLOCKED kaydet; hizmet kısıtlaması aşma veya sızdırılmış script arama.

## Önkoşullar

- Kullanıcı daha sonra hedef cihaz işlemini açıkça onaylar; bugün yalnız kaynak/belge fixture. İstemci meşru edinilmiş 7.3.0 olmalı. Kaynak SHA, yerel sunucu artifact SHA, verilerin izin/uyum durumu, Java/MongoDB sürüm/port ve loopback ayarını [Stage3 çevrimdışı rehberinden](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/62d678fb030e5f11e7d9eeabf2ffb57e197c4bd3/docs/teyvat-offline/OFFLINE_OPERATIONS_EN.md) doğrula. Otomatik updater yok.
- Yeni izole test hesabı/veritabanı ve doğrulanmış geri yükleme yedeği kullan; eski gerçek kayıt yok. Paylaşılan MongoDB kullanma. Yedek öncesi kayıt/çıkış ve yazıcıları düzgün durdur.
- Bölge başlangıç ayarı, F2P profil seçimi, gerçek oyunda veya meşru temizlenmiş log'da görülen ID, bellek/ısı kararlılığı kaydedilsin. Ham log, config, oyun varlığı, hesap kimliği ve kayıt dosyası yayımlanmasın.
- Script atlaması, seed, komutla bitirme veya teleport geçici yöntemi doğal görev başarısı sayılmasın. Geçici yöntem deneyi ayrı sınıflandırılmalı. Sonraki chapter açılıyor diye bölge tamamlandı denilmemeli.

## Öncelikli doğal istemci oynanışı

| Öncelik | Bölge | Senaryo | Geçiş ölçütü / durma kuralı |
|---|---|---|---|
| P0 | Mondstadt | Yeni hesap Prologue I–III, mühür ışığı ve savaş, yeniden giriş, Dvalin hikâye savaşı | Normal adım geçişi, tek doğru ödül, ışık doğal toparlanır, düşman sayısı/sayaç doğru. Işık kaybı/sayaç/tırmanma tekrarlanırsa gerçek scene/group ve beklentiyi kaydet; yay geçici yöntemi ayrı, haftalık savaş ayrı. |
| P0 | Liyue | Doğal Chapter I Act I–III, çiçek konuşması, Jade Chamber/Golden House, Turning Point kuşatma, veda | Tek doğal ilerleme, normal sahne geçişi/sonraki görev; relog'da karşılaştır. Beden görsel sorunu ayrı kaydet; istemci düzenleme/silme yok. |
| P0 | Inazuma | Doğal AR ve görev önkoşulları; Act I → ücretsiz Ayaka/Yoimiya hikâyeleri → Act II/III | Ücretsiz gerekli chapter Story Key harcamamalı; Key gerekli normal görev meşru açılana kadar kapalı. Relog sonrası tek konuşma/init, dövüş ve tek ödül. |
| P1 | Sumeru | Doğal erişilirse Act I–V; Caribert ve Inversion of Genesis yalnız izinli veri mevcutsa | Doğal geçiş, deadlock/tüccar konuşması ID'lerini panoyla karşılaştır. Caribert scene/group script eksikse BLOCKED veya sunucu atlıyorsa SKIPPED, PASS değil. |
| P1 | Fontaine | İlk heykel/dalış açılması, Act I deadlock ve Act II 400223 erişilirse | Gizli 74668 meşru heykel açılınca başlar ve beklenen şekilde ilerler; relog testi, force yok. Eksik oda/grup BLOCKED. |
| P2 | Natlan | Doğal chapter geçişi, Tribal Chronicle act'leri, izinli açık waypoint/statue phlogiston | Kilitli/Natlan dışı dolmaz, meşru açılan dolumu doğru yapar; sentetik sonucu oyuncu başarısı sayma. Script eksiklerini kaydet. |
| P2 | Nod-Krai | Prelude→Act V, sonra doğal açılırsa VI; 602703/602704 ve 602731 erişilirse | Konuşma/sahne girişi/değişkenler istemci olayıyla ilerler; atlama/engel ayrı. Seed sonraki act hikâye tamamlaması sayılmaz. |
| P2 | Snezhnaya | Act I başlangıcı, retry branch ve 701104 Paimon; sonraki act yalnız meşru destekli veriyle | Retry gerçek başarısızlığa bağlı, otomatik atlama değil. 701104 eksik script görülürse SKIPPED/BLOCKED. Soğuk göstergesi/relog ve meşru ödüller ayrı dünya sistemi testi. |

World Quest için upstream'in adı belirtilen tamamlanmış az sayıdaki görevi kontrol olarak seç, sonra her bölgede doğal açılan görevleri deneyip kaydet; tek testten tümünü çıkarma. Sandık, müzik kaydı, bulmaca, soğuk/su mekanikleri dünya sistemi testi olarak ayrılır. [Genel oynanış kontrol listesi](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/62d678fb030e5f11e7d9eeabf2ffb57e197c4bd3/docs/teyvat-offline/PLAYTEST_TR.md) çift spawn, günlük görev, resin, dilek, kayıt/relog testlerini zaten içerir.

## Koşullu sunucu diagnostik testi (gerçek oyundan ayrı)

Yalnız tamamen izole **atılabilir MongoDB** ve açıkça izinli/uyumlu kaynaklarla. Sabit [StoryWalkTest](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/src/test/java/emu/grasscutter/game/quest/StoryWalkTest.java), [StoryWalkFromChapterTest](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/src/test/java/emu/grasscutter/game/quest/StoryWalkFromChapterTest.java) ve [UnplayableQuestsExportTest](https://github.com/propanisen/Grasscutter/blob/d39e7352260b8962eec408096401da895a0aa840/src/test/java/emu/grasscutter/game/quest/UnplayableQuestsExportTest.java) kaynaklarını önce oku. Walk testleri DB collection adını değiştirir, rastgele test DB oluşturup siler; **iki** connection URI de yalnız seçilen yerel atılabilir MongoDB'yi göstermeli. Gerçek kayıt üzerinde veya kullanıcı cihazında izinsiz çalıştırma.

Temiz yetkili checkout'ta kaynak testi (istemci/kaynak gerekmez):

```sh
bash gradlew test -PskipHandbook=1 -PexcludeTags=integration,pending73
PYTHONDONTWRITEBYTECODE=1 python3 -m unittest discover -s tools/tests -p test_storywalk_md.py -v
```

**Daha sonra isteğe bağlı integration, bugün çalıştırılmadı:** yalnız yukarıdaki giriş koşulu sağlanınca. Aynı DB'de paralel koşu yok; her koşunun raporu ayrı saklanmalı. Integration etiketi dışlanmamalı ve opt-in environment flag'leri gerekli:

```sh
GRASSCUTTER_UNPLAYABLE_EXPORT=1 bash gradlew test -PskipHandbook=1 \
  --tests '*UnplayableQuestsExportTest'
# build/unplayable-quests.json

GRASSCUTTER_STORY_TEST=1 bash gradlew test -PskipHandbook=1 \
  --tests '*StoryWalkTest'
# build/story-walk.txt

# Yeni sunucu yürüyüş günlüğü/snapshot; yeni, kişisel olmayan benzersiz test adı seç.
GRASSCUTTER_STORY_FROM=prologue GRASSCUTTER_STORY_SAVE=stage4-walk-01 \
  bash gradlew test -PskipHandbook=1 --tests '*StoryWalkFromChapterTest'
# build/story-walk-from.txt ve build/story-walk-from.json

# Eşleşen yerel çıktılarla Stage3 düzeltilmiş rapor aracı.
python3 tools/storywalk-md.py resources build/story-walk-from.json \
  build/unplayable-quests.json build/lists
```

Doğal ilerleme ölçmek için chapter seed kullanma: kaynak numeric chapter seed ile eski görevleri finished yapıp AR yükseltiyor, eksik önkoşul bırakabilir. Seed FORCED (yardımlı) kanıttır. Gerçek prologue walk snapshot'ından dar otomatik diagnostik devam yapılabilir, geçmişi gerçek istemci oynanmış saydırmaz. Önceki snapshot'ı korumak için ayrı yeni çıktı adı, kaynak/forced/skipped sayıları kaydı. Export telifli oyun açıklamaları veya özel veri içerebilir; yerelde incele, özel tut, ham kaynak export yayımlama.

Stage3 düzeltilmiş `storywalk-md.py` done/forced/skipped/seeded/unknown/unrecorded ayırır. Yalnız Gradle PASS'e değil günlük ve assertion'a bak: StoryWalkTest esas olarak Prologue bitişini denetler; tüm rota veya görsel davranış garantisi değildir. Eksik script engel kalır. Wiki güncellemesi veya PR otomatik gönderilmez.

## Küçük gözlem günlüğü

Her gözlem için *yeni* özel kayıt: gerçek build/client sürümü, bölge, kategori, görülen ID ve ID türü (bilinmiyorsa boş), olay, beklenen/gözlenen, önceki/son görev durumu, doğal/yardımlı/atlama bayrakları, relog/teleport bağlamı, tekrar sayısı ve zaman. Yalnız temizlenmiş kimliksiz kanıt. Mevcut [yerel diagnostic CLI](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/62d678fb030e5f11e7d9eeabf2ffb57e197c4bd3/tools/teyvat-diagnostic.py) küçük açık event/outcome raporu verir, yükleme yapmaz; kabul edilen alanlar belgede. Bu panoda yedi durum kullan, upstream/otomatik sonucu bizim CLIENT_VERIFIED yapma. Sonraki istemci kanıtında yeni sürümlü pano ve açık köken tut, baseline'ı silme.

Mevcut pano yapısal doğrulama ve yeniden üretim (standart kütüphane, ağ yok):
```sh
python3 validate_board.py REGIONAL_PROGRESS.json
PYTHONDONTWRITEBYTECODE=1 python3 -m unittest -v test_validate_board.py
python3 render_board.py
```
