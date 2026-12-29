# Strict Story Walk + immutable snapshot integration / strict yürüyüş ve immutable snapshot birleştirme

**Separate experiment:** experiment/story-strict-snapshot-integration-20261229. Parent (strict trial fixture): 57b30b5235a037c0e5d7ae0be8ed78c8fd35df33. Snapshot candidate: 9d25f8030d8632ab8842ce042a26dbd9307bf644. Integrated source ref 97b59297a827883db38a3ac2b210849d7758c8f0. Test-only changes; existing baseline/local game/server or save not modified.

## Türkçe

Conflict review: trial dalındaki iki caller'ı baz alarak yalnız snapshot yaşam döngüsü, cleanup ve açıklama blokları elle birleştirildi. StoryWalkFromChapterTest.setUp() içindeki StoryWalkStrictPolicy.configure ve requireDedicatedDatabase çağrıları **herhangi Mongo preflight, reserve/restore ve DatabaseManager.initialize öncesinde** kalıyor. Strict mode snapshot/seed start ve save'i zaten reddeder; user'ın doğal strict test hedefleri ve fixture blocker kabulü aynı. Discovery resume ayrı isimle immutable save, mevcut/yarım hedef reddi, token rezervasyonu ve owner cleanup kullanıyor. StoryWalkTest fresh DB'yi initialize öncesi reserve ediyor; iki caller'ın cleanup'ı yalnız başarılı reservation token'ından sonra helper ile; eski doğrudan drop yok.

Trial branch StoryWalkFixtureTrialGrantHook.install, strict shouldStop/evaluate, blockedFixtureActions.evidence ve JSON/text raporlama içerikleri korunuyor: her iki caller'ın **@Test gövdesi ve sonrasının tamamı** trial ref ile birebir (33.873 ve 25.938 karakter). Strict policy, executable checks, JUnit adapter, FixtureActions, actual hook ve hook JUnit sınıfları da byte-for-byte aynı. Snapshot ve namespace JUnit dosyaları ve docs/dev/story-walk.md immutable aday referansıyla aynıdır. Birleştirilmiş 5 updated file ile 6 korunmuş trial source/test readback doğrulandı (aşağıda blob SHA'lar).

Dot bulut OpenJDK 21.0.13.1 ile tam gerçek StrictPolicy, StrictPolicyChecks ve FixtureActions kaynakları derlendi: **62/62 dependency-free policy assertions PASS, 0 FAIL**. Tam immutable StoryWalkSnapshot gerçek kaynak + açık in-memory Mongo/Player doubles contract: **13/13 PASS, 0 FAIL**. Snapshot testinin eşzamanlı reservation koşulu sahte driver ile; gerçek Mongo adil/atomik acquisition kanıtı değil. Script ve önceki kırmızı/yeşil log korunuyor. [Bu birleşik koşunun ham logu](story-strict-snapshot-integration.log). 62 assertion ile 13 vaka farklı metrikler; gerçek istemci/oyun test sayısı değildir.

Genuine JUnit ve immutable snapshot disposable Mongo testini root ayrı adayda gerçekleştiriyor; iki büyük caller gerçek bağımlılıklarla bu bulut çalışmasında derlenmedi. Actual hook test çalışmadı; policy check'teki FixtureActions pure testini actual handler testi diye göstermiyoruz. Gerçek istemci login, scene veya oyun davranışı burada doğrulanmadı. Hiç Mongo işlemi, game assets indirmesi, Colab, ücretli kaynak veya yerel kullanıcı bilgisayarı erişimi yapılmadı.

## English

Conflict-aware integration started from the exact trial fixture parent; the snapshot class and pure JUnit namespace case are exact safe-branch copies, while only lifecycle/setup/cleanup/docs hunks were applied manually to the two trial callers. StoryWalkStrictPolicy.configure and requireDedicatedDatabase precede *all* added Mongo preflight, reserve/restore and DatabaseManager.initialize. Strict mode continues to reject seeds/snapshot starts and saves; discovery may resume only into a fresh walk DB and save under a fresh immutable name. Both callers reserve a fresh DB before initialization and clean only through the token-checked helper after successful reservation. No direct caller drop remains.

The complete bodies from @Test onward in both callers match the trial sources exactly (33,873 and 25,938 characters): fixture hook installation, blockedFixtureActions evidence, strict early stop and final gate, and JSON/text reports retained. Six trial policy/hook classes and tests were verified by exact readback; five integrated changed files matched expected contents. Blob inventory below.

Actual cloud Java 21.0.13.1 compiled the exact dependency-free StrictPolicy, StrictPolicyChecks and FixtureActions sources and ran **62/62 PASS assertions, no failures**. Exact StoryWalkSnapshot compiled against explicit in-memory Mongo/Player doubles and ran **13/13 PASS cases, no failures**. These are separate assertions and cases, not counts of actual-client tests. Real Mongo race/driver integration, full caller compilation with project dependencies, actual handler JUnit and real-client acceptance were not performed here; root handles separate actual checks. No local device, DB/game asset download, Colab or paid resources used.

[Raw integrated re-run](story-strict-snapshot-integration.log), [immutable source red/green evidence](STORY_SNAPSHOT_IMMUTABILITY.md). Full conflict review preserved the complete trial test bodies, not simply merged by overwriting a caller.

## Exact GitHub blob SHA inventory at integrated source ref

| Status | Path | Blob SHA | Readback |
|---|---|---|---|
| updated | src/test/java/emu/grasscutter/game/quest/StoryWalkSnapshot.java | fb5991cccfbdcdbecf4d71ecbfcbfe91e9643576 | exact |
| updated | src/test/java/emu/grasscutter/game/quest/StoryWalkSnapshotTest.java | cb2aef717251c22a7f28abc5774c37cec1f7511b | exact |
| updated | src/test/java/emu/grasscutter/game/quest/StoryWalkFromChapterTest.java | 651720c195933eb0b482062a0fe9c916a05c02ee | exact |
| updated | src/test/java/emu/grasscutter/game/quest/StoryWalkTest.java | 5326b4c72bb282d3dc9469fb8585ba7e5b93e3c7 | exact |
| updated | docs/dev/story-walk.md | 237b0cc4e092c66b588d192231769d4835f9843e | exact |
| preserved trial | src/test/java/emu/grasscutter/game/quest/StoryWalkStrictPolicy.java | 9ffa5f38721b5bbee9db3412832e7c53dcec351b | exact |
| preserved trial | src/test/java/emu/grasscutter/game/quest/StoryWalkStrictPolicyChecks.java | b48fae9e01ffec37c3674d761ac99abe428d2f73 | exact |
| preserved trial | src/test/java/emu/grasscutter/game/quest/StoryWalkStrictPolicyTest.java | 72849828108306d56140107e3f3fe1d2ba9fd326 | exact |
| preserved trial | src/test/java/emu/grasscutter/game/quest/StoryWalkFixtureActions.java | 0272dfa23f35e04fbe78a23826641f64ee164854 | exact |
| preserved trial | src/test/java/emu/grasscutter/game/quest/StoryWalkFixtureTrialGrantHook.java | a5122b44d6f9e548d60cae95ec3ae09a60321482 | exact |
| preserved trial | src/test/java/emu/grasscutter/game/quest/StoryWalkFixtureTrialGrantHookTest.java | fb4f48ba2a47376cf303a40b618ec13ea395cad1 | exact |

Next: root verify the four integrated Java files in actual dependency classpath, run the strict JUnit/actual fixture hook and disposable Mongo restore/ownership checks separately. Strict blockers are never bypassed, and no partial/old checkpoint is deleted.
