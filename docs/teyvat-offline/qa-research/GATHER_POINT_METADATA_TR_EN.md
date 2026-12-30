# GatherPoint metadata admission / Toplama noktası veri kabulü (30 Dec 2026)

**Status / Durum:** Source and synthetic server fixture differential verified. Native client and installed-resource frequency unknown; not deployed. / Kaynak ve sentetik sunucu fixture fark testi doğrulandı. Gerçek istemci ve kurulu kaynakta görülme sıklığı bilinmiyor; kurulum yapılmadı.

## TR

Kök neden: SceneScriptManager.createGadget(), EntityGadget.buildContent() yoluyla GatherPoint oluşturur. GadgetGatherPoint, pointType anahtarına karşılık GatherExcel satırı olmayan durumda doğrudan getGadgetId() çağırıyor. Çocuk gadget satırı eksikken EntityGadget kurucusu başka NPE üretiyor. Eksik/0 eşya kimliğiyle çocuk görünür hâle gelebiliyor; daha sonradan silinen eşya kaydı ise eski protokolde hâlâ ödül gösteriyor ve GameItem kurucusu hata veriyor. Bu kusurlar gerçek Java sınıflarında yeniden üretildi; belirli gerçek dünya konumunda oyuncunun gördüğü hata olduğunu ileri sürmüyoruz.

Dar düzeltme: yalnızca GadgetGatherPoint. Yetkili exact GatherData, geçerli pozitif gadget/item kimliği ve iki metadata satırı yoksa çocuk oluşturma, F etkileşim ve ödül proto bilgisi kapalı; açık tanı kaydı. Sonradan kayıp item metadata ise etkileşim ve ödül reklamı reddediliyor. Başarılı normal hasat, envanter reddi sonrası yeniden deneme, tek hasat ve misafir yasağı kontrolü korundu. Veri tahmini, uydurma ödül, otomatik quest tamamlama veya başka kaynak değişikliği yok. Tam sahne çağrısı, gerçek envanter DB, cooldown/persistence ve native F-prompt henüz test edilmedi; fixture yalnızca çocuk kayıt sınırını ve envanter admission sonucunu kaydeder. Kaynak dosya pristine 277606a ile f0e3069 birleşik QA adayında aynıdır (Git blob 1ed740705b219dce348c31e34a6be5b6e7dc3719).

| Panel | Önce | Sonra |
|---|---:|---:|
| Pristine v16 + yeni fixtür | 2/8 | 8/8 |
| f0e3069 + mevcut iki toplama regresyonu | 10/17 | 16/17 |
| Sonraki panel + ayrı önceden yapılmış exact-gadget refresh öncelik düzeltmesi | - | 17/17 |

Son panelin tek kalan hatası bir önceki ayrı refresh-precedence çalışmasıdır; burada ikinci üretim dosyası değiştirilmedi. Ortak hata exactGadgetBeatsEarlierValidItemFallback (999900 yerine 999932). Üçüncü panel bu önceki aday sınıfı da classpath'e koyar. Pristine final 650/1000 ms ve birleşik final 986/548 ms; birlikte 700 ms JUnit süreleri, oyun performansı değildir. Başlangıç fixture'ında eksik GameSession nedeniyle her iki taraf 0/6 çıktı; fixture düzeltildi, nihai aynı fixture ile her iki taraf yeniden koşuldu.

Gerçek QA: ayrı QA hesabında exact geçerli bir GatherPoint örneği seç; 1x F ile ödül miktarı ve tek quest credit, dolu envanter retry, sahneden uzaklaşma/yeniden geliş, cooldown sonrası yeniden doğma ve yeniden giriş kontrolü. Metadata eksikliği varsa tanı ve diğer sahne nesnelerinin yüklenmesini kontrol et; yapay eksiklik yaratmak için gerçek kaynakları değiştirme. Native kabul olmadan kurulu kaynaklar veya gerçek oyun düzelmiş sayılmaz.

## EN

The exact point-type gather row was dereferenced before validation. A missing child gadget row also failed inside its real EntityGadget constructor; malformed or absent item rows could create an unpayable child, advertise a reward, or throw while constructing GameItem on interaction. The narrow guard suppresses children and reward advertisement for incomplete authoring, rejects unpayable interaction without credit, and emits a diagnostic. Normal valid mapping, failed inventory admission/retry, exactly one accepted interaction and guest denial remain intact. No synthetic loot or quest completion. The fixture uses actual EntityGadget.buildContent, GadgetGatherPoint.onBuildProto/onInteract and GameItem construction; scene registration and inventory admission are instrumented boundaries, not actual Mongo, native combat or full scene load. Counts/timing above are server tests only. The one pre-existing refresh-precedence red remains unless the previous independent fix is included. Native acceptance remains pending, no installed resource occurrence proven, no deployment.

## Reproducibility

Pinned upstream v16 asset SHA256: 63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5.
Pinned f0e3069 combined overlay SHA256: e36e339a09906c773268d9251659e57e2d9710270bf48567510101a2b8d1a1ae.
Java 21, JUnit platform standalone 6.1.3. Compile with javac (or java --add-modules jdk.unsupported -m jdk.compiler/com.sun.tools.javac.Main), -proc:none, upstream jar + JUnit + existing test fixture classes. Run the focused class in the project's normal test harness, or a bootstrap launcher that initializes Grasscutter before JUnit (isolated directory with empty resources/BinOutput and ExcelBinOutput). Candidate classes precede pinned runtime and add separate overlay only for combined panel. Standard project command in a fully provisioned checkout: `./gradlew test --tests '*GatherPointMetadataGuardTest' --tests '*GatherInteractHelperTest' --tests '*GatherRefreshPrecedenceTest'` (last test belongs to separate previous candidate). Full Gradle not executed here.

No user PC, save, external game resources, Colab, client or live networking used for these tests.
