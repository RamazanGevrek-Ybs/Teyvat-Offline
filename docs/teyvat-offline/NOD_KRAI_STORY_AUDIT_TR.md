# Nod-Krai VI–X / Columbina hikâyesi: kanıtlar ve istemci doğrulama planı

**Durum: gerçek oynanış BLOCKED.** Sabit checkpoint `62d678fb030e5f11e7d9eeabf2ffb57e197c4bd3` (7.3.0 sunucu) yalnız kaynak kodu üzerinden incelendi. Oyun istemcisi, izinsiz resource pack, tescilli sahne scripti, hesap veya save edinilmedi. Bu denetimde hiçbir görev ilerletilmedi, tamamlanmadı veya atlanmadı. Yeni paket/oynanış davranışı uygulanmadı.

## 1. Birbiriyle farklı görünen upstream raporları

| Kaynak | Gerçekte kanıtladığı |
| --- | --- |
| `docs/dev/story-walk.md`, v7.3.0-4 changelog | Eski otomatik yürüyüş 6027 ana görevindeki 602731 adımında, istemcinin ayarladığı bir quest variable beklerken durdu; o koşuda VII–X'e ulaşılmadı. |
| [Kamuya açık Story Walk wiki](https://github.com/propanisen/Grasscutter/wiki/Story-walk-Archon-Quests) | Açıkça 12 Aralık 2026 tarihli eski 7.2 koşusu, 14 Aralık yayımlanmış. 602731 duruşu ve sonraki bölümlere ulaşılamaması tarihsel teşhisi doğruluyor. Güncel 7.3 koşusu değil. |
| Daha yeni changelog (602731 satırı) | Act VI başlangıç kuralları, gizli adım sırası ve gece Nasha Town girişinin onarıldığını; otomatik yürüyüşün Act X sonuna ulaştığını bildiriyor. |
| `docs/story.md`, 26 Aralık 2026 | VI–X otomatik yürüyüşte **16 atlanan adımla** tamamlanmış (sahne girişi/istemci değişkenleri). Geliştiricinin oyun içi doğrulaması yalnız 602703/602704'e kadar: gece Nasha Town girişi ve ilk konuşmalar; festival veya sonraki act'ler doğrulanmış değil. |

Eski 602731 duruşunu son otomatik test sonucu gibi göstermek yanlış. Sonraki atlama/zorla bitirme içeren yürüyüşü de gerçek hikâye tamamlanması saymak yanlış. Güncel 7.3 adım-bazlı rapor bu kaynaklar arasında bulunmadı; 16 adımın kesin ID'leri bilinmiyor. Eski wiki yalnız gözlem planı için kullanılabilir, güncel hataların kanıtı değil.

## 2. Zaten mevcut kaynak onarımları

- `archon_act_starts.json`: chapter 1606 head 6024, AR 28, 1605'ten sonra. Kaynak, ana görev zincirini 6024 → 6027 → 6028 olarak tanımlıyor.
- `RestoredAcceptConditions.applyBypass`, `side_steps_derived.json`: 26 başlangıç koşulu değişikliği. Örneğin 602701 eski 602733 bağımlılığı yerine 602711 çalışırken başlıyor; 602731, 602730 yerine 602703 çalışırken başlıyor; 602704 de 602703 ile birlikte başlıyor. Mevcut test 602702 ve 602703 başlangıçlarının değiştirilmediğini denetliyor. Bunlar başlangıç sırası değişiklikleri, gerçek bitirme koşullarının kanıtı değil.
- `RestoredQuestExecs`, `restored_execs_manual.json`: 602701 başlangıcına sahne 3 point 1814 açma işlemi ekliyor; gece Nasha Town girişi (dungeon 1282). Kaynak, 602705 tamamlanırken girişin kapatıldığını belirtiyor. `ExecUnlockPoint` normal ilerleme yolunu kullanıyor. Aktif eski save'de başlangıç işlemleri genel olarak yeniden yürütülmediğinden ayrıca gözlem gerekebilir; toplu replay önerilmiyor.
- Mevcut `SideStepsTableTest` ve `RestoredQuestExecsTest` tabloda belirli kayıtları denetliyor. İstemci etkileşimi, konuşma, festival mini oyunları veya değişken geçişleri kanıtlanmış değil.

## 3. Somut kaynak uyuşmazlığı: QuestVar paket köprüsü

Pinli açık kaynak projenin 7.3 şemasındaki alanlar:

| Mesaj | Güncel opcode (kaynak eşlemesi) | İlgili alanlar |
| --- | ---: | --- |
| QuestUpdateQuestVarReq | 9637 | parent ID (1), child quest ID (3), tekrarlı operasyon listesi (5), parent-var sequence (13) |
| QuestVarOp | iç mesaj | signed int32 değer (12), bool is_add (4), uint32 index (5) |
| QuestUpdateQuestVarRsp | 7777 | child ID (1), parent ID (4), parent-var sequence (7), retcode (15) |
| QuestUpdateQuestVarNotify | 3506 | parent ID (1), tekrarlı int32 değerler (13), parent-var sequence (15) |

`HandlerQuestUpdateQuestVarReq` içinde hâlâ 7.0'a ait "yalnız quest ID taşır" açıklaması var. Gerçekte 7.3 generated req'ini ayrıştırır; main/child görevi çözer, ana görev bulunmazsa not-exist retcode, bulunursa **hiçbir operasyonu işlemeden** success yanıtı gönderir. `PacketQuestUpdateQuestVarRsp` ID/retcode yazar ama sequence yazmaz; notify ID/değerleri yazar ama sequence yok. Pinli kaynakta bu mesajların semantiği için özel test bulunmadı.

Eski [Grasscutters/Grasscutter development handler](https://github.com/Grasscutters/Grasscutter/blob/development/src/main/java/emu/grasscutter/server/packet/recv/HandlerQuestUpdateQuestVarReq.java) tarihsel referanstır: operasyonları dolaşıp set/inc/dec çağırır ama sequence doğrulaması yoktur; negatif-add dalı, çıkarma yapan metoda negatif sayı veriyor. 7.3'e körlemesine geri taşınmamalı.

Bu **kesin şema-handler uyuşmazlığıdır ama 602731'in gerçek operasyonu, beklenen index/değer, sequence sahipliği/tekrar kuralları ve gerçek bitirme kaynağı doğrulanmadı**. Her istemci operasyonuna izin vermek ilgisiz görev durumunu etkileyebilir; bir ekleme paketinin iki kez uygulanması ilerlemeyi bozabilir. Eski kodu kopyalama, tahmini ACK sequence, değişken zorlama veya sahte paket yok. Gerçek yerel istemci kanıtı toplanmadan düzeltme yapılmadı. Success yanıtı işlemin uygulandığı anlamına gelmez.

İlgili diğer yollar:
- `GameMainQuest.setQuestVar/incQuestVar/decQuestVar` işaretli int parent değişkenini günceller, başlangıç/bitirme koşullarına event gönderir ve güncel değer listesini bildirir. Genel signed-variable/yeniden kontrol düzeltmeleri Aşama 4'te ayrı işleniyor; 602731 özel bypass değil.
- `ContentQuestVarEqual.matches` gerçek parent değerini kontrol eder; event index/parent kimliği varsa doğrular. `ConditionQuestVar*` başlangıç koşulları için. 602731'in gerçek efektif finish condition verisi bu denetimde yok.
- Quest/talk exec'ler gerçek yetkili set/inc/dec yoludur. `ExecBatchSetQuestVar` yazmadan önce slot kontrolü yapar ve kaydeder; rastgele istemci paketleriyle değiştirilmemeli.
- Lua `ScriptLib.GetHostQuestState/GetQuestState` görev durumu okur. `AddQuestProgress` isimli ilerleme sayacını kaydedip Lua-notify event'i üretir. Grup değişkeni API'si ayrıdır; quest-var index/değer kanıtı değildir. Bu görev için izinli kaynakta özel Lua scripti bulunmadı.

## 4. Sonraki act'ler: gerçek ön koşullara göre

Güncel başlangıç tablosu Act VII için 1606 sonrası head 6003, IX için 1608 sonrası head 3034, her ikisinde AR 28 belirtiyor. VII kaynak notuna göre sabah saat koşulu sunucuda zorlanmıyor; gerçek test normal saat koşuluna göre yapılmalı. Eski wiki şu ana görev gruplarını gösteriyor (yalnız tarihsel plan):

| Chapter | Bilinen ana görev ID'leri | Kanıt / sıradaki kontrol |
| --- | --- | --- |
| 1606, VI | 6024, 6027, 6028 | Son bilinen gerçek kontrol 602703/704. Her gereken festival olayı, gerçek değişken ilerlemesi ve 6028 geçişi test edilmeli. |
| 1607, VII | 6003, 6022, 6023 | En yeni otomatik rapor VI–X arasında atlamalı tamamlanma bildiriyor; VI'dan doğal geçiş, saat, etkileşim gerçek oyunda doğrulanmadı. |
| 1608, VIII | 6015, 6016, 6017 | Upstream'e göre doğal geçiş; her ana görevin gerçekte başlangıcı/sonu gözlemlenmeli. |
| 1609, IX | 3034, 3035, 3036 | Başlangıç kuralı var. Eski wiki sahne eksikleri işaretliyor; tarihsel sayılarla güncel durumu varsayma. |
| 1611, X | 6034, 6035, 6036, 6038 | Eski wiki bu ana görevleri burada, 6037'yi chapter 6034 altında ayrıca gösteriyor. 1610'u veya 6037'nin zincire zorla katılmasını varsayma; güncel istemci/veri ile doğrula. |

Her engel ayrı kaydedilecek, tamamlanma puanına gizlenmeyecek.

## 5. Yetkili yerel istemcide kesin deney planı (bekliyor)

İzole ve yedekli test veritabanı, normal ilerlemeyle Act V'i bitirmiş test hesabı, AR 28+, 7.3.0 istemci ve pinli sunucu. Varsa önceki Act VI save'i ayrı test veritabanına kopyalanıp yeni girişle karşılaştırılır. Asıl save dokunulmaz. Görev komutu, yapay finish/skip, değişken yazma, ödül hilesi, sahte/replay paket, resmî sunucu müdahalesi yok.

### Sınırlı yerel log

Mevcut sunucunun decoded packet logger'ı kullanılabilir. Config biçimi doğrulanıp yedeklenir; yalnız izole test sunucusunda geçici:
- `server.game.logPackets = "WHITELIST"`
- `server.game.isShowPacketPayload = true`
- Bilinmeyen alan için gerekirse `server.game.isShowPacketRawFields = true`
- İlk `server.debugWhitelist`: `[9637,7777,3506,22427,22259,26297,179,20658,3146,26399,24530,28255,4107,8167]`

Bunlar kaynakta QuestVar Req/Rsp/Notify, görev durum/ilerleme, NPC konuşma, görev ilerleme Req/Rsp, dungeon giriş Req/Rsp, scene giriş ve tamamlanma mesajları. Girişte engel varsa ayrıca 282/22635 (DungeonEntryInfo), 9943/1371 (QuestTransmit), 4492/4095 ve 29835/26449 (scene readiness/init). Festivalde entity yoksa 22780/9256 ve 23218/2136 (QuestCreate/DestroyEntity), 21946/28734 (QuestDestroyNpc). Opcode eşlemesi `PacketOpcodes.java` kaynak bilgisidir, gerçek wire henüz doğrulanmadı. Login/token, özel iletişim, UID, kimlik doğrulama ve save içeriklerini public rapora koyma. Test bitince log ayarları geri alınır.

### Oynanış gözlemi

1. Önceki act doğal yoldan biter; chapter/parent/child state ve saat kaydedilir. 6024/6027/6028 sırasız bitmiş görünmemeli.
2. Gece Nasha Town'a normal girilir. Point 1814, kaynak sahne, gerçek dungeon/yüklenen scene, mevcut group, geçiş ve karakter modu kaydı. Sahne/script yoksa **BLOCKED**, başarı adı altında atlama yok.
3. İlk konuşmaları bitir ve festival hedeflerine ilerle. Kamuya açık [rehber](https://www.hoyodex.com/wiki/genshin-impact/the-night-the-moon-returns-home) farklı festival standları, son konuşma ve geçici Columbina-only story modu tanımlıyor. Yalnız navigasyon ipucudur; değişken ID'si değildir. Gereken etkinlikleri ayrı ayrı normal yoldan oynayıp görünür sonuç/quest state kaydedilir.
4. 602731 gerçekten aktifken odaklan. Yetkili yerel instance içindeki **efektif finish condition** yalnız bu adım için okunur: tip, değişken index, hedef, karşılaştırma ve logic combine. Gerçek parent değerleri önce/sonra salt okunur karşılaştırılır. İstemcinin gönderdiği orijinal operasyon sırası, signed değer, index, is_add, parent/child ID ve sequence kaydedilir; response retcode/sequence ve notify var mı incelenir. İlgisiz kimlikler sansürlenir.
5. Ayrım: **hiç paket yok** → gerçek etkileşim, mini oyun, konuşma, sahne veya authored exec araştır; **paket var, değer değişmedi** → yukarıdaki köprü adayı; **değer gerçek saklandı fakat geçiş olmadı** → koşul/yeniden kontrol; **scene/script yok** → kaynak engeli, bypass yok. Index/değer uydurma.
6. Yalnız oyun izin veriyorsa aynı gerçek UI eylemi normal şekilde tekrarlanır; doğal duplicate/cancel davranışı görülür, test kopyasıyla yeniden giriş denenir ve sayacın korunması kontrol edilir. Paket replay yok; çift etki/ödül olmamalı.
7. Son konuşma, 602705 kapanışı ve 6028 geçişi normal ilerleme ile gerçekleşmeli; özel karakter modu bitip asıl takım geri gelmeli, ödül bir kez.
8. VII–X için tabloya göre devam. VII'de normal 08:00–12:00 saat aralığını gözle (bkz. [kamuya açık hedef rehberi](https://wiki.hoyolab.com/pc/genshin/entry/9300?lang=en-us)). İlk eksik sahne/hedef, quest ID, koşul, veri/sürüm kaydı; ileri bölüme geçmek için zorlama/atlama yapma.

Kod zaten bazı oynanamayan görev adımlarını otomatik atlar ve Story Walk adımı zorla bitirebilir. Gerçek testte biri gerçekleşirse sonuç **AUTO-SKIPPED / NOT PLAYED** olarak kaydedilir; oynanabilir ilerleme kanıtı kabul edilmez. Hiçbiri PASS değildir.

### Paket değişikliğinden önce gerekli kanıt

En az bir gerçekten başarılı yerel etkileşim, boş olmayan QuestVarOp listesi, tekrar/sequence davranışı, tam efektif finish predicate, değerin güncellenmediği gözlemi ve ilişkinin gerçek etkileşimce yetkilendirildiğini gösteren kanıt. Ardından yalnız aktif görev ve doğru parent sahipliği, geçerli index, signed ekleme, sequence/tekrar ve kalıcı kayıt için dar kapsamlı doğrulama tasarlanır. Geçersiz index/bilinmeyen/ilgisiz/eski istek ilerlemeyi değiştirmemeli; negatif signed değer tek başına geçersiz değildir. Geçerli işlem, tekrar, bozuk slot, yanlış parent veya tamamlanmış görev, restart/yeniden giriş testleri geçmeden genel değişiklik yapılmaz. Kanıt yoksa köprü engelli kalır.

## 6. Teslimat ve sınırlar

19 kaynak/tablo/şema iddiası (14 pinli kaynak dosyası SHA-256 değeri) oyun varlığı olmadan doğrulandı; `NOD_KRAI_SOURCE_AUDIT.json` manifestte. Tahmini paket semantiği için yeni Java işlevi/testi eklenmedi. Genel quest-variable hatası Aşama 4'te ayrı işleniyor ve 602731'in nedeni olduğu iddia edilmiyor. Gerçek oynanış yok, izinsiz kaynak yok, ana dal değişmedi.
