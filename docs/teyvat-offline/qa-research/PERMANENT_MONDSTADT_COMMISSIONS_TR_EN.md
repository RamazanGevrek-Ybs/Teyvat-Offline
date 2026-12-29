# Permanent Mondstadt commissions / Kalıcı Mondstadt günlük görevleri

**BLOCKED_NATIVE_CERTIFICATION** • 2026-12-30 • base `f27b9f6769d808198a71df1ea378cda5771936e6` (NaturalProfilePolicy), pristine v7.3.0-16 `277606a80aa9816413410ce2c2fc96864e98065c`. No user PC, existing saves, game downloads, actual client, cloud paid service, or deployment.

## TR

Kalıcı F2P profili için dört doğrulanmış Mondstadt görevi ve Katheryne doğal ödül talebi hedeflendi. Kaynak kodu mevcutta AR12, başlangıç Mondstadt ve mevcut günü tekrar üretmeme kuralını içeriyor. Ancak kaynak yoksa varsayılan başka şehre düşebilir; admin şehir/reroll/finish destekleniyordu; task oluşturma sırasında rewardId=0 kabul edilebiliyordu. Bunlar QA için korunuyor, kalıcı profil için daraltıldı.

* Doğal politika `NaturalProfilePolicy.enabled()` ile belirlenir. Diğer profillerin şehir ve admin mekanizması aynen kalır.
* Kaynakla eşleşen, pozitif kimlikli, Mondstadt şehir1, dört ayrı native-cert ID, kaynak-backed combat task, geçerli rank ödül önizlemesi ve dört-görev bonus önizlemesi aranır. Aynı grup iki göreve yazılmaz. Dört grup seçilemezse hiç kota yaratılmaz.
* Yeni gün başarısız olursa eski kayıt, tamamlanan görev/ödül ve günlük tarih korunur. Eski sertifikasız board kalıcı profilde yayınlanmaz veya claim edilmez.
* Kalıcı profilde admin reset, şehir değiştirip reset ve admin finish reddedilir. Normal ölüm callback'i ve gerçek claim handler korunur; bonus dördüncü görevin sonunda otomatik ödemez.
* En önemli sınır: üretim allowlist'i **boş**. Bulutta kaynak paketi ve dört ayrı gerçek istemci bitiş kaydı yok. Kaynakta görülen fixture ID'leri (10102 vb.) gerçek oynanabilirlik kanıtı değildir, 990010–990013 açıkça sentetik test kimlikleridir ve üretime geçirilmemiştir. Upstream CHANGELOG v7.2.0-30 Katheryne claim için dahi “Not yet tested in the game” diyor. Dolayısıyla şu anda **kalıcı profilde board yayınlanmaz**, dürüstçe engel raporlanır. Bu bir oynanabilirlik teslimi değildir; kullanıcı gerçek 4 günlük işi görmeden hazır denmemeli.

Native sertifikasyon, yalnız ayrı QA profilinde gerçek 1× oyun: dört yerel Mondstadt görevi kaynak/ID/grup/finishProgress ve SHA ile belirlenmeli, her biri gerçek düşman döngüsüyle bitmeli, ödül miktarları doğal kaynak tablosuyla eşleşmeli ve normal Katheryne etkileşiminden gerçek bonus packet'i, para ve EXP bir defa artışı, tekrar claim ve yeniden giriş değişmezliği doğrulanmalı. Aynı mekanik için tek kill callback'i yeterli proof değildir: gerçek oyun spawn/wave/proximity gerekir. Dördüncü claim öncesi bonus ödenmemeli. Dördüncüden sonra kullanıcı ödülü alır. Kalıcı allowlist ancak dört distinct kanıt mevcutken ayrı review edilmiş commit ile doldurulur; QA test ID'leri, script atlaması, GM finish, fixture/grant, sahte progress kullanılmaz. Bir sonraki gün yeniden oluşturma ve eski günün claim edilmemesi ayrı test.

## EN

