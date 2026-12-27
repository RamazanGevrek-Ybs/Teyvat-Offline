package emu.grasscutter.game.quest.content;

import static emu.grasscutter.game.quest.enums.QuestContent.QUEST_CONTENT_GCG_GUIDE_PROGRESS;

import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.quest.*;

/** The player finished this many lessons of a group of card games. */
@QuestValueContent(QUEST_CONTENT_GCG_GUIDE_PROGRESS)
public class ContentGcgGuideProgress extends BaseContent {
    @Override
    public boolean execute(
            GameQuest quest,
            QuestData.QuestContentCondition condition,
            String paramStr,
            int... params) {
        var expected = condition.getParam();
        return params.length > 1
                && params[0] == expected[0]
                && params[1] == condition.getCount();
    }
}
