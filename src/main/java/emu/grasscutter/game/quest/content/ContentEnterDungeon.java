package emu.grasscutter.game.quest.content;

import static emu.grasscutter.game.quest.enums.QuestContent.QUEST_CONTENT_ENTER_DUNGEON;

import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.quest.*;

@QuestValueContent(QUEST_CONTENT_ENTER_DUNGEON)
public class ContentEnterDungeon extends BaseContent {

    @Override
    public boolean execute(
            GameQuest quest,
            QuestData.QuestContentCondition condition,
            String paramStr,
            int... params) {
        return matches(condition.getParam(), params);
    }

    /** Missing/zero actual point is legacy/internal unknown evidence, not a verified point. */
    static boolean matches(int[] expected, int[] actual) {
        if (expected == null || expected.length == 0 || actual == null || actual.length == 0
                || expected[0] <= 0 || expected[0] != actual[0]) return false;
        if (expected.length > 1 && expected[1] < 0) return false;
        if (actual.length > 1 && actual[1] < 0) return false;
        return expected.length < 2 || expected[1] == 0
                || actual.length < 2 || actual[1] == 0 || expected[1] == actual[1];
    }
}