The permanent profile accepts only a reviewed, natively certified Mondstadt pool, not an inventory of plausible resources. The existing QA profile keeps regional selection and its administrative behavior. Full board admission validates four independent tasks, resource/identity/rank payout metadata and the four-task bonus, before mutating the daily quota. Failure preserves the previous persisted board but suppresses uncertified/stale permanent publication and claim. No administrative finish/reset or city change is accepted in the permanent profile. Existing real death callback and Katheryne claim handler remain authoritative.

**No real tasks are currently certified**: the production allowlist intentionally contains zero IDs. Cloud fixture groups and prior quest-play evidence do not establish four actual commissions. No client/game access or resource transfer was authorized here. Consequently the permanent board fails closed, without a fake quota or reward. The native plan above is required before filling the allowlist; this does not make the permanent profile fully playable.

## Measured evidence / Ölçülmüş kanıt

Final focused panel: exact old source + root policy and prior overlay **4/11 PASS, 7 FAIL**; candidate **11/11 PASS**, zero skipped or aborted. The red assertions cover incomplete pool, wrong-city fallback, no payout metadata, duplicate group, invalid old-board publication, date preservation, and admin reset/finish. Candidate uses synthetic map cache, actual server manager and actual packet builders. In one test four separate one-kill synthetic tasks in neighboring scene are progressed via the actual `onMonsterDeath`; far/wrong group and duplicate deaths do not advance; +2×4 synthetic items, bonus +5 only via real `HandlerTakeDailyTaskScoreRewardReq`, repeat and JSON round-trip claim no extra payout. No actual combat AI, group scripts, real resources, DB, native transport or real client occurred.

Expanded overlapping progression panel: **94/94 PASS**, 21 containers, JUnit 2.019 s, zero fail/skip/abort (83 from prior gate panel + 11 new). Do not sum as disjoint from root 240. Three production source blobs matched pristine/base before changes. Root policy exact source SHA256 `d9428f3e25dabd0353dd6c88c204ca321fca2b3375d4987a74a84edeec646071`. Candidate source hashes:
- DailyTaskManager.java: 2a334269b65021f21de5e2f694c8dcac6109c78719a4ae31005c5dfa9be95f13
- PacketDailyTaskDataNotify.java: 6bef6ae68d55b07f4eb51ee8abec72fe995c496a47ade5270cd549c546b3dade
- PacketWorldOwnerDailyTaskNotify.java: 3b73192c56843c252977ecd6a62f31fbe02f8d342f0593f02bfeeefe7d1f7014
- NaturalMondstadtCommissionTest.java: 3ae3c7bbc526acf9832dfd71ee524b6b50bd140718a3ecf34043ffb8bc117ce8

Reproduce with Java21 + pinned JAR `63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5` and root NaturalProfilePolicy classes, prior candidate overlay `7d05e40ea0a0fea0fcad853008079416434a7ec7fd807995c8209245ea3f1a38`, JUnit6.1.3, Lombok1.18.48. Compile 3 production classes with `java --add-modules jdk.unsupported -m jdk.compiler/com.sun.tools.javac.Main -cp <root policy classes>:<pinned jar>:<lombok> -processorpath <lombok> -d <candidate classes> <three sources>`. Test with fixture classes (`ServerResourceFixture`, actual test infrastructure) and new test class; use the [gate audit launcher](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/4dc2a2940ca2dc16e7d11b0878a5aeeaf1d287ca/tools/qa/natural-progression/ProgressionTestLauncher.java) to initialize owner class and invoke ConsoleLauncher; put candidate classes first for green, omit for red. Fresh temporary cwd; empty synthetic resources only. The initial Lombok compiler invocation without jdk.unsupported failed; rerun succeeded with standard module enabled. Source and test proof are separate from client approval.

Source references: [v16 source](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/277606a80aa9816413410ce2c2fc96864e98065c), [Permanent profile](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/commit/f27b9f6769d808198a71df1ea378cda5771936e6), [NATURAL_F2P_PROGRESSION_GATES](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/4dc2a2940ca2dc16e7d11b0878a5aeeaf1d287ca/docs/teyvat-offline/qa-research/NATURAL_F2P_PROGRESSION_GATES_TR_EN.md).

**No certified permanent board, no live deployment.**
