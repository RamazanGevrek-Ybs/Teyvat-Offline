# Personal scene door quest admission / Kişisel sahne kapısında görev kilidi

30 Dec 2026 — actual server packet fixture, not deployed, native client acceptance pending.

## TR

Native server'da ExecLockPoint üç mevcut görev action'ı ile point force lock / map hide / unhide ayarlarını doğrudan PlayerProgressManager'da tutuyor. Ordinary teleport ve waypoint unlock handler'ları bu explicit scene/point state'lerini denetliyor. Ancak PersonalSceneJumpReq doğru authored PersonalSceneJumpPoint, hedef ve world kontrolü yaptıktan sonra aynı explicit quest lock/hide kontrolünü atlıyordu. Gerçek ExecLockPoint LOCK/HIDE action ve gerçek PersonalSceneJumpReq handler fixture'ında, kilitli/gizli kapı için RET_SUCC=0 ve transfer gerçekleşiyordu. Kaydedilmiş activation bulunan ve sonra görev tarafından kilitlenen kapıda da aynı. Bu server kabul tutarsızlığı belirli gerçek native 7.3 kapısının kullanıcıda yaşanmış hata olduğunu göstermez. Synthetic door metadata ve transfer kayıt sınırı kullanıldı; gerçek görev tamamlanmadı.

Dar düzeltme: kaynak sceneId/pointId için mevcut `isScenePointForceLocked` ve `isScenePointHidden` predikatları eklenir. Kapı kilitli/gizliyse mevcut RET_ENTER_SCENE_FAIL=505, transfer yok, origin/destination prevScene ve save state değiştirilmez. Unhide/lock removal sonrası normal kapı davranışı geri gelir. Aynı pointId başka scene'de kilitli/gizliyse bu kapıyı etkilemez. Unrealistic static unlock şartı eklenmedi: upstream WorldInteractionRegressionTest, `unlocked:true` özelliği olmayan authorized normal PersonalSceneJumpPoint'i zaten kabul eder. Bu davranış aynen korundu. Quest lock/unhide değişikliklerinin kendisine, save, reward, scene transfer machinery, proximity veya native game protocol alanlarına müdahale yok. Eşzamanlı lock/transfer transaction garantisi iddia edilmez.

| Test paneli | Önce | Sonra |
|---|---:|---:|
| 7 yeni actual handler fixture | 4/7 | 7/7 |
| Pristine + 20 önceki door/waypoint/visibility testleri | 24/27 | 27/27 |
| Candidate5 exact overlay + aynı panel | 24/27 | 27/27 |

Üç kırmızı: gerçek quest LOCK'dan sonra kapı transferi, actual quest HIDE'dan sonra kapı transferi, saved activation'ın sonradan gelen lock'u bypass etmesi. Yeni fixture actual ExecLockPoint execute, PlayerProgressManager, real request/response decode, recorded TestWorld transfer sınırı ve flags içerir; DB, gerçek client ve sahne loader yok. Kontroller her iki koşulda başarılı: başka scene'deki aynı id, static unlocked flag olmayan normal kapı, invalid point id/non-door, transfer failure, önceki hidden waypoint/door snapshot. JUnit süreleri pristine 796→680ms, candidate5 502→770ms; oyun FPS değil.

Native kabul: izole QA profili ve gerçek kaynakta explicit quest lock/hide uygulanmış geçerli building door; native UI ve F interaction kapı red/accept, unhide/reveal sonrası doğal geçiş, source/destination sahne kimliği ve save reload/geri çıkış kontrolü. Hiçbir gerçek quest state elle değiştirilmeden. Normal açık building door, ordinary teleport ve native quest progression kontrolü. Native veri ve istemci kabulü henüz yapılmadı.

## EN

The native quest actions already maintain explicit scene/point lock and hidden state. Ordinary teleport/activation honors them, while PersonalSceneJumpReq admitted an authored building door despite either restriction. Actual quest LOCK/HIDE execution followed by real server packet handling reproduced successful unauthorized transfer in the synthetic fixture. The candidate adds only the existing explicit checks with current scene identity and existing failure response; no new static unlock or proximity gate, no quest/reward/save changes. Existing upstream valid personal door fixture without a static unlocked flag remains accepted. Actual UNHIDE restores normal entry; saved activation cannot bypass explicit lock, other scene same id remains independent, invalid and failed transfer controls unchanged. Transfer captured at TestWorld boundary, not native client or real persistence. 27/27 matched regression tests pass in pristine and candidate5 after correction.

## Reproduce

Handler source Git blob 0cda79f51d3f9e311e6b41f72a4094762342783b matches upstream 277606a80aa9816413410ce2c2fc96864e98065c and candidate5 8c1c5714a8dfaffd9b14928fc7d207dd891dd0f7. Candidate SHA256 f42276782be7f903e04236d36a9bd035a58c7d03d59ab326aab9bde08e8b4f33. Pinned upstream JAR SHA256 63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5; candidate5 overlay SHA256 e952b8cedf4597919a0f44c30f110f195c0a263d5dd87b082e51c343ce38811d. Java21, JUnit6.1.3; compiler java --add-modules jdk.unsupported -m jdk.compiler/com.sun.tools.javac.Main -proc:none against pinned jar, existing test fixtures. Actual selectors: PersonalDoorQuestGateTest; WorldInteractionRegressionTest#failedPersonalPortalLeavesItsOriginIntactAndAlwaysAnswersTheRequest and #waypointTransferUsesItsPositionWhenTheSlipCheckpointHasAZeroDestination; PacketGetScenePointRspOpenDoorTest; HiddenWaypointVisibilityTest. Fully provisioned Gradle can select same tests; full Gradle not run. No protected resources, user PC/save, Colab or native client.
