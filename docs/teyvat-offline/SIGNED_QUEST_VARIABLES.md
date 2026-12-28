# Signed quest-variable acceptance / İşaretli görev değişkenlerinde kabul koşulları

## English

Reference: Stage 3 install candidate `62d678fb030e5f11e7d9eeabf2ffb57e197c4bd3`. No proprietary resources, actual client or personal saves used.

**Defect:** `BaseConditionQuestVar` used -1 for an absent parent and -2 for a missing slot and rejected *every* negative value before comparing. Yet `GameMainQuest.setQuestVar`, `incQuestVar`, `decQuestVar` and the native SET/DEC execution handlers manipulate signed integers without clamping. Finish conditions already compare signed values in `ContentQuestVarEqual.matches`. Thus a perfectly valid current value -1 or -2 (or any negative) can never satisfy the corresponding accept equality, less-than, or greater-than threshold. A null/short authored parameter list could also throw instead of returning false.

**Repair:** test parameter count and actual parent/slot presence explicitly; an optional value distinguishes absence from valid signed state. Preserve the existing protected lookup signature for extensions and existing comparison subclasses. This does not start a task directly, skip a prerequisite, or fabricate game data; it allows only the authored comparator to decide.

**Reproduction:** `SignedQuestVariableConditionTest` builds an invented parent using actual `GameMainQuest` variable storage/set/decrement and real acceptance handlers. Negative equality, negative less-than and negative greater-than (compared against another negative), absent parents/invalid slots, and malformed definitions are covered.

```sh
./gradlew test -PskipHandbook=1 -PexcludeTags=integration,pending73 --tests '*SignedQuestVariableConditionTest'
```

**Live-game pending:** no claim that a specific 7.3 quest currently requires negative variables without authorized quest data. Once actual permitted data is available, verify native writes and comparator acceptance on the relevant quest, including save/relog.

## Türkçe

**Sorun:** görev kabul koşullarında -1 (ana görev bulunamadı) ve -2 (değişken yuvası yok) sinyal olarak kullanılıyordu; kod tüm negatif değerleri reddediyordu. Oysa SET/DEC işlemleri tam sayı değişkenlerini negatif değerlere indirebiliyor. Böyle bir değer eşitlik, küçüklük veya başka negatife göre büyüklük koşulunu sağlaması gerektiğinde görev başlayamıyordu. Eksik/bozuk parametre de hata fırlatabiliyordu.

**Düzeltme:** önce ana görev/yuva ve parametre varlığını doğrula; gerçek işaretli değeri eksik veriyle karıştırma. Yerel kabul kıyaslayıcıları aynen korunuyor; zorla görev açma/atlama yapılmıyor. Gerçek oyunda bu durumun hangi görevde bulunduğu henüz doğrulanmadı. Testler tamamen sentetik veriyle gerçek değişken saklama ve kabul işleyicilerini kullanıyor.

## Measurement / Ölçüm

Same fixtures, original source: **0/3 pass**; patched source: **3/3 pass**, zero failures/errors/skips in this test class. Measured in the Stage 4 combined cloud run; other work items have independent test results. [Sanitized per-case evidence](signed-quest-variable-results.json).

Aynı sentetik testler, önce **0/3**, sonra **3/3 başarılı**. Bu test sınıfında hata/atlama yok; gerçek oyun testi değildir.
