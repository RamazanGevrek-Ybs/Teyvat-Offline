# QA-03 — Strict Story Walk target acceptance / Sıkı Story Walk hedef kabulü

**Branch:** `experiment/qa-strict-story-walk-20261229` · **Base source:** `7e7c2f4e77f041f3d554a6ede55d79d0f0b01488` · **Status:** Small test-only prototype; policy unit checks executed on cloud CPU; integrated story/resource run and full dependency compilation not done.

## Türkçe

### Sorun

Mevcut [StoryWalkFromChapterTest](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/test/java/emu/grasscutter/game/quest/StoryWalkFromChapterTest.java) simüle edilmiş olaylarla ilerliyor. Engel gördüğünde `step.finish()` çağrısı ile bazı adımları bitiriyor; önceki chapter seed, eksik sahne bypass'ı ve snapshot tekrar kullanımı da mümkündür. JSON journal'da `done, forced, unplayable, seeded` kategorileri vardı fakat testin sonunda yalnız raporlama hatalarının boş olması assert ediliyordu. Bu keşif testi yararlı olsa da başarı görüntüsü, gerçek oynanış anlamına gelmez.

Bu çalışma mevcut keşif davranışını kaldırmadan, belirtilen subquest hedefleri için opt-in **strict simulated acceptance** getiriyor. Production kodu ve paket eşlemeleri değişmedi. Mevcut gerçek kayıt/istemci/sunucuya hiçbir bağlantı ve müdahale yok.

### Tasarım ve özellikler

- `GRASSCUTTER_STORY_STRICT=1` + `GRASSCUTTER_STORY_STRICT_TARGETS=<virgüllü positif subquest ID listesi>` (zorunlu, tekrar/boş/negatif/sığmayan ID reddedilir).
- Strict başlangıç yalnız `GRASSCUTTER_STORY_FROM=prologue`; seed'li veya snapshot'lı koşu reddedilir. `GRASSCUTTER_STORY_SAVE` doluysa snapshot yazmayı/değiştirmeyi reddeder.
- **DB hazırlığı öncesi** explicit `GRASSCUTTER_STORY_STRICT_DB_PORT` kontrolü yapılır. Default 27017 veya geçersiz port reddedilir; game ve server URI'leri tam olarak aynı test loopback URI'si (`mongodb://127.0.0.1:<port>`) olmalıdır. Bu yalnız yapılandırma kontrolüdür, gerçekten ayrı Mongo process olduğunu dışarıdan doğrulamaz. Koşuyu başlatacak operatörün test-only DB instance'ı hazırlaması şart. Normal keşif mode'u bu ek kontrolle değiştirilmez.
- Mevcut journal'ı `record` sonrasında her round değerlendirir. Bütün hedefler yalnız `done` ise strict hedef kabulü; hâlen eksikse simülasyon sürer. `forced, seeded, unplayable` varsa (hedef dışı da olsa), bilinmeyen journal etiketi veya raporlama hatası varsa koşu tainted/fail olarak durur. `UnplayableQuests.reason` sınıflandırması koruyucu yaklaşım; script varlığının tek başına değil, mevcut journal kategorisine dayanır.
- Normal ilerleme tıkanır ve eski runner force-finish'e geçmek isterse strict mode *önce* durur, `step.finish()` çağrılmaz. Manuel/test seed ile hedef tamamlandı üretme yok.
- Varsayılan keşif koşusu önceki davranışı sürdürür, artık açıkça `DISCOVERY_ONLY` kabul etiketi vardır.
- JSON/text raporu assertion'dan önce yazılır: requested/missing, tainted/invalid, ayrı provenance kategorisi sayıları, actionErrors, endReason, `actualClientVerified=false`. Strict gate `PASS_SIMULATED_TARGETS` olmayan sonucu JUnit failure yapar. Bu strict **simüle hedef kapsamı** sonucudur; gerçek oyun tamamlandı sayılamaz.
- Snapshot/export schema geçmişi korunur: mevcut `steps`, `states`, `waiting`, vb alanlar aynen kalır; `acceptance` ve `endReason` eklenir.

| Statü | Anlamı |
|---|---|
| DISCOVERY_ONLY | Normal keşif, hiçbir strict başarı iddiası yok. |
| PASS_SIMULATED_TARGETS | Fresh prologue şartında tüm açıkça istenen ID'ler simüle journal'da done, force/seed/unplayable ve action error yok. |
| FAIL_UNREACHED_TARGETS | Hedeflerin biri veya daha fazlası gerçek simülasyonla tamamlanmadı. |
| FAIL_TAINTED_JOURNAL | Force, seed veya eksik sahne bypass'ı ile step tamamlanmış. |
| FAIL_INVALID_EVIDENCE | Geçersiz ID veya provenance etiketi bulunuyor. |
| FAIL_ACTION_ERRORS | Walk'ta raporlanmış eylem hatası var. |

