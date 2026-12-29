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
