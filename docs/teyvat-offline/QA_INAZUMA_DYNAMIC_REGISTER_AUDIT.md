# Inazuma clear-group native action audit (TR / EN)

Base: stage5b `b1fe479`. Candidate branch `experiment/qa-dynamic-register-zero-flag-20261229`. Source and restored-action metadata only, no raw client/game resources copied, no personal save touched. No actual client completion claimed.

## Türkçe

Keşif: 1201 39 doğal; 1202 71 doğal + 1 forced; 1203 33 doğal + 2 forced; 1204 80 doğal, belirtilen birleşimlerde waiting yok. Bunlar simüle keşif kayıtlarıdır.

| Hedef | Native birleşmiş exec/verilen fixture metadata | Deney |
|---|---|---|
| 200502 | scene3/group133221001 suite2 begin, suite1 finish; [0,3], üç authored config, ban_refresh true | Cold instance native begin; gerçek üç ölüm, yanlış grup ve kısmi kontroller; bağımsız terminal suite/finish, persistence; pending geçiş varsa sonuca karıştırma. |
| 200911 | scene3/group133212147 suite2 begin, [0,5]; bitiş exec yok | Cold begin → beş eşsiz canlı config → gerçek ölümler; tamamlamanın son gerçek ölüm dışında oluşmadığını doğrula; yeniden girişte ban_refresh/dead marker davranışı. |
| 200922 | REGISTER_DYNAMIC_GROUP_ONLY ["133212145","0"]; suite1 iki authored monster, suite2 empty, ban true | **Doğrulanmış kaynak uyuşmazlığı ve gerçek baseline:** eski parser kesin reddediyor. Ayrı izole operatör gerçek begin/flush + 10s: grup yüklenmedi, 0 canlı, quest aktif, JUnit0/1. Adayda normal execute→loadDynamicGroup→suite1 gerçek canavarlar→kısmi ve son ölüm; native trigger sonucunu, kayıt ve scene replay'i gözlemle. |

Kaynak dosyasında `src/main/resources/quests/restored_execs_6_5.json` satırlar 108/116/119 verilen native eylemleri içeriyor. Kaynak JSON'u doğrudan parse ettiğimde REGISTER_DYNAMIC_GROUP_ONLY için **719 eylem, 560 ayrı subquest, tümü iki argüman ve ikinci tam "0", iki eylem çoklu virgüllü grup listesi** ölçtüm. Ayrı fixture operatöründe 200922 gerçek QuestData birleşiminde aynı eylem doğrulandı. Yani bu yalnız bir test cümlesi değil, genel veri grameri uyumsuzluğudur.

### Küçük değişiklik

`ExecRegisterDynamicGroupOnly.parseGroupIds` eski sürüm sadece tek argümana izin veriyor. Aday tek argümanı koruyor, iki argümanda yalnız literal "0" kabul ediyor; null, fazladan argüman, doğrulanmamış nonzero/boş/whitespace flag reddedilir. Pozitif int, duplicate çıkarma, bozuk listenin tamamını reddetme davranışı değişmez. "0" flag'in diğer protokol anlamı tahmin edilmedi. Yalnızca parser değişti; kayıt, save, scene ve quest logic aynı.

`ExecRegisterDynamicGroupOnly.execute` owner'ın mevcut scene/host kimliğini kontrol eder, script manager init hazırsa doğrudan, değilse mevcut scene ve quest-state koşullu deferred callback ile çalışır. Deferred receipt gerçek yükleme değildir. `registerGroups` gerçek `Scene.loadDynamicGroup` initialSuite sonucunu `GameMainQuest.rememberRegisteredGroup` ile kayıt altına alır ve değiştiyse parent.save() çağırır. `Scene.loadDynamicGroup` getGroupById/onLoadGroup ve replacement-aware register yollarını kullanır. Bu yolların çalışması parser PASS ile otomatik kanıtlanmış değildir.

Kontrol: gerçek scene/player üyeliği, group dynamic flag, native group registration, instance.activeSuite, unique canlı config, dead marker, trigger registration ve gerçek ölüm sonrasındaki quest state kaydedilir. Direkt getGroupById, suite elle atama veya matching clear injection başarı sayılmaz. Parent override persistence ve actual Scene.loadGroupForQuest replay ayrı test edilir; normal unload sonrası ban_refresh canavarları yeniden yaratılmamalıdır. Gerçek istemci testi henüz yok.

### Ölçülen test

Cloud gerçek OpenJDK 21.0.13.1: exact baseline/candidate parseGroupIds metotlarını küçük tek Java sınıfında derleyip 39 assertion çalıştırdım. Baseline 37/39, candidate 39/39; iki baseline fail beklenen optional zero ve comma-list optional zero. Bütün negatif/legacy kontroller aynı. Exit0. Bu kaynak metodu izolasyon testidir; bütün Java server JUnit değildir. Actual JUnit source `src/test/java/emu/grasscutter/game/quest/exec/RegisterDynamicGroupZeroFlagContractTest.java`; selector `--tests '*RegisterDynamicGroupZeroFlagContractTest'`. Tam server/fixture suite ayrı operatörde çalıştırılacaktır.

## English

The discovery join reports three forced clear-group steps in Inazuma. For 200502 and 200911, exercise the native merged begin action, authored group activation, actual partial/last deaths and proper persistence. Do not treat empty initial suites or explicit synthetic group-clear events as success. 200502 finish suite1 and 200911 absence of finish action are separate conditions.

**200922 source defect:** `ExecRegisterDynamicGroupOnly.parseGroupIds` rejects all argument counts except one. The authored restored action has two arguments, group list and literal "0"; the independent isolated production fixture confirmed actual merged QuestData and reproduced unloaded group / zero live monsters / quest still active after native begin and 10 seconds (JUnit0/1, 24.487s as reported). Parsing the pinned restored source resource independently yields 719 occurrences over 560 subquests, every one exactly two parameters with the second literal "0"; two first arguments are comma lists.

The candidate accepts an optional second literal zero only. Existing one-argument grammar, positive IDs, deduplication and fail-closed malformed-list behavior remain unchanged. Unknown flags, extra args and malformed IDs are still rejected. This is a general action parser fix; no quest-specific data or forced completion.

A full native server regression should confirm the owner is in the intended loaded scene, actual dynamic registration and replacement handling, actual initial suite and live config set, partial/last deaths with real Lua settlement, exact quest state, saved registration and scene-entry replay. Parser success alone cannot establish any of these. A fixture that manually loads the group or switches suite would bypass the original failing mechanism. No natural travel or client pass is claimed.

Exact source-extracted Java test: 37/39 baseline → 39/39 candidate, OpenJDK21.0.13.1, exit0. Native JUnit contract source included; full repository JUnit and actual 200922 candidate fixture were not run by this audit agent. No user PC, paid service, client download, raw asset or save used.

## Final native server follow-up / Nihai native sunucu doğrulaması

Independent main fixture operator compiled the exact production and test Git blobs. Actual full-source parser JUnit 3/4 → 4/4; native Stage5b 200922 fixture 0/1 → 1/1, two real spawned enemies, first death partial, final death FINISHED. Root fixture source commit `62e1ef6`, actual report commit `4c5005d` (same experiment branch). These are native server results, not natural client/GUI/persistence certification.

Ayrı ana fixture operatörü birebir Git bloblarını derledi. Gerçek parser JUnit 3/4→4/4; native 200922 fixture 0/1→1/1; iki gerçek spawn, ilk ölümde kısmi, son ölümde FINISHED. Gerçek istemci/GUI veya persistence sonucu değildir.
