# Home sow + bundle merge / Ev ekim ve çoklu hasat birleşimi

## Türkçe

QA4 `d68cb50bfd9defda19744c8c572148197b867673` kaynağı temel alındı. HomeFarm blob 97821cf91cffb44e9a241233fb2427953881826a pristine ile birebir; GameHome blob c90d67c1ead783369daf9b218b2428504c97ab19 fidelity kopyasıyla birebir. Ekim kabulü (`b9b3baa37606ce186b9c5e0513602547037c969f`) ve hasat noktası kalıcılığı (`07eaf345c7331723a2535bcc44c09d09ac60b8ca`) yalnız HomeFarm'da kesişiyor; ayrı ekim/checkSeed bölümü ve ayrı hasat/callback/render bölümü bir arada korundu. HomeCrop ve EntityHomeCrop tam önceki dosyalar; GameHome kaynak değiştirilmedi.

Özgün kök `lombok.config` ve `game/home/lombok.config` korunarak gerçek paket ağacında Java21/Lombok derlendi. QA4 classpath'in önünde fidelity GameHome kullanılarak aynı 13 gameplay testi orijinal **8/13**, birleşik aday **13/13**, ayrıca **2/2 gerçek Morphia BSON codec** testi geçti; adayın toplamı 15/15, 0 atlama. Engine süreleri baseline 1,604s ve aday 2,263s (aday +2 test). Önceki 3 ekim ve 2 hasat kırmızısı düzeldi; dört özgün HomeCropTest ve dört normal/tekrar/geometry kontrolü korundu. Kısmi hasat noktalarının BSON alanı bulunmayan eski belgeyle geriye uyumu ve GameHome içindeki nested receipt round-trip gerçek MorphiaDocuments codec ile doğrulandı. Loopback port1 yalnız codec datastore oluşturmak için kullanıldı; Mongo sunucusu, sorgu, index veya save yazımı yok. Pinned resource point sırası değişirse migration gereklidir; bozuk eski kayıt onarımı, çoklu DB yazısı atomikliği, native istemci ve gerçek oyun verileri doğrulanmadı. Deployment yok.

## English

Based on exact QA4 `d68cb50bfd9defda19744c8c572148197b867673`. The independently tested sow-admission and bundle-harvest changes touch disjoint HomeFarm sections, and both are preserved; HomeCrop/EntityHomeCrop match the previous experiment, no GameHome source edits. Compile the unchanged GameHome and changed sources in the real package hierarchy preserving root and home lombok.config, not flat temporary source paths.

Matched gameplay panel **8/13→13/13**, plus 2 additional production-config Morphia BSON codec checks: **15/15 total candidate**, none skipped. Engine time 1.604s vs 2.263s (candidate includes the 2 extra tests). The five previous failures reproduce on QA4 with faithful GameHome and resolve in the merged candidate. Codec checks prove old crop documents without the field decode and nested GameHome receipts round-trip. No running Mongo, query/index/save write, actual game asset, native client or deployment. Future changed authored bundle ordering still requires compatibility review and prior incomplete records cannot be retroactively inferred; no database transaction guarantee.

Official JAR SHA256 `63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5`.
Merged HomeFarm SHA256 `28a68de11d281d73d8c06024cdb7ed0c8f2638db394c0d2af45d54e1d0b7f676`.
HomeCrop SHA256 `875ef3e565a7681e917ad0ea19d3d5a2a78c2ed21fb87f4d079b522a80b815ce`; EntityHomeCrop SHA256 `40d4e00a930a5e31fd730146b2dd5a29efe5629dde0d9330679188903752f6ac`.
Baseline/candidate raw logs SHA256 `51514e846de3d03c7dc764d96e16518302bb3c99a7b148128789aa9f3f6b0` / `5ff730427420656f95000eff377a7870cb53fdd1b8c7acba1921c5894208cb4e`.

Reproduction: Java21, Lombok1.18.48, JUnit standalone6.1.3, exact QA4 overlay before official v16 JAR; fidelity GameHome with original configs before QA4 in both panels. Compile merged three farm sources + unchanged GameHome in hierarchical source tree. Select `HomeSowAdmissionTest`, `HomeBundleHarvestTest`, `HomeCropTest`. Add candidate-only `HomeCropBsonCompatibilityTest`; compiled existing test fixture `ServerResourceFixture`, `TestPlayers`, `MorphiaDocuments`.
