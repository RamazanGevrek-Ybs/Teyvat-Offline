# Rock callback + passive trace retest composite / Kaya callback + pasif trace yeniden test adayı

## TR
Kullanıcı 00:20'de oyunu kapatıp önceki kaya ve yeni çit düzeltmelerini tekrar denemek istedi. Bu dal **ayrı deney**, çit dosyası yok ve platform-origin adayı da dahil edilmedi. Canlı servis/PC/save'e buluttan müdahale edilmedi.

Baz `e95f8a220d421106f3c128ead1139c1e5655b59a` (118 clean candidate `5c6b92a8b96de7cd6be686114357c9fb56cad59d` + pasif tanı); üretim `8d733f1608989718191fd2d7b4e9527cd249b5ca`. Önceki [dar davranış hipotezi 8b248c8](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/8b248c86/docs/teyvat-offline/QA_V16_ROCK_SEED_CALLBACK_CONTRACT.md) iki exact authored callback'i doğru linked recipient'e yönlendiriyor. [Pasif e95f8a2](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/e95f8a220d421106f3c128ead1139c1e5655b59a/docs/teyvat-offline/QA_V16_ROCK_SEED_PASSIVE_TRACE.md) bunu değiştirmiyordu. İki source değişikliği yalnız `ActionExecuteGadgetLua.java` üzerinde çakışır; exact davranış şartları ve trace scope korunarak merge edildi. Yeni blob `cf04e2463e6b993bfcf51e70a0926a2f98523d3c`, test aynen `f0e2bb411a372f012b7cd0da80912d4122c24bee`. No force, no reward, no state/seed/quest synthesis, no new time/packet behavior. Actual client callback path and actual possession mechanism still unknown.

### Artifact
`Teyvat-v16-rock-behavior-trace-delta.jar` **43936 bytes**, SHA256 `582697fd90fe54dd27f9fce11b7d5f697c1f1c1119a331bb4ca3c5a33ada9455`. 9 sınıf + embedded SHA manifest, CRC ve tüm entry bytes doğrulandı. Eski e95 rock passive trace classes (QaEventTrace support included) + yalnız exact compiled merged ActionExecuteGadgetLua replacement. Current clean20 class set ile **0 overlap**, temiz overlay byte hash `7d05e40ea0a0fea0fcad853008079416434a7ec7fd807995c8209245ea3f1a38`; resmi v16 JAR `63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5`. Binary package sadece kullanıcıya yetkili Library ile; GitHub'a large binaries/asset/ham trace yüklenmedi.

Classpath (isimler örnek, actual exact paths yerel operatör doğrular): `fence-delta.jar:rock-behavior-trace-delta.jar:existing-native-generic-QA-trace.jar:clean118.jar:official-v16.jar`. Fence ayrı candidate, bu deneyde test edilmedi. Eski rock trace delta varsa kaldır veya yeni delta önce gelsin; eski generic QA trace ve clean118 korunur. Trace için mevcut per-run UID/session env + TEYVAT_QA_ROCK=1, taze dosya, private logging. No native trace data published.

Yeni event kinds (önceki schema değişmez): 25 = authored callback actual resolved recipient before dispatch, numeric v16 ability code/v17–19 param201/0/0; 26 = actual return v17; 27 = rejection reason in v17 (1 source/params invalid,2 source unregistered/stale,3 wrong authored name/type/target mapping,4 invalid recipient). v9–v14 her yeni olayda recipient/target snapshot as available. Legacy kind22/23 still original unrelated owner dispatch. These are source-instrumented kinds, real native trace emission not certified yet; enabled scope writer controls passed.

### Real cloud tests on current clean v16 overlay
Existing official JAR + clean20 + e95 trace without behavior: exact callback contract and passive controls **8/10** (prior two callback positive failures). Same test with merged Action **10/10**, 0 fail/skip; trace enabled separately **3/3**. Actual transferred 9-class delta JAR + actual clean20 JAR + official JAR, previous 118 unique tests plus 10 rock/trace tests (29 unique class selectors) **128/128**, 0 fail/skip/abort, 32 containers, 2.708s engine, 3.86s wall. Generic QA trace and fence delta weren't in this combined cloud run; native retest remains necessary. All prior 20 preserve hash.

Log hashes:
- baseline `143b327d505a847bbf3005b2a44c5933906d8f1ee0f9c723c1456538b9d11b9a`
- candidate `bd3379b9b37a27497c5e6c72d45a05c6bc78b3418d599a396c173f23b4896c1d`
- enabled trace `6db3c761609f25e2a5afc6fd1e4a9b87359930fefb29344f6eb3f962c48b2d86`
- actual artifact combined `39b2183d534a85bc37b62efa96626b07980dbbabdf2a3f91186d11d43d469301`.

Only source-contract fixture evidence with controlled spy. Native real pickup/orbit → receiver → actual GearStart and independent Lua progression needed; even corrected callback may not fix observed rock if client bypasses this path or another mechanism missing. User explicitly approved experiment retest; this cloud task does not deploy or declare successful gameplay. No user PC, assets/client, DB, save, paid service or Colab.

## EN
Merged the previously tested narrow callback-recipient experiment into the exact existing scoped passive diagnostic around ActionExecuteGadgetLua. New diagnostic kinds distinguish corrected target dispatch and actual result from legacy owner dispatch; rejected candidate calls are observed without fabricating state. Standalone delta contains nine exact class files, zero overlap with the existing 20 clean classes; SHA/CRC/entry verification passed. Real current clean v16 baseline 8/10→candidate10/10, enabled passive writer controls3/3, actual transfer artifact plus the clean118 JAR passed128/128. Generic trace and fence weren't tested jointly here. Actual native rock possession, receiver state, and quest progression are not verified; no native fix claim. No cloud deployment or live PC/save modification.
