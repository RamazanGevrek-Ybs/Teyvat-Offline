# GAME-01 — resin grant/recharge state / resin kazanımı ve yenilenme durumu

**Candidate; isolated contract regression only. NOT full Java-suite or real-client acceptance.** Baseline 7e7c2f4e77f041f3d554a6ede55d79d0f0b01488. Candidate source 3c2005c56b4e7478b59ea53a3b8458cbb733017d. Separate experiment branch; no production deployment, user saves or client touched.

## Türkçe

### Somut problem

[ResinManager.addResin](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/main/java/emu/grasscutter/game/managers/ResinManager.java#L65-L85) hesaplanan istek miktarına göre resin yenilenmesini kapatıyordu. Gerçek [Player.setPropertyWithSanityCheck](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/main/java/emu/grasscutter/game/player/Player.java#L2412-L2424) property olayının iptaline veya değer değişikliğine izin verir, kabul edilmeyen değişiklikte false döndürür. Dolayısıyla örneğin resin 180, cap 200, devam eden yenilenme zamanlayıcısı varken +60 grant reddedilirse veya olayla +10'a düşerse gerçek bakiye hâlâ cap altında kalır fakat eski addResin sıfır timer yazar. Baseline rechargeResin fonksiyonu timer <=0 ise yenilenmeden çıkar; bu oturumda doğal kazanım durabilir. onPlayerLogin yeniden başlatabilir; kalıcı kayıt veya oyun içi görülme sıklığı ölçülmedi. Bu, daha önce düzeltilmiş useResin/rechargeResin property kabul kontrolünden farklı bir grant yoludur.

Aday yalnız addResin içinde setProperty reddedilirse işlemi sonlandırıyor; kabul edilirse gerçek resin değerini tekrar okuyup timer'ı ancak gerçekten cap üstü/eşit ise kapatıyor. Kabul edilen normal +60, eşit cap, cap altı ve resin kapalı davranışları korunuyor. Yapılandırma, fiyat, cap, gacha veya save şeması değiştirilmedi.

### Gerçek odaklı deney, kapsamı

Kendi bulut ortamında Java 21.0.13.1 JDK compiler modülüyle tam olarak pinli ResinManager.java derlendi. Büyük JDK/JAR indirmesi yapılmadı; javac CLI mevcut değil ama java --module jdk.compiler/com.sun.tools.javac.Main çalışıyor. Bağımlılıklar açıkça küçük test-double sınıflarıdır; gerçek Player'ın iptal/adjust contract'ı ve 0–2000 resin sınırı modellenir. Gerçek Mongo, packet serializer, plugin sistemi veya oyun dünyası yüklenmez. Test edilen kod **tam gerçek manager kaynak dosyası**, modelleme yapılan kısım bağımlılıklardır. Notification sayısı yalnız manager tarafından yapılan sendPacket çağrılarını sayar; gerçek Player property'sinin kendi paketlerini ölçmez.

| Senaryo | Pinli taban | Aday |
|---|---|---|
| Grant reddedilir, istek cap'i aşar | FAIL 180 resin / timer 0 / notify 1 | PASS 180 / timer 12345 / notify 0 |
| Grant kabul, değer 190'a indirgenir | FAIL 190 / timer 0 / notify 1 | PASS 190 / timer 12345 / notify 1 |
| Normal cap üstü | PASS | PASS |
| Normal cap altı | PASS | PASS |
| Normal tam cap | PASS | PASS |
| Resin ayarı kapalı | PASS | PASS |

**Baseline 4/6 PASS, 2 FAIL; aday 6/6 PASS, 0 FAIL.** Gerçek çalıştırma 2.612 sn baseline, 1.389 sn aday (tek derleme/test ölçümü, oyun performansı değil). Raw log [game-01-resin-contract.log](game-01-resin-contract.log). Kaynak SHA256 taban da452631e25a6e3cf7d517685dfcbe6c1838a285be69897ee7453c7466048232, aday 97730064777d36c2165a7d15c5db8d0cfc6e07993920bc3bf639f6c2ad494478.

Tekrarlamak için Git'ten taban ResinManager dosyasını geçici dosyaya çıkar; repo'daki harness ile:
```bash
git show 7e7c2f4e77f041f3d554a6ede55d79d0f0b01488:src/main/java/emu/grasscutter/game/managers/ResinManager.java > /tmp/resin-baseline.java
python3 tools/qa/resin_add_contract.py /tmp/resin-baseline.java
# expected exit 1
python3 tools/qa/resin_add_contract.py src/main/java/emu/grasscutter/game/managers/ResinManager.java
# expected exit 0
```

Bu kaynak izolasyon regresyonudur; tam Gradle/JUnit, gerçek Player/property event entegrasyonu, UI resin sayaç/yenileme, plugin ve kayıt kalıcılığı henüz doğrulanmadı. Bu değişiklik buy() veya Inventory.payItem ödeme atomikliğini çözmez; ayrı inceleme gerekir. Upstream'e sunulabilir küçük kod adayı; gerçek istemcide farklı test kopyasıyla doğrulanmadan deploy edilmez.

## English

The original [addResin](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/main/java/emu/grasscutter/game/managers/ResinManager.java#L65-L85) used the requested balance to clear the regeneration timer. Actual [Player.setPropertyWithSanityCheck](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/main/java/emu/grasscutter/game/player/Player.java#L2412-L2424) supports event cancellation and adjusted values. A 180/200 balance with an existing refresh timer and a requested +60 grant that is cancelled or reduced to +10 would leave actual resin below cap but zero the timer. Existing recharge code stops with nonpositive timers. Login can restart it, so persistence and frequency in gameplay are not established. This is a new grant path, not the already corrected spending/recharge path.

The candidate only returns early on rejected grant and reads the actual committed property before deciding whether the cap was reached. Successful over/exact/below cap and disabled-resin behavior remain unchanged. No price/cap/reward changes.

Actual Java 21.0.13.1 isolated contract runs compiled the exact complete original manager and candidate with explicit small dependency doubles. These reproduce the real Player event contract and bounds, not actual plugin/Player integration. Notification counts are the manager's own sendPacket calls. **Baseline 4/6 passed, 2 failures; candidate 6/6 passed, zero failures.** Red cases 180/12345 cancelled and 190/12345 adjusted both reproduced an unexpected zero timer; both became green. Four controls remained green. See raw logs and re-run command above. No gameplay performance inference. No large downloads or access to user PC/save/Colab.

Full Gradle/JUnit, real property-event implementation, UI behavior, persisted refresh and client retests remain pending. buy()/Inventory payment atomicity is not addressed by this change. Do not deploy until separate integration/client acceptance on a disposable save.
