# Region group provenance / Bölge olayının kaynak grubu

Exact QA6 base `361c830c75f71339a823f258c0b747e5b1f367ac`; production `e2bd29c4ae9dd4975ec097441c35dfe7e422a45a` and tests `c26bece63749299447ec700fb28104d0d565a67d`. **Server candidate only, not deployed; no client/game asset download, private save or live server.**

## Türkçe
7.3 sunucusunda RegionMembershipTick gerçek bölgenin grup, config, entity kimliğini olayla birlikte geçiriyor. Ancak SceneScriptManager ENTER/LEAVE_REGION seçiminde diğer olayların grup filtresi eksikti. İki farklı grubun aynı config ID'yi kullanması halinde yanlış Lua eylemi çalışabiliyordu; Player.onEnterRegion/onLeaveRegion yönlendirmesi de yalnız config ID'ye bakıp ilk bulunan bölgeyi seçiyordu. Player.onEnterRegion gerçek koşul kuyruğunda grup+config kullandığından yanlış kaynak ilerleme açısından önemlidir.

Deneysel testte iki bağımsız sentetik Lua grubu, aynı yerel config2033, farklı konumlar; yalnız B bölgesinde duran sentetik hedef. Gerçek RegionMembershipTick gerçekten tek olayı üretti, gerçek SceneScriptManager ve Lua motoru eylemleri çalıştırdı. Önce A ve B eylemleri birer kez, oyuncu callback sınırına yanlış A iki kez ulaştı. Sonra sadece B eylemi ve B callback'i bir defa. Yedi ek kontrol doğrudan aynı olay sözleşmesi ile enter/leave, yanlış source entity, kaldırılmış entity, grup0 tekil/eski broadcast, grup0 belirsiz broadcast ve farklı source tipi. Lua sayaçları bağımsız closure upvalue; sentetik oyuncu callback sınırında kayıt alır, gerçek görev bitirme yapılmaz.

Düzeltme yalnız iki bölge yolu: nonzero group için Lua seçimi aynı group; callback mevcut exact source entity+group+config; source entity verilmezse yalnız tek anlamlı fallback. Grup0 yayın Lua davranışı korunur, belirsiz callback verilmez. Daha önce kuyruklanmış Lua olayının kendi eylemi kaynak region silinmiş olsa da mevcut semantiği korur; yanlış callback gönderilmez. Tüm oyunculara mevcut callback davranışı ve tetikleyici invocation sayaçları değişmedi. Bu rapor Sumeru ya da Inazuma'daki belirli gerçek çarpışmanın kanıtı değildir. Önceki Sumeru2033/2035 native region olayları bu mekanizmanın gerçekten kullanıldığını göstermişti; sentetik iki grup bu bölgedeki gerçek authored grup değildir. Gold stone / escort özel kullanıcı hatası hâlâ ayrı native test bekler.

## English
RegionMembershipTick emits the real group/config/source entity. The prior ENTER/LEAVE_REGION filter omitted the group test unlike other event types, and the player callback independently selected the first same-config region. In an isolated test two synthetic Lua groups used local config2033 at separate positions and a synthetic entity only entered B. The actual spatial membership method dispatched one event to the actual script manager and Lua engine; before, both scripts fired and the callback boundary received group A twice; after, only B once. Other tests exercise both enter and leave, wrong or removed source IDs, legacy group0 broadcast, unique/ambiguous fallback and source type filtering. No authored game scripts or real native collision are claimed.

For nonzero group, trigger selection now observes exact group. Callback matches exact still-registered source region entity and config/group; legacy no-source resolves only a unique match. Group0 broadcast retains Lua semantics and refuses ambiguous player credit. No changes to callback audience, invocation counters, quest completion, entity loading, or other event types. This does not establish any specific native puzzle is fixed. The historical Sumeru region trigger fixture demonstrates the pipeline is relevant, not that the two synthetic groups exist in the game. Gold stone and escort reproduction remain native acceptance items.

## Matched actual results / Gerçek karşılaştırmalı ölçüm

| Panel | Baseline | Candidate |
|---|---:|---:|
| Focused JUnit | 2/8 | 8/8 |
| Exact QA6 full selectors plus eight tests | 988/994 | 994/994 |

0 skipped/aborted; full engine 9.630 s baseline, 9.793 s candidate. Initial fixture issues (shared Lua names, missing test-world entity lookup, legacy test-world ID shift) were corrected identically in both versions before measuring; real server source was not changed for fixture setup. JUnit class `emu.grasscutter.scripts.RegionGroupProvenanceTest`. Java21 exact QA6 reproducible jar, official server and Lombok original package layout/config; copied repository default test fixture only. No Gradle full suite or native client, Mongo, actual authored collision verification.

Source SHA256 `4e7cae5d95f6ca09ccb0ced3ddeafde8072e814f748ddd0cb24c141bbb2eeb78`, test `c9c3e84bef43433d469a13208de2a6fdcefd16d9f76672576c0e2f82176c250b`, compiled SceneScriptManager `40a5669cb9cae3b1c91f501f1bc29bb88f57063f81a2dc99943281827fbbd345`. Scope of integration is the three localized hunks in realCallEvent, callTrigger and the new private helpers only; preserve independent refreshGroupMonster changes on a later base.
