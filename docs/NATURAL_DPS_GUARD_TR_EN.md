# Natural profile QA-tool isolation / doğal profil test komutu izolasyonu

**Experimental candidate; no deployment.** Exact combined QA4 base d68cb50bfd9defda19744c8c572148197b867673, upstream DPSMeter.java blob 6c01ffb25640a28bd0def140e531eb6510c9f2cd. Cloud CPU fixture only; no actual player, live scene, database, client, resource download, payment, secret or local device used.

## TR

DPSMeter açıkça bir test aracı olmasına rağmen önek olmadan sohbet üzerinden doğrudan çağrılıyor; bu yol CommandMap'deki kalıcı profil GM engelini kullanmıyor. Başlatma fonksiyonunun test hedefi oluşturup takımın ölü üyelerini dirilttiği, HP ve enerji doldurduğu kaynakta açıktır. Bu kolaylık doğal kalıcı hesapta yetkisiz savaş/ilerleme avantajıdır.

Düzeltme yalnız NaturalProfilePolicy tarafından kapsanan kalıcı ve izole doğal QA profillerinde sohbet üzerinden test yakalamayı ve doğrudan start/stop girişlerini engeller. Sohbet metni normal metin olarak kalabilir; test sahnesine veya takıma erişilmez. Normal QA/default profili ve olağan savaş, iyileşme, enerji, ödül veya görev mekanikleri değişmez. Var olan test kayıtları silinmez.

## EN

DPSMeter is a testing facility whose prefix-free chat dispatcher bypasses CommandMap authorization. Its start path spawns test targets and resets the team by reviving, healing, and refilling energy. The candidate therefore guards chat dispatch and the public start/stop entrypoints using NaturalProfilePolicy.enabled(), covering both permanent and isolated natural QA profiles. Ordinary QA/default behavior is unchanged. No legitimate combat, healing, energy, quest, or reward path is edited.

## Evidence / Kanıt

Java 21 compile passed against exact combined QA4 artifact and bundled upstream dependencies. Actual DPSMeter entrypoint fixtures verify that natural chat does not consume the message or access the scene, natural QA direct APIs return before scene access or feedback, and ordinary QA retains command routing through the native missing-monster-data response and stop response. Baseline 1/3 -> candidate 3/3. Regression: 37/37 including NaturalProfilePolicyTest and CommandMapParsingTest. No full combat DPS simulation or real client claim; ordinary missing-data response is a deliberately isolated fixture. No live deployment.
156d8ed0c2cdf33cece43fbca3e267d409d57220907ed9fe5d6f97cd484002f1  v16-natural-dps-guard-20261230/baseline.log
98fecb5fd71d03f88354b4506ae1b063c087c2aac54130bb7840664a38f4aad5  v16-natural-dps-guard-20261230/candidate.log
ce0086008b2d3085a23541ac4857c92405b326e7158cd6f6765b318727043e62  v16-natural-dps-guard-20261230/regression.log
