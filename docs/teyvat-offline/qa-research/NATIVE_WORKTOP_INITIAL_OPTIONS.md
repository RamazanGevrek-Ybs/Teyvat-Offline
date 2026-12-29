# Native worktop initial options / Lua kaynaklı başlangıç etkileşim seçenekleri

2026-12-29 · Stage5d baseline `92a91d7` · production candidate `f58f3766e7628772cae2677be7aa7eab4dd03049`. Separate branch; source changes only in this cloud assignment. No assets, personal computer, live save, paid service or main touched. Actual isolated server evidence supplied by parent, not rerun in cloud.

## Türkçe

**Gerçek hata:** Parent actual socket-free Scene.checkGroups testi, Natlan seeded 500106 aşamasında yetkili Lua group220227001 config1028, type Worktop, authored `worktop_config = { init_options = {1194} }` yükledi. EntityGadget gerçekten vardı fakat GadgetWorktop canlı option set'i 1194 içermiyordu: actual test 0/1. ScriptLoader gerçek LuaSerializer kullanıyordu. SceneGadget kaynak modeli worktop_config alanı içermiyordu; SceneScriptManager.createGadget metaGadget'ı buildContent öncesi bağlıyor, GadgetWorktop constructor'ı boş set bırakıyordu. Ulaşılabilir option eksikliği server kaynak düzeyinde doğrulandı.

**Kaynak kapsamı:** Parent yetkili local metadata taraması 509 literal worktop_config init_options occurrence, 502 positive nonempty, 344 group files / 71 scene directories, 119 distinct positive option ID; 7 malformed/non-simple skipped. Bu sayılar kapsamdır, 502 doğrulanmış quest bug değildir. Yalnız actual evaluated Lua table'daki dense positive integer liste kabul edilir. Statik kaynak taramasında yorum/ifade değerlendirmesiyle bilinmeyen 7 pattern baştan doğru varsayılmaz; runtime gerçekten pozitif integer array verirse kabul, aksi halde fail closed.

**Düzeltme:**
1. SceneGadget.WorktopConfig public nested, public Lombok setter, List<Integer> init_options. Reflection tabanlı LuaSerializer bu alanı okuyabilir.
2. LuaSerializer yalnız bu nested field için strict raw list doğrulaması: dense integer keys 1..N, gerçek sayısal tip, kayıpsız positive integer (no 0, negatives, fractional, strings, nested/list/map coercion); yanlış tek eleman varsa tüm malformed liste reddedilir. Generic Lua list/boolean davranışı değişmez. Bu gerçek Lua değeri kontrolüdür, kaynak metnin literal olup olmadığını yeniden yorumlamaz.
3. EntityGadget.takeInitialWorktopOptions, gerçek Worktop/SealGadget tipinde per-entity synchronized tek tüketim. List<?> doğrular, authored metadata mutasyonu yok. GadgetWorktop constructor canlı sete initial values ekler; null gadget boş davranışı korunur. Dynamic addWorktopOptions (0 dahil mevcut davranış), del, clear, concurrency, operation handler ve packet builder değişmez. Tekrar buildContent veya explicit content replacement aynı entity'de silinen seçenekleri kendiliğinden geri getirmez. Yeni spawn kendi initial options'ını alır.
4. Normal SceneScriptManager.createGadget zaten metadata'yı first build öncesi atar; group suite veya quest state, source Lua event, task completion, actual handle selection veya save schema değiştirilmedi.

### Ölçülmüş sonuçlar

Parent gerçek aynı authorized Natlan fixture production f58f376 compile ve exact hash:
- Authored option mevcut mu: baseline **0/1**, candidate **1/1**.
- 500106, 500107, 500108: üçünde gerçek mevcut option1194 seçildi (HandlerSelectWorktopOptionReq gerçek handler), progress=1 / FINISHED.
- 3 wrong-unavailable-option control: advance yok. Manuel group refresh veya option addition yok.
- Actual focused JUnit **13/13**: 5 yeni metadata/content/protocol/rebuild test + 8 önceki parser boolean ve concurrent worktop test. Bu parent'ın gerçek Java ölçümüdür.
- 4 missing suite refresh warnings kalıyor: 220227002/2, 220227014/3, 220227030/2, 220227003/2. Kaynakta bulunmayan suite uydurulmadı. Fixture seeded/specific mechanic; doğal Natlan main quest tam traversal veya native game client kabulü değil.

