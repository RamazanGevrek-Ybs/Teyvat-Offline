# Orijinal v16 worktop başlangıç seçenekleri / Pristine v16 authored worktop initial options

## TR
Taban `277606a80aa9816413410ce2c2fc96864e98065c`, üretim commit `c928c9acc54555de53d7beb81a5b6700dd7da3f0`. Dört pristine kaynak blob'u, eski Stage5d pre-fix `92a91d796319e05ef2fb1c10d97eeb38d87b97df` ile **birebir aynı**. Bu nedenle yalnız aşağıdaki dört eski doğrulanmış `f58f3766e7628772cae2677be7aa7eab4dd03049` değişikliğini exact portladık. Upstream v16 değişikliklerinin üzerine yazılan farklı hunk yok, başka Scene/quest/packet değişikliği yok.

| Dosya | Pristine blob | Candidate blob |
|---|---|---|
| EntityGadget.java | 5ba009b0372fb8ad29c7628d4c54de0c3ef18e50 | 1581a05e701daa5696db03a116dedbd87f4945a1 |
| GadgetWorktop.java | 4b1253cc82d8f74c239037f13b5407f73d3556b8 | 334f3a454a1a97f59cdc15180789d803dc3215a6 |
| SceneGadget.java | 463b02586e9cc639d73428dd6a14614fd1e6a881 | adbdeffae2765141f0f3f8c26425649c5ecc2a26 |
| LuaSerializer.java | fae2519c991dccd32a82b1c5399392c542af7739 | dd4f61eec0fce8f2062bb2dbac3487d09146b02a |

Amaç: Lua kaynakça tanımlanan dense pozitif tamsayı worktop init listesini yalnız ilgili bağımsız gadget spawn'ına uygula; yanlış/malformed/named/sparse tabloyu kısmen kurma, runtime silinen seçenekleri sıradan rebuild ile geri getirme, non-worktop nesneye dokunma. Genel dinamik option ekleme/silme semantiğine müdahale yok; eski null GadgetWorktop fixture'sı korunur.

### Gerçek ölçüm
Resmi doğrulanmış v16 release JAR SHA256 `63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5`, Java21 compiler module ve mevcut JUnit/Lombok. Dört exact üretim kaynağı gerçek derlendi (7 class); buna karşı pristine untouched JAR baseline. Yeni çapraz sürüm testi önceki tam testin yalnız adayda mevcut metadata alan/metod kontrolünü çıkartır; aynı gerçek LuaSerializer→EntityGadget→live option set/proto kontrollerini her iki sürümde çalıştırır. Exact eski 5 test ayrıca ayrı olarak adayda çalıştırıldı (pristine'de aday API bulunmadığından exact kaynak orada derlenebilir değildir; başarısız assertion uydurulmadı).

| Cross-version test | Pristine | Aday |
|---|---|---|
| native 1194/1195 metadata gerçek option set/proto | FAIL, [] | PASS |
| silme/rebuild ve fresh spawn | FAIL fresh [] | PASS |
| malformed liste | PASS | PASS |
| sparse/named tablo | PASS | PASS |
| empty/absent/non-worktop | PASS | PASS |
| 6 eski concurrency + 2 parser boolean | 8/8 | 8/8 |

**Red 11/13 (target3/5), green13/13 (target5/5).** Exact eski 5/5 ve önceki45 reference (35 Theater dahil) ile geniş panel 63/63, 0 fail/skip, 17 containers, 3.288s motor. Valid native option ilk test pristine'de live set'te durdu; aday live+protobuf aşamalarını tamamladı. Fresh spawn testi yanlış ilk durumu açıkça saptar.

Eski Stage5e gerçek Natlan source-resource izole sunucu fixture'ında (500106/107/108 ve 3 yanlış option kontrolü) doğrulanan bulgular [önceki raporda](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/c3d6f8bb47d1281e3de3c0d3e86e2cfa1572d691/docs/teyvat-offline/qa-research/NATIVE_WORKTOP_INITIAL_OPTIONS.md). Yeni pristine v16 adayında aynı gerçek resource chain/native client/save veya reload tekrarlanmadı; önceki dört missing-suite uyarısı giderilmiş diye sunulmaz. Bu çalışmada hiçbir real scene resource/client indirilmedi, canlı server/DB/save çalıştırılmadı. Tam Gradle build değil; test-only overlay. Kullanıcı PC, internet, Colab veya ücretli hizmet kullanılmadı, deployment yok.

Exact source test hashes: prior `7c007a1390683e2ca5d7804f0f1cc9bc04ea4e9c`; cross-version `f17d9e1e25c8d339e6f5a816be31d4595f55d8b9`.
Local log SHA256 baseline `cc731561c8d3e6dbba5c141374e696924ae37febafeab974e887e08cc4cae9e0`, expanded candidate `a7615754817fb9fa6652ded50cb6141c327739b73b03f95d8eec92594ec8925d`, production compile `85edce5644ac184fa5af53b19f6f2e3cb80588884ce4482e4ef02cdc0b09e470`.

## EN
All four original v16 files are byte-identical to the previous pre-fix base, permitting an exact four-file port (not a broader integration). A cross-version equivalent fixture checks behavior without candidate-only fields, so it can compile against the original binary and genuinely reproduce the missing options. Baseline 11/13 -> candidate 13/13, including all eight existing parser/concurrency controls. The exact prior five tests passed separately, and expanded 63/63 passed against the existing official v16 JAR with the isolated four-file compiled overlay. Valid metadata populates live and protocol options; invalid/sparse lists remain fail-closed, and rebuild/deletion semantics are retained. Native v16 scene resources, actual game client or save/reload were not tested. Previous Stage5e evidence is prior scope, not updated native evidence. No game assets, live save, production deployment, user computer or paid service involved.