**Kısıt:** StoryPlayer hâlâ gerçek istemci değildir; AR, item, talk, time, trigger, Lua progress vb. simüle etme yolları korunmuştur; farklı branch'leri, sahne fizikleri veya gerçek client UI/persistence doğrulanmaz. Strict mode bunları çözmüş saymaz. Journal kategorisi nedensellikteki her iç bypass'ı tek başına kanıtlamaz, ileride event-level provenance testleri gerekli. Bütün hikâye değil sadece açık hedef ID'ler. Stop-on-first-blocker katıdır ve başka side quest engeline denk gelebilir; bunu full-coverage success yerine gerçek blocker olarak işleriz.

### Test kanıtı / Evidence

- **45/45** dependency-free Java policy assertions actually passed on cloud OpenJDK 21.0.13.1, including explicit target PASS (simulated), missing target, all taint categories incl. non-targets, empty/unknown/null/invalid evidence, action errors, default discovery, refusal of seed/snapshot/snapshot-write, strict config validation and loopback dedicated DB URI guard. Synthetic target IDs 1,2,3 are just policy test data, not real quest IDs.
- Minimal cloud runtime exposes `jdk.compiler` without `javac` executable; first command with `--release 21` failed (release metadata unavailable). Retried on same runtime without that flag, Java compile and tests succeeded. No external dependency download.
- Real Java parser parsed modified StoryWalk integration and JUnit adapter without syntax errors; static hook order check passed (configuration & database guard before DB assignment; loop stop; guard before force finish; report before assert). This is **parse-only**, not full dependency/type compilation or integrated engine execution. Neither actual Story Walk nor database was launched because full server dependency/resource stack is not present and not downloaded for this bounded prototype. These are not 45 gameplay tests.
- See `qa-strict-evidence/POLICY_TESTS.log` and `qa-strict-evidence/INTEGRATION_PARSE.log`.

### Tekrar üretim

Normal JDK21 with javac, no game data:

```sh
mkdir -p build/qa-strict-classes
javac -d build/qa-strict-classes src/test/java/emu/grasscutter/game/quest/StoryWalkStrictPolicy.java src/test/java/emu/grasscutter/game/quest/StoryWalkStrictPolicyChecks.java
java -cp build/qa-strict-classes emu.grasscutter.game.quest.StoryWalkStrictPolicyChecks
```

On the observed minimal Java runtime, replace `javac` with `java -m jdk.compiler/com.sun.tools.javac.Main` (no `--release` flag). The JUnit adapter is also present for the normal repository test suite.

**Future** integrated test requires authorized resources, exact pinned Java/Gradle/Mongo dependencies and a separate approved isolated test instance, both config URIs pointed at the dedicated port, no real save or user PC. Set ACTUAL_SUBQUEST_IDS after validating IDs in licensed local test resources, do not use synthetic IDs from policy tests:

```sh
# Only in an isolated cloud test environment with both Mongo URIs configured to its test-only port:
GRASSCUTTER_STORY_FROM=prologue \
GRASSCUTTER_STORY_STRICT=1 \
GRASSCUTTER_STORY_STRICT_TARGETS="$ACTUAL_SUBQUEST_IDS" \
GRASSCUTTER_STORY_STRICT_DB_PORT="$DEDICATED_TEST_MONGO_PORT" \
./gradlew test -PskipHandbook=1 --tests '*StoryWalkFromChapterTest'
```

The test writes `build/story-walk-from.json` and text report before asserting. Strict start requires a fresh DB and intentionally does not write snapshots. Do not point the test at the user's live game database, even if loopback. Previously generated discovery journals and archive files unchanged.

## English

The prior discovery runner intentionally simulates quest outcomes and can force-finish when blocked; JUnit green previously meant action-error free reporting, not full completion. QA-03 adds opt-in strict target acceptance to the same in-process StoryWalkFromChapterTest. Explicit subquest IDs, fresh prologue, no seed/snapshot input or snapshot output, explicit dedicated non-default loopback Mongo port and matching game/server URIs are required. The guard runs before DB setup. It is a configuration check, not proof of physical instance isolation; only run under a separate disposable test environment.

The strict gate reads existing journal provenance each round and stops on target success or a recorded blocker. Tainted (forced/unplayable/seeded), unknown or invalid evidence and action errors fail, even for non-target entries. Direct force finish is denied before the call. Missing targets stay missing; default exploratory flow still runs and labels DISCOVERY_ONLY. Both text and JSON explain acceptance separately from gameplay, with actualClientVerified=false. The target acceptance remains simulated and conservative: the existing walk still injects some quest-event prerequisites, and journal provenance cannot prove every deeper engine effect or GUI behavior. No claim about real gameplay, visual loading, story completeness or persistence.

**Measured:** 45/45 standalone policy assertions compiled and run on the cloud's OpenJDK 21 compiler module, with no game dependencies. Parser-only check of the actual modified integration and JUnit adapter passed, with source-order guard checks. Initial `--release 21` option was unsupported by the minimal runtime; compile on the same Java 21 without it succeeded. Full dependency/type compilation and end-to-end Story Walk not run because authorized resources and full stack are not present and this prototype does not fetch large dependencies. Build/test commands and limitations above. No production code, protocol mappings, existing saves, game/client or user computer changed.
