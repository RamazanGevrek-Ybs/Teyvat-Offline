package emu.grasscutter.game.quest.conditions;

import emu.grasscutter.Grasscutter;
import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.player.Player;
import java.util.OptionalInt;
import lombok.val;

public abstract class BaseConditionQuestVar extends BaseCondition {

    protected abstract boolean doCompare(int variable, int cond);

    @Override
    public boolean execute(
            Player owner,
            QuestData questData,
            QuestData.QuestAcceptCondition condition,
            String paramStr,
            int... params) {
        var expected = condition == null ? null : condition.getParam();
        if (owner == null || questData == null || expected == null || expected.length < 2)
            return false;
        val index = expected[0];
        val targetValue = expected[1];
        val questVarValue = findQuestVar(owner, questData, index);
        if (questVarValue.isEmpty()) return false;

        Grasscutter.getLogger().debug("questVar {} : {}", index, questVarValue.getAsInt());
        return doCompare(questVarValue.getAsInt(), targetValue);
    }

    /** Retain the protected lookup for extensions; check slot presence before comparing. */
    protected int getQuestVar(Player owner, QuestData questData, int index) {
        val mainQuest = owner.getQuestManager().getMainQuestById(questData.getMainId());
        if (mainQuest == null) return -1;
        if (!mainQuest.hasQuestVarSlot(index)) return -2;
        return mainQuest.getQuestVar(index);
    }

    private OptionalInt findQuestVar(Player owner, QuestData questData, int index) {
        val manager = owner.getQuestManager();
        val mainQuest = manager == null ? null : manager.getMainQuestById(questData.getMainId());
        if (mainQuest == null) {
            Grasscutter.getLogger().debug("mainQuest for quest var not available yet");
            return OptionalInt.empty();
        }
        if (!mainQuest.hasQuestVarSlot(index)) {
            Grasscutter.getLogger()
                    .error("questVar out of bounds for {} index {}", questData.getSubId(), index);
            return OptionalInt.empty();
        }
        return OptionalInt.of(getQuestVar(owner, questData, index));
    }
}
