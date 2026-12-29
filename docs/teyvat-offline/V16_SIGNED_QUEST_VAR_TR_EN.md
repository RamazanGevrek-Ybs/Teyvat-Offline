# Signed quest variable minimal v16 port / İşaretli görev değişkeni dar v16 düzeltmesi

Pristine upstream v7.3.0-16 commit 277606a, official release JAR SHA256 63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5. This is an independently isolated upstream-first candidate, no deployment, no assets, no save/DB, no client. Existing Stage4 source patch exact blob 4c988ea8104f716c48356ba867e59a49de3f148b retained because the original v16 reproduces the defect. Only BaseConditionQuestVar production source differs. No scene/token/dungeon gates, no changes to Theater.

Cloud Java 21 actual server classes, synthetic fixture with empty directories and no resource loading:
- Original v16: **1/4** passed, 3 failed (negative value rejected; missing/invalid slot control includes valid negative rejected; malformed condition null array produced NPE). Positive/zero control passed.
- Candidate: **4/4** passed, 0 failed, 0 skipped. Same unchanged prior 3 tests plus an additional zero/positive control; baseline 2843 ms, candidate 3094 ms. No assertion removed.
- Exact compiled candidate class SHA256 45b99ea3d2991760d755e54b3dddc99d236e9dd8ae3eb6e3d1eb7e45969670df; test source SHA256 1cc5b3184ae9a9b8c010cdf8095f94a7ec87c19c5e316d8680857c2f9b4000a6.

TR: Saf v16 negatif geçerli görev değişkenine hata gibi davranıyor ve bozuk parametre null olduğunda istisna çıkarıyor. Üç eski test orijinal sürümde başarısız, ek normal 0/pozitif kontrol başarılı. Sadece ilgili dar kaynak düzeltmesini derleyip aynı gerçek Java sınıflarıyla 4/4 doğruladım. Gerçek istemci veya doğal hikâye ilerlemesi değil; kaynak adayının güvenli bağımsız test kanıtıdır. Sonraki aşama: diğer küçük mekanik portları ayrı red/green, sonra birleşik regression. Eski dallar ve kayıtlar korunur.
