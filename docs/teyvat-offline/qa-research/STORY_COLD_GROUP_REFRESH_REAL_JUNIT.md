# Cold quest-group refresh defect / Yüklenmemiş görev savaş grubu düzeltmesi

29 Dec 2026 16:25 TRT. From actual Story Walk forced target 38802, inspected authorized pinned 7.3.0 metadata. Predecessor 38801 explicitly executes QUEST_EXEC_REFRESH_GROUP_MONSTER with group133004015; target clear condition references same group. Three authored monsters 17/18/19, default suite empty, no wave triggers. This is why simply loading the group yields zero monsters and a raw clear predicate true, **not** a legitimate completed battle. 

Actual separate server fixture, never real account. Existing real World.addPlayer, Scene and server systems; no client/listener. Explicit seeded predecessor/target starts and actual configured predecessor exec; no direct clear event, no forced target finish. Baseline first incomplete fixture loaded empty suite; recorded exit1. Second baseline executes exact configured action while target group unloaded: cold refresh false, group absent. Explicit loaded-group control followed by actual refresh spawns three. Wrong target rejected. Real Scene.killEntity for each and quest barrier: deaths1/2 keep quest UNFINISHED, 3rd transitions FINISHED. Final baseline assertion cold must work fails, JUnit **0/1**, 14,853ms. Thus actual cold-load bug in quest action, not simply a missing test method.

Narrow source change: ExecRefreshGroupMonster uses actual scene's authored-group load path (like refreshGroupSuite) only when target instance absent, guards invalid/unknown/uninitialized input; does not change shared boss refresh method, packet numbers, quest completion, script data, or rewards. [Production code 9d73fd3](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/tree/9d73fd3db8876c07c895ce7c9dc40df6991122f9).
Exact same real test fixture, new physical QA Mongo loopback27035, only compiled candidate class before base on classpath:
- cold refresh **true**, three actual living entities; clear predicate false.
- death1 and death2 PARTIAL_WAVE_OBSERVED, quest UNFINISHED; alive2→1, clear false.
- death3 PASS_SERVER_DEATH_TRANSITION, quest FINISHED, dead configs17/18/19, living0, clear true.
- JUnit **1/1**, 14,187ms, exit0. Observer labels server death transition only, not client combat damage or naturally traversed quest chain.
- Remaining controls repeat refresh and malformed arguments; real-client plot/scene transition and actual quest progress acceptance deferred. No deployment.

**TR:** 38801 biterken çalışması gereken düşman oluşturma eylemi, grup önceden yüklenmemişse boşa dönüyordu. Gerçek sunucu ve yerel kaynakla hatayı yeniden ürettim; dar düzeltmeden sonra üç düşman gerçek sahnede oluştu. İlk ikisini öldürmek görevi bitirmedi, üçüncü ölünce gerçek sunucu olay zinciri doğru biçimde görevi tamamladı. Aynı test 0/1→1/1. Gerçek oyuncu hesabı değil, başlangıcı hazırlanmış sentetik fixture; doğal oynanış ve istemci kontrolü henüz yok. 

## Additional real regression / Ek gerçek regresyon (16:26 TRT)
New fresh physical test DB, candidate unchanged. Repeat refresh while all three alive preserves exact existing entity/config IDs (no duplicate). Four invalid controls (negative, nonnumeric, empty params, null quest) return false and preserve existing entities. Wrong target still blocked, 2 partial deaths UNFINISHED and final death FINISHED. Explicit cold refresh succeeds. Expanded JUnit 1/1, exit 0; source 863339e. No claim covering unknown valid ID, concurrent refresh, save/relogin or real client. No production deployment.
