# Pristine v16 cold group monster refresh / Orijinal v16 yüklenmemiş savaş grubu yenileme portu

## TR
Pristine taban `277606a80aa9816413410ce2c2fc96864e98065c`, production `684c978c4272567d851c7c72e1e5e10520dfe78f`. Tek dosya `ExecRefreshGroupMonster.java`, original blob `10442a4bbfc7a4bf1a85dad3c46cbe068572ce86`, aday `f72e0b3e28e21874e328a5ded73899e1ab1bbf91` (eski minimal Stage5 exact). Gerçek diff: tek method, valid group id/owner/scene/script guard; mevcut instance yoksa script init, authored lookup ve instance tekrar kontrol; ardından orijinal refresh. Shared boss refresh, quest completion, packet, rewards, save ve diğer v16 işlemleri değiştirilmedi.

Önceki [Stage5 gerçek fixture raporu](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/experiment/story-cold-group-refresh-20261229/docs/teyvat-offline/qa-research/STORY_COLD_GROUP_REFRESH_REAL_JUNIT.md) eski sürümde 38801/38802 kaynak bağlamında gerçek üç monster spawn/death, ilk ikisi unfinished ve sonuncu FINISHED, 0/1→1/1 kanıtlamıştı. O eski scope; yeni pristine v16 üzerinde resource gerektiren aynı fixture boot edilmedi, kaynak/asset indirilmedi.

### Actual pristine red/green
Verified official v16 release JAR SHA256 `63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5`, mevcut Java21 compiler ve JUnit; actual one-file overlay compile 1 class exit0. Yeni test `ColdGroupRefreshDispatchTest.java` blob `c77ff5077ade9deee5b37aec8520def4d39bb114`. Gerçek `ExecRefreshGroupMonster.execute` + gerçek `SceneScriptManager.refreshGroupMonster` çalıştırıldı. Resource-free fixture loader boundary'si açıkça kontrollü double: synthetic empty monster metadata, mocked loader materializes SceneGroupInstance, and collection boundary accepts only empty entity list. **Gerçek resource loading veya monster spawn değildir; quest completion hiç tetiklenmedi.** Cold lookup ve dispatch sırasını kanıtlayan sınır testi, önceki gerçek resource testinin yerine geçmez.

| Cross-version test | Pristine | Aday |
|---|---|---|
| cold authored group loads before refresh | FAIL: real refresh false | PASS |
| warm group keeps existing refresh | PASS | PASS |
| repeat warm refresh does not reload | PASS | PASS |
| missing authored group no refresh | FAIL: direct refresh call, no lookup | PASS |
| uninitialized cold group no lookup/refresh | FAIL: direct refresh call | PASS |
| metadata without instance no refresh | FAIL: direct refresh call | PASS |
| malformed args fail-closed no dispatch | FAIL: bad NumberFormatException | PASS |
| 3 existing NativeQuestContinuation fixture controls | 3/3 | 3/3 |

**Baseline5/10 (target2/7), candidate10/10 (target7/7)**; expanded candidate55/55 PASS, fail/skip/abort0, 15 containers, 1.922s engine. 45 pristine reference incl 35 Theater retained. Missing/metadata/ready baseline already returns false but dispatch path controls failed; don't count these as distinct gameplay bugs. Cold failure itself actual direct handler and refresh result false.

Log hash baseline `4855735389412051d6da9bbda8ac42c0115f6e187890b8c52b2775b05a64fa96`, expanded `1ea99e9555899a1bb884fb9941ed05485d6f33932012c050079cf4a5b0b5e19a`, production compile empty exit0 `e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855`.

Kalan: real v16 authored group load/actual monster spawn and deaths, repeat IDs, native client, actual save/reload. No full build/deployment. No user PC, internet, Colab, paid services, game data, live account or DB. Separate branch and empty test runtime only.

## EN
One exact earlier quest-refresh method ported onto pristine v16, no shared boss or quest completion logic changed. Original native-resource Stage5 fixture is separately linked; not rerun. New resource-free test exercises the genuine handler and genuine refresh method, with an explicitly synthetic empty-group loader and collection boundary. It verifies dispatch and failure guards, not actual monster spawning/combat. Baseline 5/10, candidate 10/10, including three existing continuation controls; expanded 55/55 with pristine reference and Theater. Warm/repeat positive controls pass both. No real resource, client, database, save, full build or deployment. The original reference and main remain untouched.
