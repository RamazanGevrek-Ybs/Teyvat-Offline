# Father challenge busy admission / Meşgul sahnede birleşik challenge

## Türkçe
QA6 `361c830c75f71339a823f258c0b747e5b1f367ac` ScriptLib blob `d88bcd0c913bbca6187ff5206ff42f97893b69e9` ile test edildi, tam kaynak readback ve cloud kopyası byte-identical. StartFatherChallenge pending father'ı kaldırdıktan sonra sahnedeki mevcut challenge aktif mi bakıyordu. Busy ret, kurulmuş father ve çocuklarını iptal ediyordu. Başka challenge bittikten sonra normal retry için gerekli nesne artık yoktu.

Dar aday yalnız StartFatherChallenge içindeki pending.get / koşullu pending.remove(index,father) sırasını değiştirir. Busy durumda aynı nesne ve çocuklar korunur, aktif challenge değiştirilmez; başarılı admission aynı nesneyi bir kez kaldırır, mevcut start yolunu kullanır. Yeni quest/ödül/veri, force finish veya bütün ScriptLib davranışı yok. Başka concurrent scene start gate'leri ve bütün native challenge script akışı doğrulanmadı; bu yalnızca busy ret yoludur.

Aynı 6 JUnit **5/6→6/6**, 0 atlama, engine 2,181→2,162 sn. Gerçek ScriptLib CreateFatherChallenge/AttachChildChallenge/StartFatherChallenge çağrıları: baseline busy ret sonrasında pending null; aday aynı father ve çocuk inactive halde, eski challenge sürüyor; eski challenge gerçek fail() sonrasında normal retry aynı father/çocuğu başlatıyor. Normal ve unknown controls +3 özgün FatherChallengeTest geçiyor. Gerçek Java kaynaklarında sentetik challenge metadata/sahne ve packet sink; native client, gerçek script varlıkları, save, full Gradle ve deploy yok.

## English
On exact QA6 ScriptLib, StartFatherChallenge removed its pending father before checking whether the scene already had an active challenge. A retryable busy refusal lost the constructed father and attached children. The patch only changes lookup/removal order and conditionally removes the exact pending object after busy admission passes. The old running challenge stays untouched, and the existing normal start path is preserved. No artificial completions, rewards, new metadata, or global concurrency guarantee.

Matched **5/6→6/6**, 0 skipped, engine 2.181→2.162 seconds. Actual Lua-facing Java CreateFatherChallenge/AttachChildChallenge/StartFatherChallenge: pristine busy refusal loses pending, candidate preserves the same inactive father/child; genuine fail() of the first challenge permits the normal retry to start them once. Two additional controls and three upstream FatherChallengeTest cases pass. Synthetic scene and metadata, packet sink. Native scripts/client, save/Mongo, full Gradle and deployment remain unverified.

Source SHA256 `5861a96ad7c6aecf637c64ddac7a579027f925e6174a638012a66f6976a1fde2`.
Test SHA256 `b2f16f5717fed5c445dccfbd877b3bbbf5e03365a9e490d279a3b702bdbd7773`.
Baseline/candidate raw log SHA256 `94d54eada9cac45d87e92a561855869c1eb437faa465a328a7995aaa498d0caf` / `8840a6ecbe07b113d1671c1c274297a2b9c5eb3b3e9c7958dc6f6b164c798a5b`.

Java21, original source hierarchy/root Lombok config, Lombok 1.18.48, QA6 fidelity overlay before official fat JAR SHA256 `63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5`; JUnit standalone6.1.3 and existing ServerResourceFixture/TestWorld/TestPlayers. Same two classes `FatherChallengeBusyAdmissionTest` and `FatherChallengeTest` with/without only new ScriptLib overlay before QA6.
