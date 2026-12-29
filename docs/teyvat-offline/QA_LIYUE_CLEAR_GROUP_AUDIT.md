# Liyue Chapter I — clear-group blockers (TR / EN)

Scope: source audit at `9d73fd3db8876c07c895ce7c9dc40df6991122f9`; metadata counts/IDs supplied by the separate isolated fixture operator. No game resources copied, no production patch, no gameplay claim. Story discovery is simulated, not evidence of native activation or client completion.

## Türkçe

Keşif sonuçları: 1101 = 74 doğal simülasyon + 1 zorlanmış; 1102 = 87+1; 1103 = 55+3. Beş hedefin tümü CLEAR_GROUP_MONSTER. Bu kayıtlar bağımsız gerçek oyun başarısı değildir.

| Hedef | Sahne/grup | Verilen metadata | Sonraki güvenli test |
|---|---|---|---|
|100314|3/133104424|Başlangıç suite1; canavar sayısı [0,1,0]; önceki görev ve hedef başlangıç exec yok; bitiş suite3.|BLOCKED_ACTIVATION_EVIDENCE: Normal grup kayıt/görünürlük ve gerçek Lua bölge/gadget/load tetikleyicisini bul. Suite2'yi elle açma. Native tetikten önce 0 canlı olması beklenebilir.|
|101103|3/133001092|Başlangıç suite1; [8,5]; önceki/başlangıç/bitiş exec yok.|Normal yakınlık veya doğrulanmış dynamic registration yoluyla yükle. Aktif suite, sekiz eşsiz canlı config ve gerçek ölüm/son dalga ölç. Direkt getGroupById yalnız alt düzey savaş testi; doğal ulaşım kanıtı değil.|
|102109|3/133107923|Başlangıç exec suite2, bitiş suite1; [0,1].|Gerçek GameQuest.start→beginExec→suite2→1 gerçek ölüm→finish→suite1. Başlangıç suite1 boşluğu PASS değil.|
|102102|3/133107922|Başlangıç suite2, bitiş suite4; [0,5,5,0], Lua tetikleri.|Başlangıç eylemi ardından beş config; dalga geçişini Lua gerçek sonucundan gözle, tüm hedeflerden önce tamamlanmamalı. Suite3 oluşumu ve bitiş suite4 ayrı ölç.|
|102205|3/133104626|Başlangıç2, bitiş1, fail action suite1 + rollback102204; [0,3].|Native üç ölüm, ayrıca ilk ölüm ardından gerçek fail→önceki adımın rollback'i→normal kabul→suite2 tekrar. Sıradan relog veya yeniden yüklemede öldürülen config gereksiz canlanmamalı. Fail eylemi 39703'ten farklı: farklı suite ve farklı quest rollback. Önceki dar yama kapsamını otomatik genişletme.|

### Kaynak mekanizmaları

- `ContentClearGroupMonster.java:20–39`: eşleşen pozitif grup olayını zorunlu kılar. 102102, 102109, 102205 için zaten özel üretim koruması var: sahne3, instance mevcut ve activeSuiteId>=2. Bu koruma kaldırılmamalı ve boş suite1 sahte PASS olmamalı. Bu koruma 100314 ve 101103 için geçerli değil; diğer bütün gruplara körlemesine genellenmemeli.
- `SceneScriptManager.java:1862–1875`: grup yüklenmemişse false; yüklüyse bütün authored monster configlerinin canlılık kontrolü; hiç canlı entity yoksa true. Boş/suppressed/henüz spawn olmamış suite ile gerçek son ölüm ayrımı bu predicate tek başına kuramaz. Kontrollü yanlış grup/erken dalga kontrolü, gerçek ölüm yolu ve bağımsız terminal oracle gerekli.
- `Scene.java:1289–1341,1398–1410,1546–1593`: normal non-dynamic gruplar oyuncu koordinatından grid görünürlüğüyle, dynamic gruplar ayrı kayıt yoluyla yüklenir. Group scripts ve suite restore, region/trigger kaydı, GROUP_LOAD Lua çağrısı ayrı adımlardır. Sadece `getGroupById` çağrısıyla görünürlük/kayıt deneyini atlama.
- `SceneScriptManager.java:986–1056`: authored suite monster filtresi mevcut entity, ban_refresh+dead marker ve quest area kontrollerinden geçer; ScriptLib AddExtraGroupSuite quest-area bypass'ı farklı bir native davranıştır. `QuestAreaMonsterFilter.java:65–100,149–157`: unfinished fakat guide marker olmayan objective kendi grubu olarak toplanmayabilir; başka guided quest merkezi yakınında non-dynamic grup suppression ihtimali var. Bu yalnız hipotez: gerçek gruplarda dynamic flag, guide, scene.players üyeliği ve debug logu kaydet. Üretim filtresini kapatma veya doğrudan spawn etme.
- `SceneScriptManager.java:381–399`: ban_refresh -> normal suite geçişi önce pending hedefi kaydeder; mevcut kontrol önceki suite ile pending hedefi karşılaştırdığı için iki ardışık aynı istek bile gecikebilir. Daha önceki suite-ack audit bunu ayrı hipotez olarak raporladı; bu hedeflerde ban_refresh değerleri ve gerçek tekrar deneyi olmadan hata sayılamaz.
- `ExecRefreshGroupSuite.java`: initialization callback deferred action ve group visibility pin ile native suite çağırır; return true deferred receipt her zaman applied anlamına gelmez. Quest queue, Lua executor ve scene scheduler ayrı olduğundan yalnız quest flush yeterli değildir.
- Upstream `docs/story.md` L22–24 Chapter I Acts I–III için finished bildiriyor. Bu upstream kapsam iddiasıdır; yerel keşif zorlanmış hedeflerini gerçek kusur saymak ya da bütün hikâyeyi bitmiş ilan etmek için kanıt değildir.

