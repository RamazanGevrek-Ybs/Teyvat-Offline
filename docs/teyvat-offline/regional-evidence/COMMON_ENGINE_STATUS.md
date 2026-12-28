# Common engine evidence / Ortak görev motoru kanıtı

Stage 4 adds **four** independently source-fixed and automatically verified common mechanisms. These are not four proven game quests, and no regional quest count/percentage or client status has been promoted.

Aşama 4'te dört ortak mekanizma ayrı olarak SOURCE_FIXED ve otomatik test kapsamında AUTOMATED_VERIFIED. Bunlar dört gerçek görev tamamlandı anlamına gelmez. Bölgesel ilerleme oranı veya CLIENT_VERIFIED durumu yükseltilmedi.

| Mechanism | Synthetic result | Status | Real playtest check / Gerçek oyun |
|---|---|---|---|
| [Inventory accept gate](../INVENTORY_ACCEPT_GATES.md) | 0/3 → 3/3 | AUTOMATED_VERIFIED | Obtain or spend required item, then meet second prerequisite; item alone must not bypass other gates. |
| [Signed local quest variable](../SIGNED_QUEST_VARIABLES.md) | 0/3 → 3/3 | AUTOMATED_VERIFIED | Named quest with actual negative value/slot from authorized data; no fabricated values. |
| [Current local finish and saved recheck](../QUEST_VARIABLE_FINISH_RECOVERY.md) | 0/4 → 4/4 | AUTOMATED_VERIFIED | Variable changes, relog, different parent, other event; no obsolete completion. |
| [Global quest variable persistence](../../QUEST_GLOBAL_PERSISTENCE_TR.md) | 1/4 → 4/4 | AUTOMATED_VERIFIED | Natural authored quest/talk action, logout and restart; actual durable DB state. |

Baseline and final full Story Walk: BLOCKED, not run. Actual game: NOT_TESTED. These cross-cutting fixes can be tested when relevant in every region, but no ID linkage is claimed without permitted data. Continue regional priorities in the main board and the playtest list. [Nod-Krai source audit](../NOD_KRAI_STORY_AUDIT_TR.md) documents exact 602731 blocker chronology and no speculative variable operations.
