# Discovery pass2 blocker prioritization / İkinci turun engel önceliklendirmesi

29 Dec 2026 ~19:55 TRT. Uses completed pass2 journal, local QuestExcelConfigData, MainQuestExcelConfigData and corresponding BinOutput/Quest additional subquest rows (no data or narrative exported). Counts are per discovered sub-ID; multiple conditions possible, so condition counts not additive. The "main story band candidate" classification is a source mapping heuristic for no explicit type and chapter/series IDs 1000–1799, not official gameplay completeness. Explicit LQ/WQ from local source retained.

| Discovery category | Total | Main-band candidate | LQ | WQ |
|---|---:|---:|---:|---:|
| Waiting | 75 | 2 | 11 | 62 |
| Forced | 50 | 42 | 5 | 3 |
| Unplayable | 76 | 57 | 8 | 11 |

Main-band waiting: 101906 (chapter1207, state dependency101901 active), 400005 (chapter1402, COMPLETE_TALK; at run cutoff, exact actor/client evidence pending). This only classifies existing journal, not all 7.3 story tasks/regions.

Effective finish condition inventory (Excel when nonempty, BinOutput when Excel empty; approximation of source merge, validate actual runtime per fixture):
- Forced: 18 CLEAR_GROUP_MONSTER (12 of the early main cases earlier already actual server evidence; old walker cannot simulate real groups), 15 PRESENT_AT_SPECIFIC_SCENE, 12 GLOBAL_VAR_EQUAL, 3 GLOBAL_VAR_GREATER, 2 ADD_QUEST_PROGRESS, 1 COMPLETE_ANY_TALK, 1 WIDGET_ATTACHED, 1 GADGET_STATE_CHANGE.
- Unplayable: 32 COMPLETE_TALK, 27 LUA_NOTIFY, 19 FINISH_PLOT, 2 QUEST_STATE_EQUAL, 1 QUEST_VAR_GREATER.
- Waiting: 17 QUEST_STATE_EQUAL,10 ADD_QUEST_PROGRESS,9 QUEST_VAR_EQUAL,6 GADGET_STATE_CHANGE,5 PRESENT_AT_SPECIFIC_SCENE,5 ENTER_MY_HOME_WORLD,4 each COMPLETE_TALK/CLEAR_GROUP_MONSTER/TIME_VAR_PASS_DAY/GLOBAL_VAR_EQUAL,3 FINISH_PLOT,2 each ITEM_NUM_EQUAL/PARENT_QUEST_STATE_EQUAL, others singleton.
- **Not missing authored data by default:** all23 forced and44 unplayable rows that appeared empty in raw Excel have nonempty BinOutput finishCond. Existing QuestData.applyFrom explicitly falls back to additional data. Do not treat them as gaps or reconstruct missing scenes.

Next high-value source-backed tests: scene-presence 302903/303103 both expect1075, exact scene3 PersonalSceneJumpPoint579 (fixture68899c3). Valid handler/actual server scene evidence, controlled previous token negative before acknowledgement. Later entries1159 and scene20375/20376/20378/20396 have authored personal or dungeon points; prioritize common scene mechanism. BinOutput globals12/3 should trace source quest actions, not assume values. Client-only plot/talk remains genuine native evidence need; no force to make chart green.

TR: 75 bekleyen kaydın çoğu dünya/karakter görevleri, ancak 50 zorla ve76 atlanmış kayıtta ana hikâye bandı adayları fazla. Özellikle 15 sahne varlığı ve12 global değişken koşulu ortak mekanik olarak araştırılabilir. Excel'de koşul boş olan67 satırın tamamında BinOutput'ta koşul var; sırf Excel boş diye kaynak eksikliği denemez. Bu bir kaynak/keşif önceliğidir, doğal oynanış oranı değildir.