### Save/reload sınırı

SceneGroupInstance group_instances DB kaydında cachedGadgetStates ve scriptDestroyedGadgets/scriptCreatedGadgets gibi state/presence bilgileri tutar. Scene.saveGroups bu group instance'ları kaydeder. Mevcut GadgetWorktop canlı option set'i ve ScriptLib DelWorktopOption / DelWorktopOptionByGroupId değişikliklerinin ayrı option-set persistence mekanizması bu kaynak yollarında bulunmadı. Yeni entity spawn authored defaults'u başlatacaktır: aynı entity'de kaldırılan seçenek dönmez fakat group unload/reload sonrası gerçekten yeni entity oluşursa, Lua scripts/state tekrar seçenekleri silebilir; bunu varsayım olarak doğrulanmış sayamayız. Bu patch save format veya group lifecycle değiştirmez. Mongo reload, relog, quest rollback ve persisted Lua deletion edge-case için ayrı gerçek test gereklidir. Eski user save hiç kullanılmadı.

## English

The parent's actual socket-free Scene.checkGroups test loaded an authored Natlan worktop gadget (group220227001/config1028), whose source initial options contain 1194, but its live option set did not expose it. The real LuaSerializer had no corresponding SceneGadget field, and GadgetWorktop constructed an empty set. The patch adds the nested field, scopes strict raw dense positive integer list validation only to that field, and consumes the authored options once per live entity at initial Worktop/SealGadget content construction. Malformed values/tables fail closed; no coercion or invented options. Other serializer lists, dynamic Lua adds/removals, null worktops, protocol snapshots and concurrency behavior retain existing semantics. Rebuild/replacement of the same entity cannot resurrect deleted defaults; a genuinely new entity gets fresh authored defaults.

Actual parent evidence against exact f58f376: compiled, native option availability 0/1→1/1; real handlers completed seeded/test-specific 500106/500107/500108 through actual option1194, three unavailable-option controls did not advance, no manual group refresh or option injection. Focused 13/13 JUnit (five new plus eight existing). Four missing suite refresh warnings remain; no substitute suites, full/natural Natlan traversal or real client acceptance claimed. Resource scope 502 positive nonempty literal occurrences across 344 group files/71 scene directories, 119 distinct IDs (509 total, seven non-simple/malformed skipped) is not a count of verified broken quests.

Same-entity deletions are preserved. A true unload/reload spawns a new entity; current group persistence stores state/created/destroyed info, not a proven durable live WorktopOption set in audited paths. Mongo reload/relog/rollback tests remain required, and no save schema or runtime save was changed.

## Pinned source references

- [SceneGadget](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/92a91d7/src/main/java/emu/grasscutter/scripts/data/SceneGadget.java)
- [LuaSerializer](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/92a91d7/src/main/java/emu/grasscutter/scripts/serializer/LuaSerializer.java)
- [SceneScriptManager](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/92a91d7/src/main/java/emu/grasscutter/scripts/SceneScriptManager.java#L1586-L1640)
- [EntityGadget](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/92a91d7/src/main/java/emu/grasscutter/game/entity/EntityGadget.java)
- [GadgetWorktop](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/92a91d7/src/main/java/emu/grasscutter/game/entity/gadget/GadgetWorktop.java)
- [SceneGroupInstance](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/92a91d7/src/main/java/emu/grasscutter/game/world/SceneGroupInstance.java)
- [ScriptLib](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/92a91d7/src/main/java/emu/grasscutter/scripts/ScriptLib.java)
