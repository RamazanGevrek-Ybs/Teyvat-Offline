# Pristine v16 optional literal zero dynamic-group registration / Orijinal v16 dinamik grup literal-sıfır portu

## TR
Taban pristine `277606a80aa9816413410ce2c2fc96864e98065c`; production commit `947e933e3563e91629145e85af70b473fc48dd73`. Yalnız `ExecRegisterDynamicGroupOnly.java`, eski blob `86c96ddf026e3166b8c6133e0dd225ff015e59c1`, yeni blob `08f169997ea67fdf5e5f059274d767ce470350da` (önceki Stage5c exact source). Diff sadece parser başlangıç şartında tek hunk: bir argümanlı eski grammar korunur, iki argümanda yalnız literal "0" kabul edilir. Farklı/boş/null flag, fazladan argüman, malformed veya pozitif olmayan ID listesi reddedilir. Duplicate çıkarma ve tüm-listenin fail-closed davranışı, registration/quest/save/scene logic ve diğer upstream v16 değişiklikleri aynı kalır. Nonzero anlamı uydurulmadı.

Önceki Stage5c [raporu](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/experiment/qa-dynamic-register-zero-flag-20261229/docs/teyvat-offline/QA_INAZUMA_DYNAMIC_REGISTER_AUDIT.md) authored restored 200922 action'ında ikinci literal "0" uyumsuzluğunu ve ayrı native server fixture'ında 0/1→1/1 gerçek spawn/partial/last death sonucu kaydetmişti. Bu bulgular eski stage scope; yeni v16 ile aynı gerçek resource scenario tekrar çalıştırılmadı.

### Actual pristine v16 red/green
Verified official release JAR SHA256 `63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5`, mevcut Java21 compiler module ve JUnit. Eski test `RegisterDynamicGroupZeroFlagContractTest.java` blob `f66f140d51af3edcd86cc869dfabf5f88335c525` **birebir**, testler iki tarafta aynı derleme. Üretim overlay compile bir sınıf, exit0 (full Gradle değil).

| Exact prior tests | Pristine | Aday |
|---|---|---|
| preservesOneArgumentGrammar | PASS | PASS |
| acceptsRestoredZeroFlag | FAIL (beklenilen 1, actual 0 uzunluk) | PASS |
| rejectsUnsupportedFlagsAndArities | PASS | PASS |
| malformedGroupListFailsAsAWhole | PASS | PASS |
| 3 pristine NativeQuestContinuationTest controls (Sumeru registration, counted progress, Chasm tag persistence fixture) | 3/3 | 3/3 |

**Baseline6/7 (parser3/4), candidate7/7 (parser4/4)**; genişletilmiş candidate 52/52, 0 fail/skip/abort, 15 containers, 1.982s engine. Önceki 45 pristine reference testi dahil (35 Theater). Literal-zero testinde baseline ilk assertte durdu, ayrı multi-list assertion candidate'da geçti. Bu parser/fixture testidir; native client scene spawn/ölüm/persistence kabulü değildir.

Local logs SHA256: baseline `b0a4041f6b47b5ee40c7dab16d1048a9a750a0930751df635737508ed228b5c4`; candidate `e78cf1b7c2e75c5f028f496125efa2b9a80961638aa2713287cadb28f9516a2e`; production compile empty exit0 `e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855`.

Canlı oyun/kayıt, Mongo, kullanıcı bilgisayarı/interneti, Colab, ücretli hizmet kullanılmadı. Yeni kaynak paketi/game asset indirilmedi; boş kaynak dizinleri ile izole test yapıldı. Pristine referans, main ve çalışan server değiştirilmedi; deployment yok.

## EN
One exact earlier parser hunk transplanted onto pristine v16. Real JUnit red/green against the official untouched v16 JAR: original optional literal "0" grammar rejected, other controls passed. Candidate only accepts the exact literal and retains legacy IDs, malformed list rejection, and all registration logic. The exact prior four-test source was reused; three existing native continuation fixture controls retained. Baseline 6/7, candidate 7/7; expanded 52/52. Prior actual native server fixture belongs to Stage5c, not this v16 run. No native client, actual save, new resource download, full build or deployment. Independent reversible branch only.
