# Bounded real post-auth batch fixture / Sınırlı gerçek post-auth toplu test fikstürü

2026-12-29 · Stage5e `1ef8ac1` · test-only experiment. Separate branch, no production or legacy strict runner changes. No local PC, data downloads, real user accounts/saves, Colab or paid services used in this cloud assignment. New wrapper runtime **PENDING** until parent runs it.

## Türkçe

**Amaç:** Her bağımsız hikâye mekanizması için Java resource init ve sunucu bootstrap'ını yeniden yapmak laptop CPU yükü yaratıyor. İki bağımsız sentetik hesabın tek isolated gerçek sunucuda sırayla giriş/sahne/çıkışı mümkün mü test etmek. Bu bir hız tahmini veya kanıtlanmış optimizasyon değildir; ilk iki girişte gerçek zamanı ölçmek sonraki adım.

Orijinal `StoryWalkPostAuthLoginProbe.java`, c9a81d8 kaynakla birebir (blob359e9d5b0...), kendi zero-account/zero-player DB guard'ı değişmedi. Yeni test wrapper yalnız onun gerçek RecordingSession ve ordered write doğrulamasını kullanır, ayrı batch ledger ve ayrı guarded giriş yoluyla ikinci temiz sentetik hesaba izin verir. Parent'ın önceki Stage5c post-auth/dungeon çalışması gerçek login ve scene handler'larını doğrulamıştı; yeni birlikte çalışma henüz ölçülmedi.

### Güvenlik ve izolasyon

- Yalnız özel JVM ve çalışma dizini, yetkili pinli resources, plugin/console olmayan ayrı config, gerçek disposable physical Mongo process; açık loopback nondefault farklı game/http/Mongo portlar. `GRASSCUTTER_REAL_POST_AUTH_BATCH=1` ve `GRASSCUTTER_STORY_POST_AUTH_PROBE=1` gerekli. Aynı game/account namespace `grasscutter_storywalk_<32 lowercase hex>`. Strict dedicated URI şartı. HYBRID, auto-born, questing, http/game console off; payload logging yok.
- `bootFresh()` tek creation path: ön kontrol, JVM henüz başlatılmamış ve önceki boot attempt yok, yeni UUID DB için immutable `StoryWalkSnapshot.reserveWalkDatabase` başarılı olmadan gerçek bootstrap yok. Eski/restored DB'yi açmaz. Batch constructor private, dışarıdan arbitrary existing server bağlanamaz.
- Her scenario öncesi ownership marker ve actual datastore'ların tam isimleri doğrulanır. DB account projection (_id,username) ve player projection (_id,accountId) haricinde auth/credential/payload bilgisi okunmaz. Ledger, sadece kendi oluşturduğu sentetik account ID→username ve player UID→account ID map'lerinin tam eşitliğini ister. Başta ikisi sıfır; birinci çıkış sonrası 1/1, ikinci çıkış sonrası 2/2. Aynı sayıdaki foreign/remapped kayıt reddedilir. Bir aktif oyuncu dışında hiçbir oyuncu olamaz; scenario öncesi ve sonrası active=0.
- Account DB insert-only normal service, yeni Player(GameSession), gerçek uid allocation, DB load, actual HandlerPlayerLoginReq; WAITING_FOR_LOGIN sınırı açıkça post-auth test setup, ACTIVE / login-ready normal handler sonucu. Gerçek mapped required login frame sırası ve actual world/server registration doğrulanır.
- SceneReady, SceneInitFinish, EnterSceneDone, PostEnterScene: actual current enter token, actual mapped write sequence, LOADED ve actual acknowledgement. Native client, dispatch/auth, renderer ve doğal story traversal test edilmez.
- Her scenario callback açık FRESH_LOGIN_SCENE veya SEEDED_MECHANIC etiketi. Prototype iki callback boş: explicit quest seed/action yok, user story progress claim yok. Gelecek fixture seeding'i açıkça kaydetmeli; forced quest events'i doğal completion saymamalı. Ortak static-state veya global systems testinde ayrı JVM kullanmaya devam et.
- Çıkış yalnız actual GameSession.handleClose callback ile (recording sink socket değil): gerçek Player.onLogout, INACTIVE, disconnected, registry boş, player's world null. Dünya registry'si synchronized snapshot ile eski player/host referansının bırakılması max10s gözlenir. Fail olursa sonraki scenario yok. Quest queue flush ve dört DB writer queue (default/account/item/group) için max15s, üç ardışık idle poll; ardından exact ownership readback. Kuyruk gözlemi crash durability veya gelecekte schedule olmayacağı garantisi değildir. Önceki oyuncunun delayed task/global cache etkisi tamamen kanıtlanmadığından callback'ler account-local mekanizmalarla sınırlandırılmalı, global mekanizma ayrı process. Hata tüm batch'i poison eder; ikinci hesabı başlatma, DB silme/snapshot overwrite yok.
- Maksimum iki scenario, aynı isim tekrarı/overlap yok. Known ID ve username kayıtları yalnız private ledger; stdout sadece scenario adı, scope, counts, packet write sayısı ve boundary/login/scene/exit kanıtı. No auth keys/payloads logged by wrapper. Eski veya gerçek save'lere hiçbir erişim yok.

