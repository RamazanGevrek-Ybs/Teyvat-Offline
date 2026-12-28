# Inventory acceptance gates / Envanter görev kabul koşulları

**EN.** The actual inventory quantity change path queued only active-step content predicates. The two implemented acceptance conditions `QUEST_COND_PACK_HAVE_ITEM` and `QUEST_COND_ITEM_NUM_LESS_THAN` never received a quantity change event; they could also latch an earlier count and ignore a later change when another prerequisite arrived. The correction uses the existing acceptance index to queue events only for items with matching authored conditions, on both addition and removal, and re-evaluates both predicates as live state when an applicable acceptance event occurs. No required quantity or story condition removed. Synthetic tests exercise the real QuestSystem and QuestManager predicate logic and the real inventory count notification queue; the quest start boundary is recorded rather than executing a full game scene.

**TR.** Gerçek envanter miktarı değişiminde yalnız aktif görev içeriği olayları gönderiliyordu. Uygulanmış iki görev kabul koşulu (`PACK_HAVE_ITEM` ve `ITEM_NUM_LESS_THAN`) miktar değişikliğinden haberdar olmuyor, başka ön koşul sonradan gerçekleşince eski miktar işareti kalabiliyordu. Düzeltme mevcut kabul indeksinden yalnız ilgili eşyalara olay gönderir, bu iki koşulu güncel miktara göre tekrar değerlendirir. Gerekli eşya sayısı ya da görev şartı kaldırılmadı. Sentetik test gerçek QuestSystem/QuestManager koşulunu ve gerçek envanter bildirim kuyruğunu çalıştırır; tam oyun sahnesi yerine görev başlangıç kararını kaydeder.

- First red: 0/3. Initial green attempt 1/3 because fixture used NONE (opcode 0 deliberately not registered). Replaced NONE fixture with an actual registered Adventure Rank prerequisite, retaining assertions.
- Corrected red with old inventory/accept behavior: 0/3; two expected true/false failures and no acceptance event (expected 1, actual 0).
- Corrected green with both changes: 3/3; final targeted suite 25/25.
- Test command: `./gradlew test -PskipHandbook=1 -PexcludeTags=integration,pending73 --tests '*QuestInventoryAcceptTest'`.
- Actual game quest IDs/coverage and performance with full resource packs remain unverified.
