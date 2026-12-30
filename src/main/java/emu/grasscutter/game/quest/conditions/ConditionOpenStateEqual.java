package emu.grasscutter.game.quest.conditions;

import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.quest.QuestValueCond;
import emu.grasscutter.game.quest.enums.QuestCond;

@QuestValueCond(QuestCond.QUEST_COND_OPEN_STATE_EQUAL)
public class ConditionOpenStateEqual extends BaseCondition {

    @Override
    public boolean execute(
            Player owner,
            QuestData questData,
            QuestData.QuestAcceptCondition condition,
            String paramStr,
            int... params) {
        var expected = condition == null ? null : condition.getParam();
        if (owner == null || expected == null || expected.length < 2 || expected[0] <= 0
                || owner.getOpenStates() == null) return false;
        // No saved state is not proof of an explicit state value, including zero.
        var value = owner.getOpenStates().get(expected[0]);
        return value != null && value == expected[1];
    }
}