### Çalıştırma

Yukarıdaki dedicated JVM koşulları haricen doğrulanmalı (özellikle diğer client'ların loopback test portlarına bağlanmaması ve Mongo process yalnız bu çalışma için). Env:
- GRASSCUTTER_REAL_POST_AUTH_BATCH=1
- GRASSCUTTER_STORY_POST_AUTH_PROBE=1
- GRASSCUTTER_STORY_STRICT_DB_PORT=<dedicated Mongo port>
- GRASSCUTTER_BATCH_HTTP_PORT=<dedicated HTTP port>
- GRASSCUTTER_BATCH_GAME_PORT=<dedicated game port>

Config bağlantıları iki URI de tam mongodb://127.0.0.1:<port>; HTTP/game bind exactly127.0.0.1, portlar env ile aynı. Ayrı UUID DB adını elle doğrula ve hiçbir snapshot/real save kullanma. Main `emu.grasscutter.game.quest.StoryWalkRealPostAuthBatchFixture`. Fresh boot API yalnız aynı package test wrapper'dan: `var batch=StoryWalkRealPostAuthBatchFixture.bootFresh();`; `batch.runScenario("case_a", ScenarioScope.FRESH_LOGIN_SCENE, (player,session)->{});`. Seeded callback gerekiyorsa SEEDED_MECHANIC. Main iki boş callback çalıştırır; actual one-at-a-time success ve exact DB identity readback olmadan exit0 yok.

Policy JUnit: `./gradlew test --tests '*StoryWalkBatchOwnershipPolicyTest'`, beş test (two/cap, pre-existing/active, foreign/remapped same counts, overlap/duplicate, failed cleanup/poison). Gated actual main bu normal JUnit suite'inin parçası değil. Bu cloud dalında yeni test ve main derlenip çalıştırılmadı; root ayrı gerçek server classpath/Mongo/resources ile çalıştırabilir. Actual pass olsa bile total startup time, per-scenario latency, idle queue duration ve memory ölçmeden verim artışı sayılmamalı.

## English

A bounded test-only batch prototype reuses the verified recording transport and normal server login/scene handler paths, booking no extra cloud resources. The original single-account strict probe is copied byte-for-byte with its zero-existing-record guard unchanged. The separate batch has a one-time fresh bootstrap factory, exact dedicated physical Mongo reservation, matching actual game/account datastore checks, and an exact synthetic account-ID/username and player-UID/account-ID ledger. It starts only if the DB is fresh and empty of accounts/players; only two uniquely named synthetic accounts, one online at a time, no external or previous identity accepted. Even a different set with the same counts fails. Only identity projections are read. Nothing is deleted by the wrapper.

Each scenario invokes actual Player database loading and real PlayerLoginReq at the explicitly excluded post-auth boundary, validates required serialized outbound frames and active world registration, then calls real four scene handlers with the actual entry token and validates LOADED/post-entry acknowledgement. Callbacks are explicitly fresh or seeded-mechanic; the prototype performs no quest/seed/completion actions. Actual GameSession.handleClose invokes real Player.onLogout, requires disconnected/INACTIVE, no registered players, world detachment and old player/host world removal, flushes quest events and observes all four DB writer queues idle within bounded limits, then verifies exact identity inventory before allowing another scenario. Failures poison the batch. No security/auth bypass in production, actual authentication or native client acceptance claimed.

Residual concerns: queue-idle observations do not prove future scheduled tasks or crash durability; shared static caches/worldless global state may remain beyond logout. Use separate JVM for global systems or any test requiring clean process-wide state. The two-account prototype and five policy tests are source-only pending actual parent execution. A successful actual run would establish sequential server-local post-auth fixture viability, not story completion or speedup until measured. Preserve original strict runner as fallback.

## Pinned source

- [Original strict recording probe](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/c9a81d8d28b9b94a9ad6f2b3675bd211ea2e4890/src/test/java/emu/grasscutter/game/quest/StoryWalkPostAuthLoginProbe.java)
- [GameSession close](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/1ef8ac1/src/main/java/emu/grasscutter/server/game/GameSession.java)
- [Player logout](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/1ef8ac1/src/main/java/emu/grasscutter/game/player/Player.java)
- [DatabaseHelper queues](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/1ef8ac1/src/main/java/emu/grasscutter/database/DatabaseHelper.java)
- [GameServer worlds](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/1ef8ac1/src/main/java/emu/grasscutter/server/game/GameServer.java)
