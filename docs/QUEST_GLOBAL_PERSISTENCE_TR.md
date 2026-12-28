# Görev genel değişkenlerinin kalıcı kayıt sınırı

Referans: Aşama 3 adayı `62d678fb030e5f11e7d9eeabf2ffb57e197c4bd3`. Görev ve diyalog motorunun ortak global değişken durumu incelendi. Oyun varlığı, gerçek hesap, kullanıcının bilgisayarı/interneti veya gerçek MongoDB kullanılmadı.

## Önce

- `Player` Morphia'nın `players` dokümanı ve `questGlobalVariables` haritasının sahibi; `GameMainQuest` ayrı `quests` dokümanı.
- `QuestManager.setQuestGlobalVarValue`, `incQuestGlobalVarValue`, `decQuestGlobalVarValue` oyuncu haritasını değiştirip `triggerQuestGlobalVarAction` çağırıyor. Bu metot condition/content olayları ile `PacketQuestGlobalVarNotify` gönderiyor fakat bu üç mutasyon yolunda Player kayıt isteği yoktu.
- Gerçek görev aksiyonları `game.quest.exec.ExecSet/Inc/DecQuestGlobalVar` (SET ayrıca liste destekli); diyalog bitiş aksiyonları `game.talk.exec.ExecSet/Inc/DecQuestGlobalVar` üzerinden bu ortak çağrılara ulaşıyor.
- `GameQuest.save()` ana görev dokümanını kaydediyor. `TalkManager.saveTalkToQuest()` da ana görevi kaydediyor. Bunlar, Player dokümanındaki global değişken haritası için yazma isteği değil. Bu nedenle alakasız bir sonraki Player save/autosave gelene kadar global değişkenin kaydı talep edilmeden görev ilerlemesi yayınlanabiliyordu.

## Sonra

Yalnızca üç değişiklik metodu küçük ortak yardımcıya yönlendirildi: mevcut `Player.save()` isteği, eski event ve bildirimin öncesinde çağrılıyor. Değer hesaplamaları, protokol, eventlerin kendi sırası ve varsayılan değer okuma davranışı korundu. `OfferingHelper` gibi kendi kayıt sınırını yöneten çağıranları etkilememek için public `triggerQuestGlobalVarAction` değiştirilmedi.

`Player.save()` mevcut asenkron yazma kuyruğunu kullanır; senkron Mongo durability veya iki ayrı doküman arasında atomik transaction garantisi değildir. Süreç çökmesi, gerçek Mongo kayıt sonrası davranışı ve sürümler arası geçiş ayrıca test edilmelidir.

## Deterministik regresyon

`QuestGlobalVarPersistenceTest` sentetik RecordingPlayer ile gerçek quest/talk dispatcher çağrılarını çalıştırır; kayıt isteği anındaki değişken haritasını ve gerçek `QuestGlobalVarNotify` protobuf bildiriminin değerlerini kaydeder. Listeyle SET, diyalog INC, görev DEC ve salt varsayılan değer okuma kontrolü. Her mutasyonda kayıt isteğinin ilgili bildirimin öncesinde geldiği ve değerlerin değişmediği doğrulanır; salt okuma kayıt/bildirim üretmemeli.

**Gerçek RED/GREEN sonucu (28 Aralık 2026, bulut Java):** önce 1/4 başarılı; üç mutasyon testi beklenen kayıt haritası yerine boş liste buldu. Küçük düzeltme sonrası 4/4 başarılı, 0 hata/atlama. Bu değer, stage4 birleşik koşusunda yalnız bu sınıfın JUnit XML sonucudur; tüm birleşik koşunun veya oyunun başarılı olduğu iddia edilmiyor.

Tekrar üretim:
```sh
./gradlew test -PskipHandbook=1 -PexcludeTags=integration,pending73 \
  --tests '*QuestGlobalVarPersistenceTest'
```

Gerçek oyun adımı: meşru istemci, ayrı doğrulanmış test kaydı ve Mongo hazır olduğunda global değişken değiştiren gerçek görev/diyalog tamamlanmalı; yazma kuyruğu boşalınca Player dokümanı ve görev ilerlemesi birlikte kontrol edilmeli, düzgün yeniden başlatma sonrası aynı global değer ve ödül uygunluğu doğrulanmalı. Çökme ve sürüm geçişi bu testin kapsamı dışındadır.

English: [QUEST_GLOBAL_PERSISTENCE_EN.md](QUEST_GLOBAL_PERSISTENCE_EN.md).
