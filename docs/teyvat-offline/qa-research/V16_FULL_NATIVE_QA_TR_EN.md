# v16 combined native QA candidate — stone + escort (TR/EN)

## TR
Önceki temiz 164/164 ve ayrı cold escort 196/196 korunuyor. **Yalnız QA için deneysel birleşim, canlı kurulum yok.** 
- Önceki passif escort gözlem hunks (c3e42ac), cold retry (088a09e), PointArray/pending suite, quest entity guard (ff0e9fa), fence (cd4508b) ve taş callback+trace (01d2d54) source-level birleştirildi. SceneScriptManager restoreGroup tek çatışması iki davranış korunarak çözülür: önce passive trace, sonra exact cold marker consume; eski suite comparator, save guard, refresh path aynı. ScriptLib: PointArray değişikliği ve 3 passive wrapper çakışmasız. EntityGadget: mevcut worktop ve PointArray davranışı korunur, yalnız iki exact fence config'e önceki sınırlı Pyro/finite HP guard eklendi. Stone 7 source + 4 tests exact previous blobs. 
- Eski passive test absent challenge row'da önceki upstream NPE'yi bekliyordu; bu doğrulanmış ayrı challenge guard ile uyuşmadı (209/210, sadece o test kaldı). Eski test/dal silinmeden birleşimde beklenen gerçek kontrollü RET=1 ve no challenge assert edildi. Odaklı missing row baseline red/green testleri korunur. Bu test gevşetme değildir: yeni doğru davranışı exact doğrular.
- Source-level merged candidate escort panel **210/210**, trace opt-in (UID-match synthetic) **33/33**; 63 numeric trace rows, disabled0. Stone katmanı birleşik **224/224**.
- Tek 43-class overlay 271,445 bytes SHA256 `e36e339a09906c773268d9251659e57e2d9710270bf48567510101a2b8d1a1ae`. 13 beklenen override, manifest exact bytes + CRC. Pinned official v16 JAR + exact standalone overlay: **224/224** (49 containers 0 fail/skip/abort, 5239ms). Escort opt-in **33/33** 63 rows, rock coverage1/1 and scope3/3 independently enabled. No FPS or live play claim.
- Gerçek oyuncu kaydı/DB yazma ve giriş, görsel stone orbit/receiver, doğal 1101309/201309 ilerlemesi hâlâ doğrulanmadı. Önce ayrı kontrol edilmiş QA copy, 1×, gerçek starter option7, challenge/route, fence combat native death, relog and DB persistence; stone separate 1×. No force/skip/no fabricated quest flags. User PC/Colab/download not used. Normal save and previous candidates unchanged.

## EN
Source merge combines exact existing cold escort, passive observer, fence and rock candidates without overlay precedence accidentally undoing PointArray/worktop or pending comparator. One source conflict resolved by retaining both cold provenance marker and pre-restore trace; controlled absent challenge response expectation updated explicitly (old exception test retained in prior branch). Layered 224/224 and single artifact 224/224; enabled escort 33/33/63 rows, separate rock writer1/1 + scope3/3. 43 class-only entries with 13 known overrides, byte-exact and CRC. Experimental QA artifact only, no client/server install or natural gameplay claims. The source of the original native stone/fence/escort failure is not automatically proven by fixtures. Separate backup, private logs, 1× acceptance required.

### Evidence
- Source commit c76527d795b1d177cb5fa0b943bc0a39a97b48a6
- Manifest companion V16_FULL_NATIVE_QA_CLASS_MANIFEST.json.
- Layered final full log 65b4f42d1c0ef281930631169dbdfb22c036725fe0dbaabe177ccb39806cd000
- Layered initial fail 209/210 log f3c721610bcf0519e2380291d2f5d0ecac7acbe7484eff65d3e14ea728f660e0
- Packaged all log 7df2ef3d03da283b7ea6b2e5953a964e658fb1f50806e6de5cc9e32cea52f8df
- Packaged escort enabled a68ee969f732689fc5b9dfe94591670644e7d22c8959278aa328b80204e13a0f
- Packaged rock enabled coverage 0c4022119296a05c7a843f757bbf4520a07ddd3ef54acd6e1ec8f1b27a5ca1fd
- Packaged rock enabled scope dc39eacb8453a3dc42e4139ea9584a3221d9ddc9883f84ce6a572bdae4e35180
