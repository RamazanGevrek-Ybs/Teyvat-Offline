# V16 native-led point-array candidate / V16 native kanıt odaklı point-array adayı

## TR
Aday `5c6b92a8b96de7cd6be686114357c9fb56cad59d` (118/118) üzerine yalnız point-array origin düzeltmesi eklendi; üretim commit `e763f01c8fcb262429e69d4038384798257c2e89`. [Pristine bağımsız fixture ve native hata stack kanıtı](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/5b3ee1bad266f6731f422d459e01b1e4a27b606a/docs/teyvat-offline/qa-research/PRISTINE_V16_POINTARRAY_ORIGIN_TR_EN.md): orijinal19/22→candidate22/22, aynı Position.computeDistance:161→PointArrayRoute:68/60→ScriptLib:1926 NPE tekrarlandı.

### Birleştirme
- Exact combined base EntityGadget blob `1581a05e701daa5696db03a116dedbd87f4945a1` (worktop) üzerine sadece currentPlatformPosition method hunk'u. Yeni blob `cb2ff96bdc877d55ab546b85c5381b2e03b54981`; diff başka method içermez. Worktop initial option logic aynen korunur.
- ScriptLib base blob pristine `6c4f3c8aa0ad4158f61ea5b4ffb06a01a620906c`; exact guard candidate blob `dc41a2a7f2c40a357866b06769ab56f1af3e18a0`.
- Exact synthetic fixture blob `e505e792408b1a852c96e0aa760523f7a3b76e1f`. No partial destination ID shortening changes, native time/quest/packet semantics unchanged.
- Started-empty point-array placeholder can use only existing gadget world position clone; absent origin returns code4 with warning and no route mutation. Started nonempty movement unaffected.

### Actual combined regression
Existing official release v16 JAR SHA256 `63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5`. Java21 compiler, merged EntityGadget+ScriptLib compiled together against existing production overlays (prior worktop types available). Merged output precedence first, prior cold/dynamic/worktop/nearby/respawn/signed and current var overlays thereafter, official JAR last among production classpath. Previous118 exact selectors +3 unique test classes (22 JUnit cases), no duplicate selection.

**140/140 PASS exit0**, 30 unique class selectors, 36 containers, 0 failed/skipped/aborted. Test engine5.243s, shell wall6.83s. Log SHA256 `52921ca367d96ba0b9a6ca156bf8f37c5acff4cde7598e56cfaf7d8502a2673c`. Positive controls include all prior worktop fixture tests and previous route movement, loop, reroute, invalid ordinary plan, scheduler wrap/deadline. This is a genuine combined source overlay compile/test, not a complete Gradle artifact.

Kullanıcı aktif oynarken bilgisayarı/oyunu/save'e dokunulmadı. Native observed group metadata not verified; actual flower mechanism progression and native v16 acceptance remain pending. No deployment, no assets/resources/client/paid service/Colab. Pending suite experiment excluded.

## EN
Based on the verified 118-test candidate, integrated only the previously proven point-array origin fix. The exact prior worktop EntityGadget source retained outside currentPlatformPosition, and exact ScriptLib position guard added. Combined actual JUnit: **140/140, zero failures or skips**, 30 unique selectors (118 prior plus 22 platform tests), 36 containers, 5.243s engine, 6.83s wall. This proves compatibility of the two modifications with existing tested overlays; the exact native NPE stack was reproduced in a synthetic fixture, not the actual native encounter. Native flower progression remains unverified. No new resources, client, user computer, live save, or deployment; separate candidate only.
