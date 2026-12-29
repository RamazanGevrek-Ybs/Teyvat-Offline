# Gerçek istemci toplu kabul testi kuyruğu / Native acceptance queue

**30 Aralık 2026 01:12 TRT** · kullanıcı 5× hızla toplu test yapmak istediğini, ancak geliştirmeyi bekletmememizi söyledi. Bu liste spoiler içermez; teknik ID'ler kullanır. Önce bulut sunucu testleri, sonra gerçek istemci yalnız gerekli olduğu zaman. 1× kontrol olmadan hızlandırmaya özgü sonucu normal oyun bug'ı sayma. Test destekleri (ATK, stamina, item) ve doğal oynanış ayrı; görev zorlama yok.

## P0 — hazır kanıt toplama (gerekli gerçek istemci)
| ID | Önceki kanıt | Test (ayrı QA save/yedek) | PASS koşulu / beklenen özel kayıt |
|---|---|---|---|
| NATIVE-ROCK-01 | 1101309 scene20121 dungeon1127 point430 group220121002, 1×'te kristal kırılıyor/görsel geri geliyor, tohum eksik. İlk deneysel callback ve yeni passive trace ayrı. | Önce 1×, aynı gerçek bulmaca ve üç doğru nesne; yeni passive trace ile her kırma/toplama/yerleştirme olayını kaydet. Gerektiğinde ayrı 5× kontrol. | Tohum davranışı ve üç ayrı bayrak gerçek etkileşimle düzgün; Lua ilerlemesi doğal; görev zorla tamamlanmaz. Direct handler/ability callback actual route (or missing) ayrı kanıtlanır. |
| NATIVE-ESCORT-01 | 201309 scene3 group133209024. Fence70710408 kullanıcı tarafından yıkıldığı doğrulandı; balloon hareket etmiyor, relog sonrası çalışma tezgâhı şüpheli. | Mevcut ayrı Inazuma test save'inin kopyasıyla 1×. 24005 option7 ve challenge666 başlama etkileşimi, 24004 route320900002 ilerleme, ilk durak, düşmanlar, iki fence24007/24031, doğal devam ve bitiş. | Başlatma görsel/authoritative, her durakta gerçek koşullar, route tekrar hareket, başarı sonucu 201309 kendiliğinden. Güncel kayda eski durumdan geçiş yoksa tam nedeni trace ile ölç. |
| NATIVE-ESCORT-02 | Pristine fixture: persistent killed starter tombstone prevents respawn; actual user DB unknown. | Yeni ayrı deneme kaydı: başarılı başlamadan sonra exit/relogin ve authored retry; bir kez 1×, yalnız gerekirse 5×. | Başlatma/yeniden deneme kullanıcı etkileşimiyle tekrar mümkün; route/challenge vars and actual state consistent, no progress overwrite. Do not force via commands. |
| NATIVE-SUITE-01 | Exact upstream comparator proof 3/5→5/5, selected119/121→121/121. | **Bekle:** exact authored native group identified first. Passive trace first/second requests; compare old/new active/target suite. | İlk istek ertelenir, aynı hedef tekrar kabul edilir, unrelated destination waits. No fake event. |

## P1 — fırsat çıktıkça (manuel zamanı tasarruf et)
- **NATIVE-FLOWER-01** group133307459: otomatik log NPE (kullanıcı görünür hata görmedi), 19/22→22/22 kaynak düzeltmesi. Doğal aynı etkileşim denk geldiğinde 1×; doğru route origin, valid moving route, no exception. Test yoksa server-only olarak bırak.
- **NATIVE-PLOT-01** 201207 NOT_FINISH_PLOT geri dönüşleri, sonra 1× gerçek bitiş. Bir görev tekrarında 1× vs hızlandırılmış test ayrı; no claim that speed caused failure.
- **NATIVE-STATUE-01** scene3 point73 interact prompt yok; sıradan waypoint155 açılıyor. Seed fixture vs natural save ayrıştırma. Ana hikâyeyi etkilemedikçe önceliği düşüktür.
- **NATIVE-RESPAWN-01** kullanıcı boğulma ve düşme sonrası normal doğumu PASS; düşman ölümü henüz değil. Test ayrı karakter/safe save, normal çevre/ölüm sonrası yükleme, sonra teleport/reconnect.
- **NATIVE-THEATER-01** ayrı upstream integration; need resources/authorization, separate QA save and user review. No installation with unverified game behavior.

## Oturum protokolü
Önce kaynak testlerinin son durumu ve ayrı aday şifre/hash manifesti; QA save ve eski Columbina/normal original yedeği koru. Kullanıcı PC sadece gerekli gerçek kontrollü batch için. Her denemede 1× veya 5×, client build, candidate hashes, quest/scene IDs, start/stop outcome. Ham kişisel loglar private; raporda teknik numeric summaries only. Kullanıcıdan tekrar aynı testi istemeden önce en yeni kanıtı değerlendir. Ketlenen bir senaryo diğer oyunu geliştirmeyi durdurmaz.

## Evidence vocabulary
**server-tested**, **synthetic fixture**, **native user observation**, **native accepted**, **pending**, **blocked**. No artificial completion percentage. 5× gameplay may change timing; actual native steps must not be fabricated.

## 01:42 TRT candidate selection update
- Clean native candidate source [ff0e9fa](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/ff0e9fad52bf54eb39acf101e18d6f5bbba953c6/docs/teyvat-offline/qa-research/V16_QUEST_ENTITY_METADATA_GUARD_TR_EN.md), tested 164/164. 29-class exact privately retained overlay SHA256 `8b9b5ad6810a0f133e3053d962c83742bdde31bcc3738af0093e7aeee3a1fb72` (210,269 B); no rock/fence/escort experimental behavior. NOT DEPLOYED. 
- Rock-specific QA [29b337d](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/29b337d3052b3f28492d5fdf981776fa58677fc6/docs/teyvat-offline/qa-research/V16_CLEAN_ROCK_QA_TR_EN.md), 170/170 and independently enabled 1/1 coverage, 3/3 scope. Exact 36-class overlay SHA256 `bacf1f46adbc581d5342fb348f8df6dabbbbf18bd38f11b71928a69274368b1a` (250,834 B), plus two new entity guard classes separately checked 178/178. No live deployment. Prior rock-only and all save backups retained. For NATIVE-ROCK-01 use validated *explicit QA* profile after separate backup/hash check; do not claim PASS until actual seed orbit, receiver state and natural progression match; unsupported/no trace remains indeterminate.
- NATIVE-ESCORT-02 guarded cold-recovery fixture is under independent development; do not apply to player's existing save without exact preconditions and separate user-approved native test copy. Never reset unrelated group state. 
- Specific missing metadata NPEs in challenge/create/destroy are server-fixture proven, not observed as a player-specific issue. Do not deliberately feed malformed client requests during normal play. If relevant valid quest scene naturally occurs, monitor clean request/response and progression; existing automated negative controls remain separate.
