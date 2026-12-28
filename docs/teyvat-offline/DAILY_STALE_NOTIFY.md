# Stale daily task data / Önceki günün görev bildirimi

**EN.** If current-day generation cannot run, DailyTaskManager intentionally retains the previous board in storage and suppresses WorldOwnerDailyTaskNotify. However PacketDailyTaskDataNotify still reported the stale finished count and claimed bonus. The corrected packet sends a neutral zero/false state for an absent or stale board, without clearing storage or changing grant logic. The ported login test deterministically forces no supported cities, parses the real emitted payload, checks that yesterday's stored state survives and detects the wrong finished count. Old packet code: 8/9 login cases passed, one failed (expected 0, actual 1). Corrected packet: 9/9 passed. Current board payload remains 1/true in the same-day fixture.

**TR.** Yeni günün görevleri üretilemezse DailyTaskManager önceki görevleri koruyor ve görev listesini göstermiyor. Fakat veri bildirimi hâlâ eski tamamlanma sayısı ve bonus alındı işaretini yolluyordu. Yeni kod eski/eksik board için 0/false gönderir; kayıtları ve ödül verme kurallarını değiştirmez. Test, desteklenen şehir olmamasını deterministik kurar ve gerçek paket yükünü çözer. Eski kod 8/9 geçti, bir hata (beklenen 0, gerçek 1); yeni kod 9/9 geçti. Aynı günün gerçek veri bildirimi de kontrol edildi.

- Pinned 7.3 opcodes: 26810 (DailyTaskDataNotify), 5059 (WorldOwnerDailyTaskNotify).
- Reward recovery and score preview tests also passed, 1/1 each.
- Command: `./gradlew test -PskipHandbook=1 -PexcludeTags=integration,pending73 --tests '*DailyTaskLoginSyncTest' --tests '*DailyTaskRewardRecoveryTest' --tests '*DailyTaskScorePreviewTest'`.
- Real client validation pending: day rollover, re-login, four-commission bonus once, incomplete resource board.
