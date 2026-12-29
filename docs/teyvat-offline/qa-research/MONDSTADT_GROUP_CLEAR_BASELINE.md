# Mondstadt main-story baseline / Mondstadt ana hikâye ilk ayrıştırması

Scope: only the three prologue main-story chapters 1001–1003, linked by the pinned ChapterExcel endpoints, MainQuestExcel.chapterId and QuestExcel.mainId; source docs identify Prologue as Mondstadt. No geographic inference from ID digits alone. Counts are journaled finished substeps in these chapter joins, not full region denominators or proof of natural completion.

| Chapter | Begin / end sub ID (metadata) | Simulated done | Forced | Waiting among joined IDs |
|---|---|---:|---:|---:|
| 1001 | 36301 / 31101 | 80 | 0 | 0 |
| 1002 | 37004 / 38406 | 124 | 2 | 0 |
| 1003 | 39705 / 39604 | 52 | 2 | 0 |
| Total | | 256 | 4 | 0 |

All four forced steps have the same explicit finish condition, QUEST_CONTENT_CLEAR_GROUP_MONSTER:
| Sub | Parent | Required group | Local scene 3 script present | Death/spawn hooks observed (static occurrence count) |
|---|---|---|---|---:|
| 37303 | 373 | 133001305 | yes | 0 |
| 38002 | 380 | 133003151 | yes | 10 |
| 39703 | 397 | 133002233 | yes | 8 |
| 38802 | 388 | 133004015 | yes | 0 |

Scripts for 38002 and 39703 contain two group-suite operation call occurrences each. Actual instantiated suite/enemy count, client battle, failure path and outcome not tested. Mere script presence does not establish correctness. 39703/38802 have team-death and unfinished-plot fail conditions, so failed combat/retry must remain tested, not falsely clear quest. Source already queues actual monster death and clear-group events in EntityMonster.onDeath; ContentClearGroupMonster guards event group ID and calls SceneScriptManager.isClearedGroupMonsters. Existing discovery does not simulate live combat and forces these steps after exhausting actions. Root cause may be insufficient harness, not necessarily server bug. Do not make an empty group or direct quest event equal natural combat. Priority: 37303 first (simple script), instantiate target group in isolated fixture, assert visible/live entities, kill with current server path, require event and actual state change only when all required enemies dead; include missing/wrong group, partial & wave transitions as controls. Then other three with suite changes/retry. Real client acceptance deferred until genuine combat path has evidence. No narrative or resources published.

**TR:** Mondstadt'ın ilk üç ana hikâye bölümüne açık veri eşlemesiyle 256 simüle, 4 zorla bitirilen alt görev bulundu. Dördün tamamı grup düşmanlarının temizlenmesine bağlı. Kaynak betikleri yerel pakette var. Test aracının savaş yapamaması gerçek sunucunun bozuk olduğu anlamına gelmez. Gerçek grup oluşumu, doğru düşmanların ölümü, olay aktarımı ve görevin doğal devamını ayrı doğrulayacağız. İlk hedef 37303, ardından dalgalı grup ve başarısızlık/tekrar deneme. Gerçek oynanış yüzdesi henüz hesaplanmadı.
