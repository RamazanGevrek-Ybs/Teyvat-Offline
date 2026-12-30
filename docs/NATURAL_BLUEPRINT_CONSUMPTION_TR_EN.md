# Natural combine-diagram consumption / doğal tarif diyagramı tüketimi

**QA candidate only; no deployment.** Exact QA7 parent 8a2603a62ecb72cc22a6dd4b5a3f4920ee20e2cc, InventorySystem.java blob 1c47659a31790367fcb7b538a9ccc215070b08fa and explicit ItemUseUnlockCombine.java blob 0f473c7a28bfc301e3ed76dafb60ab13666acf28. Original hierarchy/root lombok.config retained. Cloud CPU fixture only; no client, real player, database, payment, credentials, local computer, or resource downloads.

## TR

Kampanya/keşif/alışverişten edinilebilecek açık bir combine diyagramı kullanma eyleminde InventorySystem önce useItemDirect'i çalıştırır, sonra envanterdeki kaynağı tüketir; postUseItem dönüşünü dikkate almaz. ItemUseUnlockCombine.useItem koşulsuz true döner; sonradan gerçek CombineManger.unlockCombineDiagram daha önce öğrenilmiş hedef için false döndürür. Eksik hedef satırı da yeni bir bilinmeyen kimliğin öğrenilmesine yol açabilir. Çoklu kullanımda ek diyagramlar boşa tüketilebilir. Opsiyonel başka kullanma eylemi başarılıysa OR zinciri de tüketimi başlatır.

Bu dar doğal-profil koruması yalnız envanterden **açık ITEM_USE_UNLOCK_COMBINE eylemi** ile kullanılan öğelerde ve herhangi bir kullanma eylemi veya tüketim gerçekleşmeden önce çalışır. Kaynak mevcut geçerli tarife açıkça işaret etmeli, oyuncu tarifi henüz öğrenmemiş olmalı ve sayı tam bir olmalı. Aksi halde mevcut başarısız UseItem yanıtı döner; öğenin sayısı ve öğrenme kaydı korunur, başka eylem çalışmaz. Geçerli yeni tarif bir diyagram tüketip normal mevcut öğrenme yoluna devam eder. Normal QA/default, use-on-gain/direct efektleri, genel tarif görünürlüğü ve açılma dağılımı değişmedi.

Bu **genel tarif sahipliği düzeltmesi değildir**. Yetkili 7.3 Combine/Material/Compound Excel kaynakları cloud ortamında mevcut olmadığından isDefaultShow anlamı, hangi tariflerin AR ile/hangi tariflerin diyagramla açıldığı ve normal küresel tarif erişimi burada değiştirilmedi. Çoklu eylemli gerçek resource verisi ve doğal edinim akışı ayrıca incelenmeli; kayıt/DB çökmesi ve dış eşzamanlı öğrenme yolu doğrulanmadı. Bilinmeyen tarifi öğrenilmiş saymak veya bir öğeyi tüketerek başarısız sonucu gizlemek yoktur.

## EN

The explicit combine diagram use operation previously succeeded unconditionally; InventorySystem consumed the source item and ignored the post-use result, while the actual unlock method returns false for duplicates. Invalid recipe IDs can be added and bulk consumption can waste extra diagrams. A multi-action item's OR aggregation could also consume it despite a failed unlock.

Natural permanent and isolated natural QA inventory uses now preflight only explicit ItemUseUnlockCombine actions before any use effect or removal. The target must exist in the current recipe data, be unlearned and the count must be exactly one. Invalid, duplicate or bulk requests return the existing failure response without changing stock or learned set or executing other effects. A valid new diagram still consumes one and uses the existing unlock path. Default QA, use-on-gain effects and global recipe unlock/catalog semantics are unchanged. No inference about isDefaultShow or native blueprint acquisition/distribution; actual resource and live client acceptance remain pending, as do DB durability and potential concurrent external unlocks.

## Evidence / Kanıt

- Exact full-fidelity QA7 overlay + upstream JAR, Java21 compile, original root lombok.config retained. One production preflight hunk.
- Actual UseItemReq packet handler, real InventorySystem and real Inventory stock/learned set with synthetic ItemData and CombineData rows declaring the explicit unlock operation.
- Baseline 1/6 -> candidate 6/6. Controls: duplicate retention, missing target no invention, duplicate multi-action no secondary material, valid single learning/consumption then retained duplicate, bulk refusal, ordinary QA behavior preserved.
- 43/43 combined selected inventory reward admission, combine output authority, combine request failure and item-giving regressions.
- Fixture persistence workers may log missing Mongo datastore, which is expected in this isolated CPU test; no real database or native resource/client proof. Verify authorized native diagram acquisition and use, relog/upgrade and actual stock retention before deployment.
7591349ccf59bc4f5b8fbcc14a14ed8f5147f9bb9bf7179760a245204b0a2171  v16-natural-blueprint-consumption-20261230/baseline.log
d465ff1e20b52fb4c3d65c128015777a71726f227a18ab189b4e82e97688e14b  v16-natural-blueprint-consumption-20261230/candidate.log
fc51d81da3fa774cd24ef029a228c433c253225262989d16b256e71e26f70d50  v16-natural-blueprint-consumption-20261230/regression.log
