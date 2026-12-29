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

## 16:35 TRT — Four focused server fixtures / Dört hedefli gerçek sunucu testi
| sub | actual focused mechanism outcome | production need |
|---|---|---|
|37303| seeded spawn + actual final death verified | no new change |
|38002| seeded predecessor, simulated plot & explicit scene gate; successor auto-start and actual death verified | no new change |
|39703| normal suite2 deaths verified; simulated failure with actual rollback/refresh initially 2/3 enemies; refined candidate 3/3 and correct deaths | scoped retry fix |
|38802| cold predecessor refresh false; candidate actually spawns 3, 2 partial and final success; repeated refresh no dupes | cold group refresh fix |
4/4 focused server mechanisms now have positive evidence, **not** four naturally played client steps, and not complete Mondstadt. Newly verified server-side progression is distinct from prior discovery classifications (do not rewrite baseline journal). [37303](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/23b7be2d24b0e5905ae4cf63ef5100a199e0e7b1/docs/teyvat-offline/qa-research/MONDSTADT_GROUP_CLEAR_REAL_FIXTURE.md), [38002](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/c25202edef426a1f35529df7ab3fc811411d4994/docs/teyvat-offline/qa-research/MONDSTADT_NOTIFY_GROUP_REAL_FIXTURE.md), [39703](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/ae9b663d1130c9c4c5316edf2b81eb75e31a46e6/docs/teyvat-offline/qa-research/STORY_RETRY_BATTLE_SUITE_REAL_JUNIT.md), [38802](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/3ec57c0622c70d80f399eb828cacbddff48018e7/docs/teyvat-offline/qa-research/STORY_COLD_GROUP_REFRESH_REAL_JUNIT.md). Client and strict trial-login blocker 30602 open. Next combine candidates carefully, verify exact saved code, co-test and later region-specific cases. No production deployment.
