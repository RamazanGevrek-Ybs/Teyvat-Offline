# Second complete discovery pass / İkinci keşif koşusu
29 Dec 2026, 19:12–19:42 TRT. **Comparable discovery only, not natural gameplay.** Same compiled original StoryWalkFromChapterTest class SHA256 94029d7d8cbe049ae17394e7631fc1fda98ce3e5d93d727674ffaca5696d9f97, fresh prologue, same local resource directory, different Stage5f candidate overlay and playtest overlay. Separate physical Mongo27093 loopback, new named synthetic snapshot. No user save or client access. Candidate JUnit 1/1 exit0, 1821.603s versus baseline1810.548s, both ended because original walker ran out of rounds (6000). Not all quests fulfilled. Timing is not benchmark-quality because hardware constraints differ.

| Metric | Baseline Stage4 | Stage5f pass2 | Delta |
|---|---:|---:|---:|
| Journal finished states | 5967 | 5965 | -2 |
| Done (simulated) | 5841 | 5839 | -2 |
| Forced | 50 | 50 | 0 |
| Unplayable/skip | 76 | 76 | 0 |
| Seeded | 0 | 0 | 0 |
| Main maps | 833 | 833 | 0 |
| Reported finished main | 745 | 745 | 0 |
| Waiting | 75 | 75 | 0 |
| Unfinishable subset | 2 | 2 | 0 |
| Adventure rank | 41 | 41 | 0 |
| Async trial avatar fixture warnings | 43 | 43 | 0 |
| Real native-client proof in this pass | 0 | 0 | 0 |

Five numerical sub-ID state transitions in validated comparator: 400005 done→waiting; 400006 done→unstarted; 400007 waiting→unstarted; 1203511 done→active; 7155507 unstarted→done. 5838 previously done stayed done. **No broad coverage improvement** in original synthetic walker. Five exact changes should be diagnosed, not called real regressions/fixes without independent source/actual-server proof. 400005/400006/400007 are one ordered chain and not three independent defects: source accept conditions establish dependencies. Both runs started 400005 at the final trace second (1786s baseline,1792s candidate), baseline emitted remaining two finishes in same second, new runner exhausted rounds before the downstream transitions. That is a strong cutoff/order suspect, not a demonstrated native bug. 1203511 active after 1203510, shared talk ID1203510; started at1575s baseline (finished same second),1580s candidate (no finish). Investigate shared talk/recheck and race separately, do not fake replay. 7155507 actual discovery start+finish at10s, source OR/combination of Lua and add-progress conditions; no native validation.

Trace counters differ slightly from final journals because repeats/rewinds: baseline start6271/finish6036/fail64, distinct finish5975; candidate start6269/finish6034/fail63, distinct finish5973. Comparator enforces journal IDs exactly match finished states and waiting consistency; candidate SHA256 b474e8026ae6f1bf8417f1a47db4691da6b118f8bd2fe1dc9f3053f5e2f802b9, text e31868d23ccdb539ea85e6e21ab00a6c3163eb940f024b334a1f4eb392c58d4b; baseline JSON ef84e02873fd3568ab8bbb3e62f0648eff8108c1d80bc614f68bf4c17c17d74e. Comparison implementation [206a96c](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/206a96c836cb0959f03f7b4060e8c0390734accb/docs/teyvat-offline/qa-research/STORY_WALK_COMPARISON_TOOL.md) ran actual two journals. Exact Stage5f overlay SHA2bcd01bb5e6d0cd328b17df981fc7d6685ec24d159412d94abdea3f697c01f19, playtest1769edf7afa7d7f7c9186ca7edb74d50d737c4579ab8574ba58ce963b1713a54, base JAR aa666823836a2a6da80af549518da0371916e55850620af3cf03360cd31c010c. 362 thermal/RAM samples, max88C, min available1874MiB, max total swap1578MiB; no safety stop. Final CPU52C, RAM3.9GiB available. Synthetic named snapshot stage5f-discovery-pass2-20261229 log confirms 5965 steps, AR41; Mongo shutdown confirmed. Snapshot readback/restore remains to verify. Both original protected backups SHA256 verified.

**TR:** İkinci keşif koşusu 30:22'de tamamlandı. Genel simüle sonuç iyileşmedi, net -2. 50 zorla, 76 atlanmış, 75 bekleyen değişmedi; beş ID durum farkı var. 400005→400006→400007 bağlantılı zincirin farkı tur sayısı sınırına denk geldi, bir gerçek oyun regresyonu olarak sayılmadı. 1203511 ayrı ortak konuşma olayı araştırılıyor. Hedefli gerçek sunucu testlerinin başarısı korunuyor, genel keşif raporu doğal oynanış kanıtı değil. Çalışan kullanıcı sunucusuna kurulmadı, gerçek save yedekleri doğrulandı.


## 19:45 TRT — Actual isolated snapshot archive and readback
Stopped candidate physical Mongo copy reopened on loopback27094. Snapshot journal BSON exactly matched all5965 ordered JSON entries and rank41. New gzip archive SHA256 0ab00c901b749f6f8c23baaa008fe81846ed68b2dded2c53fc969abd91f9f6bf; gzip integrity and dry-run passed. Restored archive to independent synthetic namespace without drop; 8005/8005 docs restored, zero failed, exact sorted extended BSON documents match across10/10 collections. Copy Mongo stopped after verification. This is data-level restore only, not Player login or native replay. Local archive path in project runtime, no raw BSON or saves uploaded. TR: 5965 adımlık journal birebir, 8005 belge ve 10 koleksiyon eksiksiz geri okundu; gerçek oyuncu kaydına dokunulmadı.