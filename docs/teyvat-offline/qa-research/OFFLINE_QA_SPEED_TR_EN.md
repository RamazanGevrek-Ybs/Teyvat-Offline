# Offline QA acceleration feasibility / Çevrimdışı QA hızlandırma fizibilitesi

## TR — Karar: araştırma, etkinleştirme değil

İncelenen Teyvat tabanı: `1ef8ac137c506858130299fb613da651efb38a69` (Stage5e). Bulutta salt kaynak incelemesi. İstemci açılmadı, yüklenmedi, değiştirilmedi. Kullanıcı bilgisayarı, canlı kayıt, hesap veya Colab kullanılmadı. **Native hız testi: 0; güvenli olduğu doğrulanmış 2x–10x: 0.**

### Somut bulgu

Mevcut forkta zaten istemci ölçeğine yönelik bir geliştirme var: [GameSpeedScript](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/1ef8ac137c506858130299fb613da651efb38a69/src/main/java/emu/grasscutter/server/packet/send/GameSpeedScript.java) satır 12–15 listesinde 1, 2, 3, 5 ve 10 dahil 17 hazır değer bulunuyor. [WindyCommand](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/1ef8ac137c506858130299fb613da651efb38a69/src/main/java/emu/grasscutter/command/commands/WindyCommand.java) satır 167–168, istemcide çalıştırmak üzere bir derlenmiş Lua paketi yolluyor. [Mevcut test](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/1ef8ac137c506858130299fb613da651efb38a69/src/test/java/emu/grasscutter/server/packet/send/GameSpeedScriptTest.java) sayısal değer/paket ve şablon tutarlılığını sınamak için yazılmış; native fizik, animasyon, diyalog veya görev güvenliğini kanıtlamıyor. Bu tur test tekrar çalıştırılmadı. 
[Upstream açıklaması](https://github.com/propanisen/Grasscutter/blob/main/docs/dev/game-speed-7.2.md) özelliğin Unity istemci zamanına müdahale ettiğini, server zamanını değiştirmediğini söylüyor. Doküman başlığında 7.2 yazdığından ve hareketli main kaynağı olduğundan 7.3 native uyumluluğunu oradan çıkarmıyoruz. Aynı özelliğin pinli kaynakta bulunması daha güçlü kaynak kanıtıdır; güvenlik mekanizmasına dokunmadığının kanıtı değildir. Bu nedenle istemciye kod yürütme komutu, paket oluşturma tarifi veya hız aracı kurulum adımı önermiyoruz. Açık kaynak olması tek başına güvenli/izinli olduğu anlamına gelmez. [HoYoverse kullanım şartları](https://genshin.hoyoverse.com/en/company/terms) ve [üçüncü taraf yazılım duyurusu](https://genshin.hoyoverse.com/en/news/detail/103714) resmi istemci/hizmetlerde bu tür değişikliklerin riskini açık biçimde belirtir. Çevrimdışı çalışması bu riski otomatik kaldırmaz.

### Neden tek hız çarpanı güvenli kabul edilemez?

| Alan | Kanıt / olası risk |
|---|---|
| Hareket, düşme, boğulma, zıplama | Unity fizik güncellemeleri scaled time'a bağlı olabilir; yüksek çarpanda callback yükü veya fizik hassasiyeti değişebilir. Genshin davranışı ölçülmedi. |
| Savaş, beceri, reaksiyon, bekleme | İstemci animasyonu ile gerçek sunucu süreleri ayrışabilir; hasar sırası, cooldown ve buff süreleri yanlış gözlenebilir. |
| Kamera, UI, animasyon, ara sahne | Scaled/unscaled/manual/DSP zaman kaynakları farklıdır; hepsinin aynı anda hızlanacağına dair kanıt yok. |
| Diyalog, dudak hareketi, ses | Ses saati ile animasyon saati farklı çalışabilir; replik kaybı veya senkron kayması mümkün. |
| Günlük görevler, resin, ödüller | Sunucu gerçek zaman ve oyun içi zaman kullanır; istemci hızı bunları doğru şekilde hızlandırmaz. |
| Quest değişkenleri, sahne ve kayıt | Görev olayları, scene entry/token ve kayıt sıraları bozulabilir; açıkça tamamlandı mesajı uydurmak kabul edilemez. |
| Isınma | Yüksek simulation hızı daha çok iş çıkarabilir; kullanıcının mevcut sıcaklık koşullarında denenmemeli. |

[Unity Time.timeScale](https://docs.unity3d.com/6000.0/Documentation/ScriptReference/Time-timeScale.html), [fixedDeltaTime](https://docs.unity3d.com/6000.0/Documentation/ScriptReference/Time-fixedDeltaTime.html) ve [DirectorUpdateMode](https://docs.unity3d.com/6000.0/Documentation/ScriptReference/Playables.DirectorUpdateMode.html) genel motor davranışını açıklar; bunlar Genshin'in kesin motor sürümünü veya uygulamasını ispatlamaz.

Repo kanıtı: [GameServer](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/1ef8ac137c506858130299fb613da651efb38a69/src/main/java/emu/grasscutter/server/game/GameServer.java) satır 321–385 ve 470–485 gerçek senkron tick/scheduler ve zaman ölçümleri kullanır; [ConfigContainer](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/1ef8ac137c506858130299fb613da651efb38a69/src/main/java/emu/grasscutter/config/ConfigContainer.java) satır 391 varsayılan tick aralığı 200ms. [DungeonManager](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/1ef8ac137c506858130299fb613da651efb38a69/src/main/java/emu/grasscutter/game/dungeons/DungeonManager.java) sahne zamanı ve ayrıca monotonic süre limiti kullanıyor; [PlayerBuffManager](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/1ef8ac137c506858130299fb613da651efb38a69/src/main/java/emu/grasscutter/game/player/PlayerBuffManager.java) satır 210/245 gerçek milisaniye. [ContentGameTimeTick](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/1ef8ac137c506858130299fb613da651efb38a69/src/main/java/emu/grasscutter/game/quest/content/ContentGameTimeTick.java) gün/saat üzerinden şart değerlendirir, [HandlerChangeGameTimeReq](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/1ef8ac137c506858130299fb613da651efb38a69/src/main/java/emu/grasscutter/server/packet/recv/HandlerChangeGameTimeReq.java) gerçek dünyadaki normal oyun içi saat isteğini uygular. Saati değiştirme, hızlandırma değildir; global tick aralığını düşürmek de aynı şey değildir. Ödül ve gerçek zaman sınırlarını etkileyecek global clock değişikliği yok.

| Çarpan | Mevcut kaynak temsili | Native oyun kararı |
|---|---|---|
| 1x | Var | Normal oynanış; diğer testlerin referans koşulu |
| 2x | Var | Güvenlik ve gerçek oyun doğrulanmadı |
| 3x | Var | Güvenlik ve gerçek oyun doğrulanmadı |
| 5x | Var | Yüksek ayrışma/ısı riski, deney önerilmez |
| 10x | Var | Yüksek ayrışma/ısı riski, deney önerilmez |

### Güvenli alternatif

1. **Native 1x**: oyun içindeki normal ilerleme ve varsa oyunun kendi metin ilerletme/atlama kontrolü. Atlanan sahne doğal izleme sayılmaz. 7.3'te hangi sahnelerde atlama mümkün olduğu doğrulanmadı.
2. **QA akışı**: gerçek handler'ları, disposable test hesaplarını ve tek sunucu açılışında birden fazla bağımsız senaryoyu kullan. Mevcut [strict policy](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/1ef8ac137c506858130299fb613da651efb38a69/src/test/java/emu/grasscutter/game/quest/StoryWalkStrictPolicy.java) kaydı sadece açık delille değerlendirir; zorla biten, seed edilen, oynanamayan ve bloklanan durumları gerçek oynanış diye saymaz. Sunucu fixture'larının kazanımı süre tasarrufudur, native hız çarpanı değil. İstemciye dayalı plot/cutscene olayında kanıt yoksa dur. Halihazırda tek boot/iki gerçek izole senaryo kaydı mevcut; süre kazancı ölçülmedi.
3. **Yalnızca bize ait kaynak kodda timer birim testi**: izole, enjekte edilebilir Clock (Java standard), deterministik zaman ilerletme, normal üretim saatini değiştirmeden. Sadece açıkça zaman varsayımı kullanan küçük birim için, e.g. gün aralığı sınırı. Sonucu simülasyon etiketiyle ayır. Bu bir tasarım önerisidir, yeni prototip yazılmadı.
4. **QA delili inceleme**: kullanıcı tarafından kaydedilmiş ve yetki verilmiş mevcut görüntüyü VLC gibi açık kaynak medya oynatıcısında hızlı izleme; oyuna ve save'e etki etmez. [VLC resmi kaynak](https://www.videolan.org/vlc/). Ses/cutscene incelemesinde 1x referansı koru. Yeni medya kaydı/varlık indirme yok.
5. Open-source istemci hız araçları, farklı eski Grasscutter forkları, sistem saatini değiştiren araçlar ve üçüncü taraf binary'ler native 7.3 için güvenli alternatif olarak doğrulanmadı. Güvenlik kontrolü devre dışı bırakma, süreç müdahalesi veya kod enjeksiyonu gerektiren seçenekler kapsam dışı.

İleride geliştirici tarafından gerçekten izinli ve güvenli native hız kontrolü mevcutsa önce 1x karşılaştırmalı ayrı test kaydı: hareket/düşme/boğulma, cooldown/hasar, kamera, sahne/quest progress, ses, server/client süreleri, kayıt hash ve yeniden giriş; tek bir uyuşmazlıkta dur. Otomatik 1x geri dönüşünün gerçekten çalıştığı ispatlanmadan ileri çarpan denenmez. Kullanıcının cihazındaki sıcaklık sorunu çözülmeden native çalışma yok. Bu araştırma için hiçbir istemci müdahalesi, hız ayarı veya geliştirme dağıtımı yapılmadı.

---

## EN — decision: investigate, do not activate

Pinned Stage5e source already contains a client-side speed facility, including all requested factors. The implementation transmits compiled Lua; the upstream documentation describes a client clock change without server clock scaling. Presence and existing serialization tests do not establish native safety, authorization, or 7.3 gameplay behavior. No invocation instructions, package generation, installation or security bypass are proposed. Official HoYoverse sources and the Unity API links above provide policy and general engine evidence, not proof of Genshin's implementation.

The risk is multiple independent clocks: physics and animation can be scaled, scene timelines may use game, unscaled, manual or audio timing, while local server ticks, buffs, timeouts and world days are separate. Raising a factor can therefore alter physics, combat order, cutscene/audio synchronization and quest evidence; it may increase load. 2x, 3x, 5x and 10x are representable by the source but NONE is verified as a safe native factor. Normal 1x remains the acceptance baseline. Do not alter system time or global tick rate.

Instead, use normal built-in client controls where available, genuine isolated server-handler tests, single-server multi-scenario batches, and deterministic test-only clocks for narrow timer unit tests; label simulated evidence and stop at unsupported client-only events. Existing authorized recordings can be reviewed faster in an independent open-source media player without modifying gameplay or storage. Native client acceptance, if ever authorized, needs a proven supported control, differential scenario matrix, an isolated save, successful return to baseline and thermal permission. No code or server changes, client execution, downloads, user PC, paid service or Colab usage occurred in this research. **New native observations: zero; newly run tests: zero.**

## 20:36 controlled source/serialization follow-up (TR/EN)
Existing stock GameSpeedScriptTest executed in cloud using already present upstream v7.3.0-16 binary + test fixtures: 31/31 passed, no native client or networked live game connection. Test includes 1x/2x preset representation, command parser with in-process recorded packets and input validation; not a test of actual gameplay timings, no client invocation or deployment. The source-based risk conclusion remains unchanged: 1x–2x native comparison is blocked until a supported/authorized client speed mechanism and safe thermal condition can be established. Do not treat these 31 tests as evidence of reliable movement, fighting, quest timers or safety. User is not required to play the complete story at normal speed; continue real isolated server tests and keep the optional diagnostic QA profile available for later.
