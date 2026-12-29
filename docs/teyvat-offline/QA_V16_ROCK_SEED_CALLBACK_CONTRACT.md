# Geo seed callback contract — experiment / deney

## Türkçe

Durum: **GERÇEK İSTEMCİDE HATA GÖZLENDİ; KÖK NEDEN ADAYI SUNUCU SÖZLEŞMESİNDE TEKRARLANDI; CANLI OYUN DÜZELTMESİ HENÜZ DOĞRULANMADI.**

- Kaynak: pristine v7.3.0-16 ref `277606a80aa9816413410ce2c2fc96864e98065c`, resmî JAR SHA256 `63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5`. Deney yalnız bulut CPU üzerindedir; kullanıcının cihazında sadece ilgili mevcut yetkili kaynaklardan küçük, salt okunur ID/aksiyon denetimi yapıldı. Oyun veya sunucu başlatılmadı, veri/saveler değiştirilmedi, kaynak dosyaları yayımlanmadı.
- Raporlanan iki gerçek deneme: scene20121, dungeon1127, point430, quest1101309. İkinci normal 1× düşük zorluk koşulunda taşa vurulunca taş görünüşte hemen geri gelir ve ikinci kez kırılamaz. Beklenen yörünge çekirdeği/dişli ilerlemesi gerçekleşmez. Group220121002 CLEAR_GROUP_MONSTER kayıtları tek başına bu mekanizmanın çalıştığını kanıtlamaz. GearStart ve Lua progress2201210021 gözlenmedi. Bu aşamada kaynak incelemesi ile gerçek istemci arasındaki hata zinciri henüz eşleştirilmedi.
- Yerel yetkili group Lua dosyasının SHA256: `860e6c61e76bfd7956617103b89e3c11ca90a624f47f3296ddaa8fd15bbcd6bf`. Kimlikler: 70330021 controller config2004–2006; 70330019 alıcı Worktop config2001–2003; 70330022 rock seed; 70330017 toplanabilir rock; 70330020 absorption bullet. Bu bir normal maden/ore akışı değildir. Alıcılarda authored worktop_config/init_options yoktur. Lua üç ayrı alıcının GearStart durumuyla box1–3 değişkenlerini yükseltir; üçü olmadan progress2201210021 olmamalıdır. Diğer tetikleyici/dungeon adımları korunur.
- Yetkili config incelemesi: RockSeed modifier kaldırılınca 70330017 oluşturur ve param1=201, target=Owner, ExecuteGadgetLua çağrısı yapar. Rock `_HAS_ELEMFORCE_ROCK` team değerini artırıp unique seed modifier ekler, toplandığında kaldırılır. Base_Rock, takım seed değeri şartını kontrol eder, azaltır ve emme mermisi tetikler; AbsorbBullet yalnız `IS_ROCKFORCE_BASE=1` alıcı için param1=201 target=Target callback kullanır. GadgetMapping üçü için (70330019/21/22) SetGadgetState controller'ı tanımlar; absorption bullet için eşlem yoktur. Yerel controller hash `22727257848735a465a4b0d6fa53fe8ce85a1248c14f4911549b1d09ac0aaf67`. Controller normal state değişimini yapar, Lua'nın sonraki akışına doğrudan müdahale edilmez.
- Pristine `ActionExecuteGadgetLua` blob `962b464a4793406ff09a1ac08101e77ae8fa38e2`: mevcut kod her callback'i ability owner controller'ına gönderir, gerçek target'ı kullanmaz. Client gadget'lar server gadget controller'ını yüklemez; client seed'in linked ownerEntityId ile gerçek controller'a yönlendirilmesi gerekir. Alıcı için gerçek çağrı target'ı kullanılır. Ayrı `HandlerExecuteGadgetLuaReq` yolu da bulunur ve kaynak entity üzerinden normal controller çağırır; gerçek istemcinin hangi yolu kullandığı henüz kaydedilmemiştir. Sonuç: bu yanlış hedefleme bir kanıtlanmış sunucu sözleşmesi hatasıdır, gözlenen puzzle'ın kesin kök nedeni olduğu henüz söylenemez.

### Dar deney adayı

İki exact ability name ve gadget ID dışında eski davranış aynen kalır. Native client gadget kaynak sahnede live kayıtlı ve controller/alıcı aynı sahnede gerçekten mevcut olmalıdır; Owner bağlantısı source.ownerEntityId üzerinden, Target gerçek raporlanan entity üzerinden çözülür. Parametreler tam 201/0/0, server-owned modifier chain ve otherTargets reddedilir, mevcut predicate uygulanır. Yanlış/kayıp/stale/cross-scene entity halinde callback yoktur. Hiçbir görev bitirme, gear state yazımı, seed verme, süre hızlandırma ya da NPC/quest atlama eklenmez. Yalnız mevcut authored controller callback hedefi düzeltilir. Bu sözleşme tek başına istemci seed possession veya bullet provenance zincirinin doğrulanması değildir; native test şarttır.

### Gerçek test

