# Required talk transfer receipt — TR / EN

## TR

**Durum:** gerçek NPC paketi ve kaynakta mevcut authored transfer yolu için eşlenmiş sunucu testi doğrulandı. Gerçek istemci, kurulu sahne verisi, oyuncu save/MongoDB kabulü bekliyor. Bulut dışında işlem, oyun dosyası indirme, Colab, kredi, gerçek hesap veya canlı kurulum yok.

Kaynak: `restored_talk_execs.json` tek talk 7615901 için tek `TALK_EXEC_TRANS_SCENE_DUMMY_POINT` eylemi ve sahne 3 içeriyor. Fixture gerçek `RestoredTalkExecs.apply()` ile bu repo kaydını yüklüyor; hedef üç koordinatın tam eşleşmesini doğruluyor (hikaye anlatımı yok). `ExecTransSceneDummyPoint`, `World.transferPlayerToScene` dönüşünü yok sayıyor; sahne metadata eksikliği veya transfer ret halinde TalkManager yine konuşmayı kayda alıyor, üç completion olayı üretiyor, NpcTalkRsp success dönüyordu. Hedefe gelmeden ilerleme getirebilir.

Aday: **yalnız tek required transfer action** için eksik/uyumsuz hedef, geçersiz scene, world eksik veya transfer false dönüşü özel red sinyali üretir; normal TalkManager kapanışı rezervasyonu kaldırır, konuşma kaydı ve completion event'leri oluşmaz. HandlerNpcTalkReq gerçek protobuf RET_FAIL döndürür, GCG follow-up çalışmaz. Tekrar talep valid transfer sonrası normal success, save ve üç event. Karışık finish-action zinciri ve sıradan konuşma değişmedi; bunlarda işlem atomikliği ve yeniden deneme henüz kanıtlanmadı. GM/skip akışına sahte tamamlanma eklenmedi. Natural profil no-skip politikası ayrı korunur. Native istemcinin RET_FAIL sonrası yeniden konuşma ekranını açması henüz kabul edilmedi.

| JUnit | Önce | Sonra |
|---|---:|---:|
| Yeni gerçek NPC transfer 5 vaka | 2/5 | 5/5 |
| Candidate7 önceki 615 +5 | 617/620 | 620/620 |

Baseline gerçek World overload'una hedef sahne metadata'sı yokken girdiğinde false döndü; buna rağmen wire retcode0, gerçek parent talks kaydı, bir save ve üç completion callback gerçekleşti. Aynı yanlış sonuç typed transfer false ve yanlış scene-prefix point kontrolünde tekrarlandı. Adayda retcode nonzero, 0 save/event ve konuşma kaydı yok; valid retry gerçek authored hedefe gider. Test; actual HandlerNpcTalkReq, TalkSystem, TalkManager, World metadata kontrolü, gerçek response encode/decode ve kayıt boundary kullanır. Typed girişin son transfer/success, DB save ve callback gözlem sınırları fixture; actual client navigation/handshake ve Mongo yazımı değildir. Aday tam panel 7.300s, 620 started/success, 0 skip/abort/fail.

## EN

**Status:** actual NPC packet, authored conversation transfer and server admission differential, not native-client or MongoDB acceptance. Cloud-only, no user PC, local quota, Colab, game downloads, permanent account or deployment.

The repository's restored talk 7615901 has a single scene-3 transfer action. Tests load that exact action through RestoredTalkExecs.apply and verify its exact coordinates without adding story excerpts. Previously the handler ignored a rejected World transfer and reported success, recorded the talk and emitted all completion callbacks. The candidate rejects only a sole required transfer when malformed, unavailable or not admitted, releases the existing reservation, and returns the native failure response before recording or queueing completion. Mixed action chains and ordinary talks retain their original contract. This is not proof that the client reopens dialogue on failure, nor transactional world/DB durability. Successful retry is proven at the server's typed transfer boundary, not actual client navigation.

Focused tests 2/5→5/5; exact previous 615 plus five new 617/620→620/620, 7.300 seconds. Previous controls unchanged.

## Evidence

Base `ff3ad1e189fab5d948870f8d25a3f674f7e89c0f`; unchanged original three source blobs matched pristine upstream `277606a80aa9816413410ce2c2fc96864e98065c`.
- Exec source commit `0ff3f8a260fa85521fe57425dc7baafe8131f08f`, SHA256 `0e44bae40c0032a1e8a261b869c8ef2d3af1024802beb11a5e687f07c27ceb01`.
- Handler source commit `b502529eafaad364dbdd740ba1586c8cae3a3519`, SHA256 `551cff55b4ed1c4d7a9c192562eb81f01a86408eee64f5fc9387e9f8e586d999`.
- Packet source commit `9eef1c0ccab96e05629d6bee88955df14b05c792`, SHA256 `955671e428b6846d95bf03dd3dd34d33f1e564778b0212a77be1de991e5bceeb`.
- Test commit `7553d16314be2a5a6ddec0eef22c46debc7c329a`, SHA256 `5e43254ac833e798ab00b61e7c6c5cf718f601c19c8fe144c86ba9028bcca26b`.
- Class SHA256: exec `211cc64bcd3ef86e66db536e4f163148452aea9e72021a34d26a205fd94356e5`, nested rejection `6b399275528a4b7c87678a41767901511a0153aa4dfa9ed0c734ac2b32f678f3`, handler `376b2de3b6e9dec44db36e580843df425f3ea3df05308e8f3f054937f4f866be`, packet `c87fa1a6e658bcde557ff2719513467692e11b8b1b4adfed1312397adda74347`.

All four source/test files read back byte-exact from GitHub; compile Java21 with pinned official JAR SHA256 `63839d6ee3ac4e73a1adb28f50d7dc2ca8327da80a202ee300204eb044c7d2c5` and exact candidate7 overlay. New JUnit selector `emu.grasscutter.game.talk.TalkTransferReceiptTest`; append to candidate7 prior class *and method* selectors. Candidate class directory before overlay, same existing repository-default DungeonDrop.json fixture; no game resource download.
