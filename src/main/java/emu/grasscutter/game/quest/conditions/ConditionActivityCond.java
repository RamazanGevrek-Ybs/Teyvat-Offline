package emu.grasscutter.game.quest.conditions;

import static emu.grasscutter.game.quest.enums.QuestCond.QUEST_COND_ACTIVITY_COND;

import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.quest.QuestValueCond;

@QuestValueCond(QUEST_COND_ACTIVITY_COND)
public class ConditionActivityCond extends BaseCondition {

    @Override
    public boolean execute(
            Player owner,
            QuestData questData,
            QuestData.QuestAcceptCondition condition,
            String paramStr,
            int... params) {
        if (owner == null || condition == null || condition.getParam() == null
                || condition.getParam().length < 2) return false;
        int activityCondId = condition.getParam()[0];
        int targetState = condition.getParam()[1];
        var activities = owner.getActivityManager();
        // Activity data may not be loaded during early login/birth acceptance rechecks.
        return activities != null && activityCondId > 0 && (targetState == 0 || targetState == 1)
                && activities.meetsCondition(activityCondId) == (targetState == 1);
    }
}
