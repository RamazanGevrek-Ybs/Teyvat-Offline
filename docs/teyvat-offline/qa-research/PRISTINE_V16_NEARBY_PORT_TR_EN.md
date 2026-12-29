# Orijinal v16 yakın görüş grid portu / Pristine v16 nearby-vision grid port

## TR
Taban `277606a80aa9816413410ce2c2fc96864e98065c`; üretim adayı `758a5a0bdef7f587cd6fc08f7c6bae02e66fcfcf`. Tek üretim dosyası Scene.java, blob `fed1c15bfee140f2e66698b5a75a5ac38169055f`; pristine blob `b1fd040e4081febb465efdc7971919c0be11f47f`. Yalnız getPlayerActiveGroups içindeki dört seviyelik sabit sınır, mevcut grid ve vision config sayılarının minimumuna çevrildi. Diğer Scene kodu, upstream Theater ve diğer 7.3 işlemleri birebir korunuyor; başka spawn/fallback değişikliği yok.

Önceki Stage5f `98f49ffe0d17f53d401ac82e83368c01702e4474` değişikliğinin tek hunk'u ve **aynen** önceki SceneNearbyVisionGroupsTest (blob `04e598b9851d251894eaa6c6de65532d731779b5`) kullanıldı. Önceki gerçek izole Snezhnaya sunucu kanıtı [Stage5f raporunda](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/community/story-candidate-stage5f-20261229/docs/teyvat-offline/qa-research/STAGE5F_NEARBY_VISION_CANDIDATE.md) bulunuyor; yeni v16 adayında o native/handler zinciri veya gerçek scene resource testi yeniden çalıştırılmadı.

### Gerçek bulut testleri
Verified official v16 release JAR SHA256 `63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5` ve mevcut Java21/Lombok/JUnit. Exact production Scene source overlay compile 2 class, çıkış0. Tam Gradle build değil.

| Test | Pristine | Aday |
|---|---|---|
| authoredNearbyAndSuperNearbyAreVisibleAtExactPosition | FAIL: yalnız [100,101,102], 104/105 yok | PASS |
| distantNearbyGroupsAreNotVisible | PASS | PASS |
| ordinaryVisionLevelsRemainVisible | PASS | PASS |
| legacyFourGridsRemainSupported | PASS | PASS |
| 2 upstream SceneGroupGrids kontrolleri | PASS | PASS |

**Baseline 5/6 (target 3/4), candidate 6/6 (target 4/4).** Geniş aday 51/51 PASS (6 grid + 45 pristine reference, including 35 Theater), fail/skip 0, 15 containers; 3.589s test engine. İlk iki invocation boş runtime'da resource sentinel dizinleri eksik olduğu için JUnit testlerine geçmeden durdu; sadece boş BinOutput/ExcelBinOutput dizinleri yaratılarak aynı test/source yeniden koşuldu. Oyun verisi indirilmedi.

Log SHA256: baseline `696c7261fc393a700d0bd9e3885d26fd3649a435b813c48832be2affb08182c4`; candidate `3dd891d6ada0f7d0eb2ca1dd7ad1e4370d5e5a21c4e7a19540ef24cf95cf219d`; compile log empty exit0 `e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855`.

Kalan: gerçek v16 scene spawn, client, FPS/RAM/CPU ve uzun süreli oynanış doğrulaması. Bu port mevcut mutable save'i, ana dalı veya pristine referansı değiştirmez. Kullanıcı bilgisayarı, ağ kotası, gerçek hesap, Colab veya ücretli kaynak kullanılmadı; deployment yok.

## EN
One production source hunk transplanted onto pristine upstream v16: instead of scanning a fixed four levels, bound iteration by actual grid count and configured vision length. All other Scene code, including v16 Theater changes, is untouched. The exact prior four-test fixture reproduces the original omission (3/4; expected nearby groups 104/105 missing) and passes on the minimal candidate (4/4). With two existing upstream grid controls, 5/6 -> 6/6; expanded regression against original release JAR with isolated Scene overlay 51/51, no skipped/failures. Source overlay compiled successfully, not a complete application build. Prior Stage5f real server fixture does not certify pristine-v16 native acceptance; no actual scene resources or client were used now. No deployments, save changes, assets or paid resources.
