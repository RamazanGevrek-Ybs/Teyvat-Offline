# Liyue Chapter I — clear-group blockers (TR / EN)

Scope: source audit at `9d73fd3db8876c07c895ce7c9dc40df6991122f9`; metadata counts/IDs supplied by the separate isolated fixture operator. No game resources copied, no production patch, no gameplay claim. Story discovery is simulated, not evidence of native activation or client completion.

## Türkçe

Keşif sonuçları: 1101 = 74 doğal simülasyon + 1 zorlanmış; 1102 = 87+1; 1103 = 55+3. Beş hedefin tümü CLEAR_GROUP_MONSTER. Bu kayıtlar bağımsız gerçek oyun başarısı değildir.

| Hedef | Sahne/grup | Verilen metadata | Sonraki güvenli test |
|---|---|---|---|
|100314|3/133104424|Başlangıç suite1; canavar sayısı [0,1,0]; önceki görev ve hedef başlangıç exec yok; bitiş suite3.|İlk metadata eksikti; sonradan merged native beginExec suite2 ve gerçek tek ölümle PASS doğrulandı (aşağıdaki güncelleme).|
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

1. **100314:** initial metadata omitted merged native beginExec; restored source and actual single-death fixture subsequently verified activation (see update below).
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

Report real server fixture, source-only and actual client outcomes separately. No server or client run performed by this audit agent; no actual-client success or new confirmed defect claimed. No code edits, client downloads, assets or save data included.

## Updated verified server evidence / Güncel doğrulanmış sunucu kanıtı

Correction to the initial 100314 audit above: the initial local metadata extract omitted merged restored actions. The pinned source resource `src/main/resources/quests/restored_execs_6_5.json:32` supplies native beginExec `QUEST_EXEC_REFRESH_GROUP_SUITE` for group 133104424 suite2 (and two other groups). The independent authorized fixture operator observed the **merged** runtime quest activate suite2 with exactly one live config424001 without manual suite switch, then a real Scene.killEntity completed the objective. **100314 activation is no longer blocked at server fixture level.** Source JSON and actual runtime behavior agree. No natural traversal/client claim.

Independent fixture operator also reports positive 101103 (eight native kills), 102109 (one native kill), 102102 (five native kills and suite4 reset) and 102205 (retry through different predecessor with simulated talk, restored all three). These are server-layer reports, not natural client verification; no new run by this audit agent.

### Pending suite transition audit / Bekleyen suite geçişi

100314 finish requests suite3, with previous suite2 ban_refresh=true and requested suite3 ban_refresh=false. Independent fixture observed active2 after 10 seconds. This is now concrete evidence of **first request deferred**, but by itself not evidence the delay is a bug: the source explicitly implements a delay ("waiting one more refresh"), and the game script may rely on it. Do not force the first transition or auto-promote every pending suite.

- `SceneScriptManager.refreshGroup:381–399`: first request stores targetSuiteId=requested and returns zero. Second same request tests *previous active suite* vs target rather than requested vs target, thus may keep delaying forever even when valid repeated request arrives. Confirm exact native repeat before and after any narrow change.
- `SceneGroupInstance:20`: targetSuiteId is persisted (non-transient field); unlike luaGroup, it survives a normal group instance save. `setCached:66–68` saves when registered/unregistered; `SceneScriptManager.unregisterGroup:921–929` sets cached=true, but does not apply pending suite. `SceneScriptManager.restoreGroup:294–311` with overrideSuite=0 restores the saved active suite directly, without consuming targetSuiteId. Thus ordinary unload/reload alone is not a proven eventual-application mechanism.
- Legitimate replay **does exist**: `HandlerEnterSceneDoneReq` reads `QuestManager.getSceneGroupSuite`, then `Scene.loadGroupForQuest` calls `refreshGroup(instance,savedSuite,false)` at lines 1797–1813. `QuestManager:1366–1375` excludes finished parent quests, so replay only exists while parent remains nonfinished and saved override retained. The current wrapper stores the requested positive override even when lower refresh returns delayed zero; it also broadcasts suite0 on the first wrapper call (separate ACK concern, not changed here).
- `GameQuest.finish:343` dispatches finish actions once via normal finish flow. `ScriptLib.RefreshGroup:1531–1559` allows native scripts to request another refresh, but no actual authored second Lua request for this group has been verified by this audit. No timed automatic pending processing found in inspected refresh/restore/unload paths. The independent fixture should capture explicit repeat or actual scene reentry and distinguish persisted requested override from applied active suite.

Türkçe: İlk denemede 100314 için eksik aktivasyon bilgisi vardı. Yukarıdaki kaynak dosyası, native başlangıç suite2 çağrısını doğruladı; ayrı izole sunucu deneyi suite2'de gerçek tek canavarı öldürerek görevi tamamladı. Aktivasyon artık sunucu seviyesinde engel değil. Bitiş suite3 ilk çağrıda beklemeye alınıyor; 10 saniye sonra active2 gözlemi mevcut tasarımın ilk gecikmesini kanıtlar, bunun tek başına hata olduğunu değil. Aynı native isteğin ikinci çağrısında eski suite ile hedef suite karşılaştırması yanlış olabilir. Scene girişinde bitmemiş parent override'ları gerçek çağrı yoluyla tekrar oynatılır; sıradan group unload/reload ise yalnızca eski aktif suite'i geri yükleyebilir. Bu nedenle iki aşamalı mekanizmayı koruyan en küçük karşılaştırma düzeltmesi ancak gerçek tekrar kırmızı/yeşil sonucu varsa değerlendirilmelidir. İlk çağrının hemen uygulanması veya gerçek oyun tamamlanması iddia edilmez.
