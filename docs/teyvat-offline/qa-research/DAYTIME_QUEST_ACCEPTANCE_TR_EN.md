# Daytime quest acceptance / Gündüz görev kabul koşulu

Exact QA10 base `9a6cbdfa19dbab469126e891cec09d107dcbfaf1`, production `0a3891da8279b6aa7d2d977f0429d0a24e754327`, `da2a4267323105936fec724f3426122142b68792`, test `9777a9bc9a1a216abbb881a1667d72e03934d32c`. **Server QA candidate only, no deployment, native client, actual account or downloaded game assets.**

## Türkçe
Depodaki `src/main/resources/quests/restored_accept_conditions_5_0.json` kaydı 2074201 için AND: 2074208 durum3, IS_DAYTIME 1, 99902 durum3. Mevcut ConditionIsDaytime kodu 06–18 saatlerini dahil kabul eder. Ancak QA10 ana kaynakta QUEST_COND_IS_DAYTIME yayınlayan olay yok ve bu koşul QuestManager'da canlı kontrol listesinde değil. Dolayısıyla iki görev bitmiş ve gündüz olsa bile kabul gerçekleşmeyebilir; daha önce latch edilmiş gündüz durumu da gece olmasına rağmen son koşulda yanlış kalabilir.

Kaynak düzeltmesi: QuestManager'ın mevcut saatlik kontrolüne yalnız ilk saat gözlemi veya gözlemlenen gündüz/gece geçişinde ilgili mevcut koşul anahtarı 1/0 ile wake-up ekle. Mevcut GAME_TIME_TICK sıklığı değişmez; dünya zamanı değiştirilmez. Daytime kabulü canlı kontrol olduğundan olay kuyruğu gecikirse eski saat değil gerçek mevcut saat okunur. Paylaşılan ConditionIsDaytime saati mevcut 6..18 dahil politikasıyla karşılaştırır; dünya yok veya flag geçersiz ise false. Oyun tasarımındaki gerçek gündüz sınırı ayrıca doğrulanmadı; eski davranış aynen korunur. Bir dünya saati gözleminden diğerine aradaki gündüz/gece tamamen atlanırsa yeni durum aynı kaldığında wake-up üretme garantisi yoktur; normal state events bu koşulu yine canlı kontrol eder.

Gerçek restore JSON satırı doğrudan okundu. Sentetik prerequisite durumları ve hedef start sınırı, gerçek QuestManager olay kuyruğu, gerçek QuestSystem, gerçek koşul indexi ve addQuest kabul akışı kullanıldı. Gün 05→06 yüklenmiş saat geçişi hedefi gerçekten normal addQuest yoluyla başlattı; ilk görülen gündüz saati de çalıştı. Eksik prerequisite ve gece durumunda kabul yok; geciktirilmiş sabah olayı geceye sarktığında başlamıyor. Tekrarlanan saat/sonraki gün tekrar başlatmıyor. Hiçbir görev force-finish yapılmadı; tam görev akışı, istemci, oturum açma, gerçek DB henüz sınanmadı.

## English
The repository's actual restored acceptance row 2074201 requires finished states 2074208 and 99902 plus IS_DAYTIME=1. QA10 had an existing condition evaluator with inclusive hours 6..18, but no event producer and no live-gate recheck. Normal prerequisite completion could remain blocked even during daytime; a previously matched day condition could remain latched into the night.

The existing hourly tick now additionally wakes the indexed day/night condition on first observed hour or an observed day/night transition when a world exists. It does not alter clock passage, existing GAME_TIME_TICK cadence, or any prerequisite state. The condition re-reads actual current world time when handled; missing world/malformed flag fails closed. The old inclusive 6..18 policy is preserved, not newly asserted as official behavior. A jump that skips an entire opposite period and lands in the same observed daytime status does not guarantee a new wake-up; ordinary state events recheck the live gate.

Tests parse the exact restoration row and use synthetic saved prerequisite actors and target start endpoint, actual indexed QuestManager asynchronous dispatch, actual QuestSystem evaluation and actual addQuest admission. Natural clock 05→06 and first observed daytime each admit once, one missing prerequisite remains blocked, a delayed morning event cannot admit at night, repeated clock cycles do not restart. No forced completion, user save, client or native DB used.

## Actual matched results / Gerçek eşlenmiş sonuçlar

| Panel | Baseline | Candidate |
|---|---:|---:|
| Focused JUnit | 2/8 | 8/8 |
| Exact QA10 unchanged full panel + same eight | 1083/1089 | 1089/1089 |

0 skipped/aborted; full engine 9.286 s baseline and 11.115 s candidate. Same QA10 fidelity overlay, official v16 and original package Lombok configs. Only QuestManager and ConditionIsDaytime from the candidate override. Repository default test fixture only, no game assets. Test class `emu.grasscutter.game.quest.DaytimeQuestAcceptanceTest`. Source SHA256 QuestManager `78e372e3492e80183f28e3d18b8fb9500afe4f1f7c9aa7b26cf5deef8dbec9a4`, Condition `760ba4a41b84d8bdc3079d5eec756666bc80b917ddab6ffb1441da87aea3b9ed`, test `b15a23dd70e8b05b37a0a3a6a3a752b4b2420823027014b793970468e56c85e6`. Integration: preserve all QA10 QuestManager code, only import, checkGameTimeWindow and isLiveAcceptCondition list addition; new condition helper/validation separate.
