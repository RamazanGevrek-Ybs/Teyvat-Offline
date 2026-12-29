# Pending suite: exact target comparator / bekleyen aşama yenilemesi

**Tarih:** 30 Aralık 2026 01:11 TRT • **Durum:** bağımsız sunucu aday düzeltmesi, gerçek istemci kabulü bekleniyor.

## Türkçe

Pristine v7.3.0-16 `277606a` ve minimal native-led `5c6b92a` aynı SceneScriptManager kaynak blobunu taşır (`7ab6896c7d7dd8e2fefa8e7e57d08f35c834da30`). `refreshGroup(instance, suiteIndex, ...)` eski suite ban_refresh=true, hedef ban_refresh=false olduğunda bir çağrı bekletir. İlk talep hedefi saklar. İkinci talepte ise **aktif eski suite** kimliği saklanan **hedef suite** ile karşılaştırılıyordu. Hedef farklıysa bu karşılaştırma daima true kalabilir, aynı hedef tekrar istense de geçiş gerçekleşmez.

Tek davranış hunku: `prevSuiteIndex != groupInstance.getTargetSuiteId()` yerine `suiteIndex != groupInstance.getTargetSuiteId()`. İlk çağrı bekletmesi korunur; farklı hedef yeni bekleme alır; normal/banned hedef kontrol yolları değişmez. Global ban_refresh kaldırılmadı. Kaynaklar, varsayılan suite, quest tamamlanma, kayıt veya canlı client değiştirilmedi. Bu, 201309 balonunun gerçek kök nedeni olarak iddia edilmiyor.

### Actual Java differential
Resmî v16 fat JAR (SHA63839d6...), Java21 JUnit6.1.3, synthetic empty SceneSuite fixture and TestWorld. Real `SceneScriptManager.refreshGroup` + real SceneGroupInstance state; only entity add/remove/event boundary doubles count side effects. Static resource directories/config from existing isolated test fixture only; no DB/server/client or resource pack. First old attempt lacked config; resumed with existing synthetic config, no new resources. Java module compiler needed `--add-modules jdk.unsupported` for Lombok; compile actual current source successful (2 classes). No test removed or relaxed.

| Test set | Baseline | Candidate |
|---|---:|---:|
| Exact pristine focused repeat | 3/5 | 5/5 |
| Exact selected minimal118-overlay + same pending fixture, 28 selectors | 119/121 | 121/121 |
| First target request must defer | passed as part of cases | passed |
| Identical target repeat / changed target then repeat | both fail on baseline | both pass |
| ordinary transition, both banned, switch pending→banned | 3/3 | 3/3 |

Combined selection count differs from prior 118+5 (121 due to reused selected bytecode versions), **not** claiming 123. Identical binary classpaths/selector list on both differential sides apart from the candidate manager classes; no other failures. Combined engine baseline 3.656s / candidate2.437s. Targeted test previously compiled in actual source, repeated now. Original fixture did not finish yesterday because setup lacked config; not a production failure.

Logs SHA256:
- pristine baseline 9b33af3f9a1f51e34f08a60d615dff915d61b324dfa57d0c66454810d60443a2
- pristine candidate d34f8d317961055cd96254ec061389fad9d70133eea436f85ca1bce77ef2d259
- combined baseline 3f0bdaaa3cddf22826e418c942f4f4b04673406b83cdf1706a11b9cbb3de0968
- combined candidate a543d1c98b91df06c0cce5574a2126aa895f9e1a4370e29024ec9e5a563bc054

Source candidate SHA256 ff285655d97486bb21e2cf3a72af532cef1005ee4c983e8924ed51b4a8a1f83c; test SHA256 643e9ab372908d68af6ec1a5d74ea4cd19af746f26ef2d676f3439030e6555d2. Separate branch contains one production comparator hunk and five targeted tests. No local PC, existing user save, games or Colab used.

### Native acceptance queued
Find an authorised exact native quest/dungeon group with ban_refresh authored transition; passive trace first/second target and actual active suite, check second transition, nonmatching target and unchanged onetime/other state. Only combine with current escort passive trace after recompiling exact same SceneScriptManager source (class overlap) and rerunning tests. Do not publish misleading full-game percentage. No deployment without separate QA evidence.

## English
One pending-destination comparator defect reproduced in the actual upstream refresh logic (3/5 →5/5 focused; matched broad test selection119/121→121/121). Preserve first-request delay and new-destination delay, unaffected transitions, source architecture. Scene group/client/resource/player-save integration not tested; native escort/stone issues remain separate. Pinned upstream v16 and minimal candidate unchanged outside experimental branch.
