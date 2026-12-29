# Theater v7.3.0-16 independent integration / Bağımsız Tiyatro entegrasyonu

2026-12-29 · **TESTED CODE-ONLY OVERLAY / NOT DEPLOYED** · no user PC used for this cloud build, no game assets, MongoDB, live client, real save or paid resources. Stage5e story work and latest Stage5f experiment remain independent. Source branch: `community/theater-integration-v7.3.0-16-20261229`.

## Türkçe

### Kaynak ve birleştirme

- Upstream [v7.3.0-16 commit](https://github.com/propanisen/Grasscutter/commit/277606a80aa9816413410ce2c2fc96864e98065c), [v15→v16 karşılaştırması](https://github.com/propanisen/Grasscutter/compare/v7.3.0-15...v7.3.0-16). Git ile tag, common ancestor ve actual diff doğrulandı: d39e7352260b8962eec408096401da895a0aa840→277606a tek commit; 194 dosya (159 new,35 modified, 59.174 insertion/1.051 deletion). Theater 15 Excel model, 14+ service/manager classes, proto ve generated bindings, packet handlers, player/quest/team/world/ability/shops/inventory integration, 8 upstream Theater test classes. Tek klasör kopyası yeterli değil.
- Stage5e `1ef8ac137c506858130299fb613da651efb38a69`. Actual three-way merge zero conflicts. GitHub merge **e80a15150d243eb163073456590e99e75137ae6f** is a true two-parent commit (exact Stage5e + upstream SHA), preserving authorship/attribution/history and GPLv3. Local and GitHub tree SHA identical `27dfb5553f2443a64a9849cf0addbf2c8d318adc`.
- Stage5e'nin upstream'den farklı 159 dosyasının 154 story-only dosyası birebir aynı blob. 5 overlap'ta eski değişen satırların tamamı korunuyor: Inventory8, Player55, TeamManager48, Scene5, SceneScriptManager94 = 210/210 missing0 extra0 normalized changed-line comparison. Bu semantic regression garantisi değil; test sonucu aşağıda. Upstream generated Java'da zaten trailing whitespace var; hand-written main/proto/test diff --check temiz, generated kaynaklar değiştirilmeden korundu.
- Yalnız Theater kapsamı için unrelated Durin room-entry hunk (DomainDungeonHelper) **ac72e429364da61d86dedd7d1cf5ac180dc22b9f** ile ayrı geri alındı. Upstream commit ancestry ve release notes korunuyor (Durin satırı bu candidate'ın uygulanmış özelliği değildir). Stage5f'nin sonraki Scene vision-level değişikliği bu candidate'a henüz alınmadı.
- Save/economy koruması **67e32929df2e310de0ea995cbbca635adcf17a8c** (tested source tree `2a4077c66ede5b798b4d3774ae637a15e81bc2b8`). Upstream property10053'ü yanlış phlogiston max'tan doğru Toy Medal'e dönüştürüyor, eski default10000 init'ini kaldırıyor. Ancak TheaterManager.onLogin, TheaterRecord.medalsReset false her account'ın mevcut Toy Medal balance'ını 0'a çekiyordu. Bu candidate'da default herhangi reset **yok**; yalnız ayrı incelenmiş UID için `server.game.gameOptions.theater.legacyToyMedalResetUids` explicit allowlist + exact10000 + hiçbir Theater run/history/claim/guest/card bilgisi yoksa uygun; null/malformed state fail closed, marker ancak mutation başarılı olursa set/save. Empty default eski balance'ı aynen korur; dolayısıyla eski yanlış 10000 görünmeye devam edebilir. Kullanıcının hesabı opt-in yapılmadı; testler yalnız policy. Gerçek save migration henüz ölçülmedi, deployment önerilmiyor.

### Ölçümler ve kapsam

Official upstream public GPL server JAR, asset 963245475, [release](https://github.com/propanisen/Grasscutter/releases/tag/v7.3.0-16) ve API digest:
- 129.448.489 bytes, SHA256 **63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5**. Cloud download actual size/hash eşleşti. JAR code-only server release, game client/resource pack değil.
- Maven Central Lombok1.18.48 ve JUnit console standalone6.1.3 hash'leri manifestte. Java21 real compiler module.
- Full Gradle denendi ama pinned 9.9.3 wrapper direct network unreachable; configured proxy retry de aynı, distribution redirect HEAD timeout. Bu nedenle official JAR base + exact merged differing Java source **partial overlay** kullanıldı. Cloud runtime'da javac launcher/ct.sym release metadata yoktu; compiler module source/target21 + jdk.unsupported ile gerçek compile mümkün oldu.
- **40/40 production differing Java files actual compiled**, 107 class, 25,682 s. 39 selected test source files compiled, 89 class, 16,085 s.
- Actual JUnit **176/176 PASS**, 0 failed, 0 skipped, 46 containers. 40 Theater (5 new medal guard incl.), 2 TrialTemplate, 134 existing story/quest/region/dungeon/worktop/ability/daily/regression. 12,122 s test engine, 16,600 s wall. Source/test content hashes and exact per-class results in manifest. No full Gradle/build jar regenerated; no native game acceptance or save compatibility tested.

### Kaynak paketi (asset yüklemesi yok)

Upstream [Grasscutter-Resource commit 6adf030](https://github.com/propanisen/Grasscutter-Resource/commit/6adf030a9f27b8cfff47433cab43918a7d1a342e) is current HEAD; title Imaginarium Theater fights, lent equipment and quest start. It changes exactly these four paths. Parent's previously authorized local project pack folder named 6adf030 already contains all four (read-only measured hashes, not independent full-tree equivalence):

| Path | Bytes | SHA256 |
|---|---:|---|
| Server/theater_fights.json | 82470 | 2ef0916b4077ce8d3e84194b7e486e119cea59038d7556e1ccf06a217fd598bf |
| Server/trial_avatar_builds.json | 12891 | cdaf50aec99f5d5afb2f890ba79c9f61171f58f766c3b092a209d751bd43441b |
| Server/world_quest_starts.json | 59731 | fb673ef329079e3e75e14a568ab66bec96a69ff19d8ff7e70a137e0465842fde |
| ExcelBinOutput/RoleCombatLevelExcelConfigData.json | 278351 | 7d8fa9649f2c78f05f37a0eba36fc93a69480ee17d6555965945b1c06593fdce |

Bu dört dosya için yeniden indirme gerekmiyor gibi görünüyor; bütün pack ve runtime compatibility henüz test edilmedi. [Resource README](https://github.com/propanisen/Grasscutter-Resource/blob/6adf030a9f27b8cfff47433cab43918a7d1a342e/README.md): base MIT Asta, Open-Shen scene scripts AGPL-3.0, unofficial research/preservation noncommercial and game data belongs to owners. Repo license underlying game asset rights vermiyor. Cloud sadece kod ve LICENSE/README/path metadata okudu; resource data/client indirilmedi veya GitHub'a yüklenmedi.

### Upstream beyanı ≠ bizim testimiz

Upstream changelog all seasons July2024–Dec2026, troupe, acts, event cards, guest, Lunar mode, rewards/shop/reviews. Upstream iki oynanış sezonu: July2024 hard tamamı, Dec2026 Lunar acts4–10; enemy defeat by command, gerçek difficulty ölçülmemiş. Missing audience support, wishlist, Lunar Arcana exchange; extra challenge explanation repeatedly shown. Bizim JUnit season mechanics/rewards/record/guest/wave logic modelini test eder, real game veya 30 sezonun tümünü test etmez. Actual first isolated client after permission: AR35 quest unlock, real troupe/act/stage transitions, death/teleport/surrender, currency/reward repeat, relog and schema roundtrip on cloned save; only then live deployment decision. Story candidate untouched, no update launched.

## English

Theater integration is a separate genuine merge of upstream v7.3.0-16 into Stage5e, with both parents retained. Five overlapping source paths auto-merged and all 210 prior changed lines across them are preserved; all 154 story-only blobs remain exact. The unrelated Durin room-entry permission hunk is explicitly deferred in a separate commit. The merge includes upstream source/proto/packet and dependencies but no resource pack or game asset files. The new per-reviewed-UID legacy Toy Medal migration guard preserves balances by default, rejects nonhistorical amounts or any existing Theater run/history, and never opted in the user's account. Existing erroneous 10,000 values can remain until a deliberate individually reviewed migration; real persistence and save compatibility are pending.

Actual verified upstream server JAR download (129,448,489 bytes, SHA256 as above) provided the dependency classpath when full Gradle wrapper download failed. Real Java21 compiler overlay built all 40 differing production Java files, 107 classes; 39 selected test sources compiled, 89 test classes/support classes. Actual JUnit 176/176 passed (40 Theater, two TrialTemplate, 134 story/other), zero failures/skips. This is a partial source overlay against exact official compiled upstream, not a full Gradle release build. Resource-pinned contents available locally per parent read-only manifest, not full-tree proof. No cloud assets, Mongo, native client, actual save or deployment. Upstream report's two partly command-assisted seasons are not our measured gameplay results. Preserve independent story branches; reconcile Stage5f separately when chosen.

## Reproduce partial overlay

Use only isolated scratch, Java21, verified public server JAR and official Maven libraries identified in manifest. From candidate source:
```sh
D=/path/to/isolated/dependencies
# upstream 277606a commit known in repo ancestry
git diff --name-only 277606a HEAD -- src/main/java > "$D/production-sources.txt"
# Exact test paths in THEATER_OVERLAY_MANIFEST.json
jq -r '.test_sources[].path' docs/teyvat-offline/qa-research/THEATER_OVERLAY_MANIFEST.json > "$D/test-sources.txt"
mkdir -p "$D/classes" "$D/test-classes"
java --add-modules jdk.unsupported -Xmx4g -m jdk.compiler/com.sun.tools.javac.Main \
    -source 21 -target 21 -cp "$D/upstream-7.3.0-16.jar:$D/lombok-1.18.48.jar" \
    -processorpath "$D/lombok-1.18.48.jar" -d "$D/classes" @"$D/production-sources.txt"
java --add-modules jdk.unsupported -Xmx3g -m jdk.compiler/com.sun.tools.javac.Main \
    -source 21 -target 21 -cp "$D/classes:$D/upstream-7.3.0-16.jar:$D/lombok-1.18.48.jar:$D/junit-platform-console-standalone-6.1.3.jar" \
    -processorpath "$D/lombok-1.18.48.jar" -sourcepath src/test/java -d "$D/test-classes" @"$D/test-sources.txt"
args=()
while IFS= read -r p; do c="${p#src/test/java/}"; c="${c%.java}"; c="${c//\//.}"; args+=(--select-class "$c"); done < "$D/test-sources.txt"
java --add-modules jdk.unsupported -Xmx4g -Djunit.jupiter.extensions.autodetection.enabled=true \
    -cp "$D/test-classes:$D/classes:$D/upstream-7.3.0-16.jar:$D/junit-platform-console-standalone-6.1.3.jar:src/test/resources" \
    org.junit.platform.console.ConsoleLauncher execute "${args[@]}" --reports-dir "$D/reports" --details=summary
```
Full build (when pinned Gradle and dependencies accessible): `bash gradlew test -PskipHandbook=1 -PexcludeTags=integration,pending73 && bash gradlew jar -PskipHandbook=1`. Do not replace live binary or config based on overlay test alone.
