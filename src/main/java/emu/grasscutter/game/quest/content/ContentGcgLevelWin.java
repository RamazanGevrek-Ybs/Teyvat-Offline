package emu.grasscutter.game.quest.content;

import static emu.grasscutter.game.quest.enums.QuestContent.QUEST_CONTENT_GCG_LEVEL_WIN;

import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.quest.*;

/** A card game ended; the second number is 1 for a win and 2 for a loss. */
@QuestValueContent(QUEST_CONTENT_GCG_LEVEL_WIN)
public class ContentGcgLevelWin extends BaseContent {
    @Override
    public boolean execute(
            GameQuest quest,
            QuestData.QuestContentCondition condition,
            String paramStr,
            int... params) {
        var expected = condition.getParam();
        return params.length > 1
                && params[0] == expected[0]
                && params[1] == expected[1];
    }
}