### Ortak ölçüm

Her hedef için kaynak çağrı (native action/event), scene/group identity, dynamic flag, actual suite/targetSuite, authored ve canlı config set/sayısı, dead markers, Lua settle/tide/region, gerçek quest state ve persistence readback ayrı log. Yanlış grup, kısmi ölüm, vacío başlangıç, native spawn ve son gerçek ölüm kontrolü; çok dalgalı olayda final bağımsız oracle. Fixture içinde koordinat kullanımı yalnız açıkça test yerleştirmesi olarak etiketlenir; doğal hareket veya gerçek oyun yürüyüşü değildir. Üretim testinde matching clear event enjeksiyonu, suite tahmini, zorlanmış bitiş kullanılmaz.

## English

The discovery walk found five forced clear-group steps across Chapter I. These are discovery limitations until native server mechanisms reproduce a defect. The preceding table describes evidence supplied by the separate authorized fixture operator, not copied game assets.

1. **100314:** empty initial suite, no verified predecessor or begin exec. Classify as BLOCKED_ACTIVATION_EVIDENCE until a real region/gadget/group-load/registration path activates its battle. Do not choose suite2 from its population count. Terminal suite3 is not activation evidence.
2. **101103:** initial suite metadata describes eight monsters. Test normal visibility/dynamic registration and genuine deaths with unique config identities. Forcing group load only tests a smaller domain layer, not ordinary traversal.
3. **102109:** native begin suite2, one actual monster death, then native finish suite1. Check cold load, empty-default guard and unrelated group.
4. **102102:** native begin suite2, five initial monsters, real Lua-controlled sequence, terminal suite4. Check live/partial/wave transitions and require an independent authored terminal signal rather than an empty instance. Do not assume the five monsters in suite3 must be spawned simply from its count.
5. **102205:** begin2, finish1; failure refreshes suite1 and rolls back different quest102204. Test native retry through predecessor acceptance and compare ordinary reload. The 39703 same-quest/same-suite retry fix is not automatically applicable.

Source details:
- Existing `ContentClearGroupMonster.java:20–39` guards these three 102xx targets with scene3 and activeSuite>=2, in addition to event group match. Preserve that guard.
- `SceneScriptManager.java:1862–1875` does not establish native activation or final wave merely by returning true for no live authored entity.
- `Scene.java:1289–1341,1398–1410,1546–1593` separates proximity, dynamic registration, group restore, and group-load hooks. Group access alone does not demonstrate natural activation.
- `SceneScriptManager.java:986–1056` can suppress monsters through duplicate/dead/quest-area filters; explicit extra suite bypasses the quest-area filter. `QuestAreaMonsterFilter.java:65–100,149–157` collects guided active objectives; a hidden non-dynamic objective may be suppressed by another guided center. This remains a hypothesis; log group flags, guides, actual scene player membership and suppression evidence before changing production behavior.
- `SceneScriptManager.java:381–399` pending ban_refresh transition check is a separate possible mechanism defect. Test exact authored flags and repeated native request before deciding.
- `ExecRefreshGroupSuite.java` deferred receipt is not application; await actual bounded Lua/scheduler settlement as well as quest event queue. Upstream completion claims in docs/story.md are distinct from local verification.

Report real server fixture, source-only and actual client outcomes separately. No server or client run performed by this audit agent; no new gameplay success or confirmed defect claimed. No code edits, client downloads, assets or save data included.
