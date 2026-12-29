# Snezhnaya-labeled chapter band: first actual server fixtures / İlk gerçek sunucu testleri

2026-12-29 18:35 TRT. The chapter ID band 1700–1707 is the present roadmap mapping, not a verified statement of regional story completeness. 28 main entries, 674 raw child entries in local 7.3.0 metadata; discovery previously recorded 459 simulated completions, 27 forced, 52 unplayable (not comparable with native coverage). Local metadata 186 talk, 95 plot, 49 distinct Lua notify keys, 10 dungeon conditions, 11 scene-presence conditions; counts are conditions, not distinct finished quests. Exact local Lua sender scan found 9 distinct quoted AddQuestProgress keys out of 49, dynamic senders possible. No game assets or dialogue text copied.

## Actual isolated two-account batch

Stage5e 1ef8ac137c506858130299fb613da651efb38a69 with hardened batch 4ad1c456. Both test-only quests were explicitly seeded, not accepted by natural preceding gameplay. Two authored scene3 entrances offer dungeon1322 to scene20353, each single-purpose condition requires its own entrance. One real server boot, separate accounts, newly owned physical DB.

| Scenario | Correct condition | Other authored entrance condition | Ownership after logout |
|---|---|---|---|
| Point2025 | 700903 FINISHED | 700501 UNFINISHED | 1 account,1 player,0 active |
| Point2029 | 700501 FINISHED | 700903 UNFINISHED | 2 accounts,2 players,0 active |

Exit0, marker SNEZH_TWO_POINT_BATCH_PASS. Real handler entry, actual post-entry handshake and quest event processing. Recording transport 160/62 and 160/553 login/scene writes; no real client or authentication. This demonstrates Stage5d point-provenance correction retained in Stage5e also works in two independent late-chapter fixtures; no new production patch, combat/clear/rewards or full story claim. Thai textmap missing nonfatal warning. Neither original client nor save altered.

**TR:** 1700–1707 bölüm bandında iki ayrı gerçek sunucu senaryosu geçti. Aynı zindanın iki geçerli girişinde yalnız doğru görev ilerledi; diğer görev açık kaldı. Her iki test sonrasında hesap/kayıt sahipliği, aktif oyuncu sıfır kontrolü geçti. Başlangıç koşulları sentetik test için hazırlanmıştır. Bölge adı eşlemesi ve hikâyenin tamamı doğal istemcide doğrulanmadı. Görev mekanikleri için sıradaki araştırma: 701311 yerel kaynakta tek düşman ve doğal Lua ilerleme anahtarı; 700905 yetkilendirilmiş kaynakta sahne20353 worktop seçimi. Doğal kabul ön koşullarını ayrıca izlemek gerekir.