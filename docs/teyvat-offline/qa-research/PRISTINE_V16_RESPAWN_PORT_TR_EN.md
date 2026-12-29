# Pristine v16 minimal revival port / Orijinal v16 en küçük yeniden doğma portu

## TR
Taban `277606a80aa9816413410ce2c2fc96864e98065c`; üretim adayı `c6aaeef82f0475d3a22edbc06d372ce23e3b9c3b`. Ana dal, pristine referans, oyun ve save değişmedi. Bulutta önceden doğrulanmış resmi v16 JAR (SHA256 `63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5`), Java21, mevcut Lombok ve JUnit ile çalışıldı. Önceki playtest branch'ten **değiştirilmemiş** test (blob `fdff758a29d906395a5eb8e986b27ffb1b6855e1`).

| Test | Pristine JAR | İki sınıf overlay |
|---|---|---|
| unlockedObfuscatedStatueIsSafeRespawnDestination | FAIL: beklenen x20, gerçek x10 | PASS |
| teamRespawnUsesExistingWorldReentryLifecycle | FAIL: transfer gözlemi null | PASS |
| lockedStatueDoesNotOverrideUnlockedWaypoint | PASS | PASS |

**Red 1/3, green 3/3.** Son genişletilmiş panel 59/59 PASS, 0 başarısız/skip, 17 container, 4.416s test engine. İçerik: 3 respawn, 45 pristine reference (35 Theater, 2 DungeonPlayerReady, 8 yeni entry/room/respawn kontrolü), 11 AvatarCustomizationAndParty/AvatarRosterRegression/TrialAvatarSelection. Gerçek native ölüm testi değildir; gerçek TeamManager sınıfı bir test World transfer sınırına ulaşır. Sunucu veya Mongo boot etmedi; test fixture'ları resource klasörleri boş olacak şekilde çalışır.

Yalnız iki üretim dosyası:
- `RespawnPositionHelper.java` eski playtest düzeltilmiş blob ile birebir `59ae07ec825cb722275febe7fd8b38bcd4c7928d`. Tek import ve mevcut statue tanıma fonksiyonunu point filtresine ekleme; kilit ve seçim kuralları korunur.
- `TeamManager.java` `df16bebffaeddba4594457c3e8a4015673287ce4`. **Original v16 kaynak korunup sadece respawnTeam içindeki notification-only ENTER_SELF akışı mevcut normal scene transfer lifecycle ile değiştirilir** ve tek TeleportProperties import eklenir. Diğer tüm metin v16 ile birebir; Theater kodu bu portta geri alınmaz. Transfer reddinde yapay LOADING veya sahte giriş paketi gönderilmez. HP/state güncellemeleri ve handler response sahibi aynıdır.

Genuine native 7.3 boğulma/düşme/ölüm/reconnect testi bu v16 candidate ile beklemededir. Önceki eski dalda kullanıcı boğulma/düşmeyle doğrulama yapmış olsa da yeni v16 üzerinde çalıştığı kabul edilmez. Kaynak overlay gerçek compile edildi; tam Gradle üretim artifaktı değil ve dağıtım yapılmadı.

Raw log hash (cloud local; no private paths or raw logs published):
- baseline exact-source rerun `634086903db8541d941d5e0505cd9c0f1f4be6918e2f0c8c02a1ec0c602490fd`
- candidate expanded `8861aa628f992b73d7c0fb52b4db2800d9a37888688cccfffefb3236acb752e3`
- production compilation log empty (exit0) SHA256 `e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855`

## EN
Small port from the earlier playtest branch onto **pristine upstream v16**, not onto our prior broad integration. Actual exact regression source baseline 1/3 -> candidate 3/3; expanded candidate 59/59. Original release JAR and test dependencies unchanged; only two production Java files were compiled against it, not a full build. Statue recognition is additive, existing locked waypoint control preserved. TeamManager original v16 source is unchanged outside a single import and the respawn method body, preserving upstream Theater code. Existing transfer lifecycle replaces notification-only reentry; no fabricated loading state when refused. Tests are server unit/fixture evidence only; no native client, real save or database, no deployment. The original reference remains untouched.