Cloud JDK21 + JUnit Platform 6.1.3; exact pristine JAR üzerinde sadece test sınıfı derlenerek baseline **5/7** (iki hedef pozitif kontrol başarısız, exit1), ardından yalnız deney Java sınıfı overlay ile **7/7** (exit0). Süre 2.199 s ve 2.129 s. JUnit sınıfı: `RockSeedCallbackContractTest`. Gerçek ExecuteGadgetLua handler çağrılır, gerçek EntityClientGadget/EntityGadget/Scene/Ability nesneleri test harness ile kurulur, controller spy kullanılır. Gerçek asset, gameplay, DB, client paketi/animation/possession yoktur. Kontroller: iki hedef, yanlış/eksik owner, yanlış/eksik/cross-scene alıcı, başarısız predicate, yanlış kaynak/param/server-owned/stale source, ilgisiz ability davranışı.

Takip: gerçek native trace'de gizlilik korumalı yalnız gadget type/config, source entity/owner/target ilişki kontrolü, action adı (authoritative config resolved), param201, predicate sonucu, controller sonucu, state-before/after, three distinct box/Lua progress, seed creation/collection/consumption kontrolü. Doğrudan ExecuteGadgetLuaReq ile AbilityInvocationsNotify'ı ayır. Kaydı taze QA instance'ta 1× hızla tekrar et; aynı hatanın pristine ve deneyde karşılaştırılması, her source→pickup→gear ayrı gerçek eylem, yanlış receiver/no seed/tekrar/reset/re-entry kontrolleri. Canlı kanıt olmadan birleştirme/deploy veya PASS yok.

## English

Status: **native gameplay symptom observed; server callback destination contract reproduced; actual gameplay fix unverified.** Pinned pristine v16 277606a8, official local cloud JAR hash above; no asset upload, no client/server launch, no user save changes.

The known authorized scene group's three source controllers (70330021, config 2004–2006) pair with three receiving bases (70330019, config 2001–2003). Authored state changes of those receivers individually set the three variables and progress only after all three are set. The native seed config (70330022) creates collectible 70330017 and calls ExecuteGadgetLua 201 on Owner; the absorbing bullet (70330020) calls 201 on Target after the receiver-global predicate. The receiving base consumes the held team seed and triggers the bullet. The mapped SetGadgetState controller is the intended callback, not an instruction to complete a quest. The original precise server action ignores the action target and always calls the ability owner controller, dropping these two callbacks in the resource-free real handler controls. Separate direct network callback handler can also call a server gadget by source ID, so the real client path must be observed before attributing the native symptom.

Experimental narrow routing only resolves callbacks from the two authored exact names/source type IDs; verifies live source and matching same-scene recipient linkage, exact parameters, author predicates, excludes server-owned chains, preserves unrelated actions. No synthetic quest or state completion, no seed inventory or timer manipulation. Actual character/seed possession and native action transmission remain unverified. This is an isolated source-contract hypothesis, not a production fix.

Cloud JUnit execution: pristine JAR + unchanged test 5/7, 2.199 s, exit1; candidate class overlay + identical test 7/7, 2.129 s, exit0. The real Java action is exercised with test-only allocated objects and a controller spy, with no client, asset, database, physics, or Lua script execution. Both baseline positive controls failed; remaining controls passed before and after. No production claim.

Next step is a sanitized native action trace and exact real repeat on separate QA profile at normal speed. Distinguish direct request vs ability invocation, creation vs physical pickup vs absorption, verify both actual controller targets and independent receiver progression, invalid/not-held/duplicates/reentry. Do not apply until the native path is evidenced. No story text included.

### Reproduction

Use the verified pristine JAR and already available JUnit standalone jar with Java 21. Example shell:

```sh
JAR=/path/to/upstream-7.3.0-16.jar
JUNIT=/path/to/junit-platform-console-standalone-6.1.3.jar
mkdir -p baseline candidate
javac --release 21 -cp "$JAR:$JUNIT" -d baseline \
  src/test/java/emu/grasscutter/ServerResourceFixture.java \
  src/test/java/emu/grasscutter/game/ability/actions/RockSeedCallbackContractTest.java
java --add-modules jdk.unsupported -Xmx1g -jar "$JUNIT" execute \
  --class-path "baseline:$JAR" \
  --select-class emu.grasscutter.game.ability.actions.RockSeedCallbackContractTest
javac --release 21 -cp "$JAR:$JUNIT" -d candidate \
  src/test/java/emu/grasscutter/ServerResourceFixture.java \
  src/test/java/emu/grasscutter/game/ability/actions/RockSeedCallbackContractTest.java \
  src/main/java/emu/grasscutter/game/ability/actions/ActionExecuteGadgetLua.java
java --add-modules jdk.unsupported -Xmx1g -jar "$JUNIT" execute \
  --class-path "candidate:$JAR" \
  --select-class emu.grasscutter.game.ability.actions.RockSeedCallbackContractTest
```

Executed in isolated cloud working directory via JVM compiler module because standalone javac path is not required. The resource fixture creates empty resource directories only in the temporary working folder. No production server configuration was used.
