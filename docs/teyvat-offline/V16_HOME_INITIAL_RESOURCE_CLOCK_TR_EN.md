# Teapot initial resource clock / Çaydanlık ilk kaynak zamanlayıcısı

Base pristine upstream v7.3.0-16 `277606a80aa9816413410ce2c2fc96864e98065c`; official server JAR SHA256 `63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5`.

## English
GameHome.create leaves nextUpdateTime=0. Original owner-login checkAccumulatedResources sets lastUpdatedTime to now but computes owed hours from nextUpdateTime=0 (Unix epoch), flooding the new home with capped accumulated coin and companion EXP. The original first hourly update also credits one hour immediately despite no proven elapsed interval. A malformed/missing negative clock in an old save similarly inflates previously stored resources. This contradicts natural accrual and is a reproduced server mechanism, not a native play report.

Patch only GameHome: if next tick is not initialized or <=0, synchronize initialization, record current time, schedule the already-used top-of-next-hour boundary, save once without awarding any unproven hours. Keep existing stored counts. Login returns and its existing caller notifies; hourly init sends the existing resource notify immediately without award. Valid existing next tick, caps, rate, normal hourly and offline catch-up behavior unchanged. This deliberately preserves the existing wall-clock top-of-hour schedule; it does not introduce a new full-hour interval or change later overdue tick policy. No retrospective changes to previously inflated saves.

Actual GameHome private login accrual entry and public hourly update, real storeResources arithmetic and HomeResourceNotify construction; synthetic comfort rate/caps and save/packet sinks only. New five tests: original fresh next=0 with test rate30/5 incorrectly fills caps300/50, legacy stored71/12 also forced to caps, first tick gives30/5; candidate leaves counts unchanged and initializes timestamp/save. Existing valid saved clock earns three due test hours (10→100 and 3→18), normal due tick caps, repeat does not re-credit. Two exact prior HomeCoinClaimTest tests also pass. Matched **4/7 → 7/7**, zero skip, engine2.673s→2.457s. Tests use actual current clock, not time manipulation; no native realm rendering or resource metadata/Mongo. No client, user computer, Colab, paid resource, or permanent save; no deployment.

Production SHA256 `168a2ba18cccee626d3ff534a45a3fbd0ebeadea30352970588cc5caf283c878`; test `9b1fee0e31b78044d70a3f9af52b2314f665a27f44d80ff0d6ab06b2ba556831`; matched baseline log `3f8ef471605f9100cb61cdd3ce5b011946f40b18fef679976404b7a1e7d11c1d`; candidate log `69b5efc0cb50f7f03a532c02decfa45e621723e250db592294385abcf00bdd93`. Java21 compiler module + jdk.unsupported + Lombok1.18.48, official fat JAR, JUnit6.1.3. Full Gradle not run.
```sh
./gradlew test --tests 'emu.grasscutter.game.home.HomeInitialResourceClockTest' --tests 'emu.grasscutter.game.home.HomeCoinClaimTest'
```

## Türkçe
GameHome ilk oluşturulduğunda nextUpdateTime=0. Eski giriş kodu ilk kaynak hesabını Unix başlangıcından itibaren yaparak yeni çaydanlığı bir anda para ve dostluk EXP üst sınırına doldurabiliyor. İlk saatlik tick de henüz zaman geçmeden ödül veriyor. Eski kayıtta geçersiz/eksik saat mevcut bakiyeyi de şişirebiliyor. Bunlar gerçek Java kodunda üretildi, native oyun raporu değil.

Düzeltme yalnızca başlatılmamış next tick için mevcut zamanı kaydediyor, zaten kullanılan sonraki saat başı sınırını ayarlıyor, bir kez save edip kazanılmamış kaynak üretmiyor. Önceden mevcut bakiye, geçerli kayıt saati, saatlik oran, limit ve normal çevrimdışı birikim değişmiyor. Önceki fazla kazanımlar geri alınmıyor; sonraki saat sınırı politikası değişmedi.

Gerçek GameHome giriş/saatlik kaynak yolları, yapay konfor ve kapasite ve save/paket kayıtçılarıyla eşlenmiş **4/7 → 7/7**; mevcut iki para çekme kontrolü geçti. Geçerli saat hesabı, sonraki üç saatlik birikim ve dolu limit aynen çalışıyor. Gerçek oyun verisi, kullanıcı bilgisayarı, Mongo kaydı, Colab veya ücretli kaynak kullanılmadı. Bağımsız aday kurulu değil.
