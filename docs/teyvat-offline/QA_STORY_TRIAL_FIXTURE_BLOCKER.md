# Story Walk trial-avatar fixture blocker / Deneme karakteri fixture engeli

**Base:** QA-03 `ebd7f271742ed721dbfcd79ecb8eb6bf2a8adf18` (production code unchanged from `7e7c2f4e77f041f3d554a6ede55d79d0f0b01488`). **Branch:** `experiment/qa-story-trial-fixture-blocker-20261229`. Test-only candidate, not deployed.

## Türkçe

### Kanıt ve kök neden

İzole prologue baseline koşusundan koordinatörün bildirdiği stack: `TeamManager.lambda$addTrialAvatars$23:1531 → addTrialAvatars:1522 → addTrialAvatar:1506 → ExecGrantTrialAvatar.execute:17 → QuestSystem.lambda$triggerExec$0:137`. Birden fazla aynı exception gözlendi. Bu kaynak incelemesinde canlı istemci veya local oyuncu verisi açılmadı.

- [TeamManager.java L1484–1502](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/main/java/emu/grasscutter/game/player/TeamManager.java#L1484-L1502): trial parametre yoksa false; avatar verisi yoksa **veya** player login paketlerini göndermemişse false. Stack generic exception'dan geldiği için belirli trial asset verisi eksik mi ayrıca kanıtlanamaz.
- [TeamManager.java L1519–1535](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/main/java/emu/grasscutter/game/player/TeamManager.java#L1519-L1535): `setupTrialAvatars(save)` **önce** çağrılıyor; false dönüşte exception. Setup [L703–726](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/main/java/emu/grasscutter/game/player/TeamManager.java#L703-L726) takım listesini/usingTrialTeam durumunu değiştirebilir. Böylece test oyuncusu da grant gerçekleşmeden trial takım moduna geçmiş olabilir; gerçek oyun kaydı bozuldu demiyoruz.
- [Player.java L344–344](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/main/java/emu/grasscutter/game/player/Player.java#L344) geçici flag default false, [L2244–2255](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/main/java/emu/grasscutter/game/player/Player.java#L2244-L2255) gerçek login lifecycle flag true yapıyor. İki StoryWalk StoryPlayer fixture'ı o gerçek lifecycle'ı işletmez (paketler no-op, scene LOADED preset). [StoryWalkFromChapterTest fixture](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/test/java/emu/grasscutter/game/quest/StoryWalkFromChapterTest.java#L513-L542). Dolayısıyla geçerli trial veri bulunsa **dahi** bu fixture'ın trial grant'i flag kapalı olduğu için gerçekleşmez.
- [ExecGrantTrialAvatar.java](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/main/java/emu/grasscutter/game/quest/exec/ExecGrantTrialAvatar.java) exception yakalayıp false döndürür. [QuestSystem.java L120–151](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/main/java/emu/grasscutter/game/quest/QuestSystem.java#L120-L151) exec'i asenkron çalıştırıp false'u debug'a yazar. Story Walk'un çağrı hatası listesi bunu yakalamaz; önceki yeşil keşif sonucu action başarılı anlamına gelmez.
- Hipotez: gerçek relog'da `QuestManager.onLogin()` ([Player L2143](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/main/java/emu/grasscutter/game/player/Player.java#L2143)) flag true olmadan queue'ya action alabilir. Mirror/team-lock grant zaten [TeamManager L1652–1719](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/main/java/emu/grasscutter/game/player/TeamManager.java#L1652-L1719) deferred path'e sahip. Ordinary grant'ler için actual relog failure veya race **doğrulanmadı**; bu nedenle production defer/atomic grant düzenlemesi bu aşamada yapılmadı.

### Test-only çözüm

İki Story Walk runner zaten kendi in-process QuestSystem nesnesini kuruyor. Buna test başında `StoryWalkFixtureTrialGrantHook` kurulur: mevcut kayıtlı ExecGrantTrialAvatar handler'ını sarar, handler'ın gerçekten çağrıldığı anda yalnız **aynı fixture owner** ve login flag false ise, quest main/sub ID'leriyle `BLOCKED_FIXTURE` kaydeder ve false döner. Eski başarısız grant'in takım mutasyonu yoluna girmez, login flag true yapılmaz, fake avatar eklenmez. Başka owner veya hazır fixture olursa orijinal handler aynı şekilde çalışır. Handler kaydı bulunmaz/değişirse test başlangıcı fail closed. Production QuestSystem veya TeamManager değişmedi.

Asenkron event thread'de kaydedilen **exact action invocation** olduğu için her bloke attempt'in quest ID'si bilinir; duplicate attempt'ler korunur. Bu, quest'in tamamlanamadığı veya gerçek istemcide de action'ın başarısız olduğu iddiası değildir. Journal'daki `done` simüle finish olarak kalır; yeni `blockedFixtureActions` ayrı eylem-provenance boyutudur. Bu listeyi görmeden journal 'done' saymak yanlış. QA-03 strict gate blocker sayısı > 0 ise `BLOCKED_FIXTURE` döndürür; `done` hedefleri bulsa bile strict PASS vermez. Action errors varsa FAIL_ACTION_ERRORS önceliği korunur, blocker count yine raporda. Keşif mode'u DISCOVERY_ONLY kalır ve bloke eylemleri raporlar. Worker drain ardından tek bir blocker snapshot'ı son rapora kullanılır. Prologue eski text report'u da listeyi yazıyor; mevcut prologue assertion semantiği değişmedi.

### Test sonucu

- **62/62 gerçek Java policy/recorder assertion** (45 eski + 17 yeni), cloud OpenJDK 21.0.13.1. Exact fixture owner/no-login guard, false return, original mutation callback çağrılmaması, doğru ID'ler, status/reason, blocker strict PASS reddi, stop behavior, diğer/ready owner'ın delegate result'ı, tekrar sayısı ve sabit snapshot doğrulandı.
- **7/7 Java kaynak parse-only** başarı; iki mevcut StoryWalk runner'da hook before onPlayerBorn/onLogin, strict count check, JSON evidence ve report kontrolü yapıldı. Full type compile veya gerçek server fixture çalıştırılmadı; bağımlılıklar/kaynaklar yok, indirilmedi.
- `StoryWalkFixtureTrialGrantHookTest` yeni JUnit regression source: actual recorded QuestSystem handler boundary, socket-free TestPlayer, no-login flag, false result, trial roster mode değişmedi, exact synthetic IDs blocked. Bu JUnit testi **henüz çalıştırılmadı**; acceptance gate'de gerçek baseline/candidate derleyip isolated runner yeniden koşturulmalı. Synthetic IDs gerçek görev değil.
- Kaynakların SHA256 ve gerçek Java çıktıları `qa-trial-fixture-evidence/POLICY_CHECKS.log`, parse kanıtı `qa-trial-fixture-evidence/INTEGRATION_PARSE.log`.

Yeniden çalıştırma (yalnız geliştirme makinesinde):

```sh
mkdir -p build/qa-fixture-checks
javac -d build/qa-fixture-checks src/test/java/emu/grasscutter/game/quest/{StoryWalkStrictPolicy,StoryWalkStrictPolicyChecks,StoryWalkFixtureActions}.java
java -cp build/qa-fixture-checks emu.grasscutter.game.quest.StoryWalkStrictPolicyChecks

# Full pinned dependencies present; still socket-free JUnit test:
./gradlew test -PskipHandbook=1 --tests '*StoryWalkFixtureTrialGrantHookTest' --tests '*StoryWalkStrictPolicyTest'
```

Actual isolated walk retest (same base/metadata/authorized resources, separate DB) should compare exact blocker records and fixture state, errors and quest progress. Expect the trial grant attempt to be explicitly BLOCKED_FIXTURE, not silently successful, and no failing grant's team-setup side effect. Number of events and end progression not predicted. No production/client/save modification, and no actual real character grant or gameplay test claimed.

## English

The operator's isolated Story Walk baseline reported repetitive exceptions from TeamManager.addTrialAvatars through ExecGrantTrialAvatar and the async QuestSystem worker. The code proves an unready fixture cannot grant a trial avatar even if its data exists: Player.hasSentLoginPackets starts false and is only set by actual login, which the StoryPlayer fixture does not execute. TeamManager's setup mutates the team mode before this rejected grant; the exception catch returns false and QuestSystem merely logs it at debug, so it never surfaced in the walk's action-error count. Missing trial data remains a separate possible cause; the generic stack cannot distinguish it. Actual ordinary grant behavior during real login/relogin is not verified.

The test-only wrapper intercepts the existing registered grant handler in the walk's isolated QuestSystem instance. On actual exec invocation it records exact main/sub IDs and BLOCKED_FIXTURE only when owner matches the fixture and login flag is false. It preserves false without invoking mutating setup, never fakes readiness, and delegates every other action unchanged. Recorded attempts are separate from journal completion and must not be interpreted as gameplay failures. Both runners report the list; strict acceptance fails if any such blocker exists despite target completion. Full gameplay not demonstrated.

Measured 62/62 dependency-free Java policy/recorder assertions (45 previous + 17 new) on cloud Java 21; parser-only seven changed sources and static integration ordering checks passed. Full type compilation and the added actual registered-handler JUnit regression remain pending until a pinned dependency checkout; no resources or game downloaded. The live server and original save were not changed or attached. See raw logs and reproducible commands above.
