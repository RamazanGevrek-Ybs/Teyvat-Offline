package emu.grasscutter.game.quest.exec;

import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.quest.*;
import emu.grasscutter.game.quest.enums.QuestExec;
import emu.grasscutter.game.quest.handlers.QuestExecHandler;

@QuestValueExec(
        value = QuestExec.QUEST_EXEC_SET_QUEST_VAR,
        aliases = QuestExec.QUEST_EXEC_UPDATE_PARENT_QUEST_REWARD_INDEX)
public class ExecSetQuestVar extends QuestExecHandler {
    @Override
    public boolean execute(
            GameQuest quest, QuestData.QuestExecParam condition, String... paramStr) {
        if (condition.getType() == QuestExec.QUEST_EXEC_UPDATE_PARENT_QUEST_REWARD_INDEX)
            return quest.getMainQuest().updateRewardIndex(paramStr);
        return mutateAndSave(quest, QuestExec.QUEST_EXEC_SET_QUEST_VAR, paramStr);
    }

    static boolean mutateAndSave(GameQuest quest, QuestExec operation, String... params) {
        if (quest == null || params == null || params.length < 2) return false;
        final int index, value;
        try {
            index = Integer.parseInt(params[0]);
            value = Integer.parseInt(params[1]);
        } catch (NumberFormatException invalid) {
            return false;
        }
        var parent = quest.getMainQuest();
        if (parent == null || !parent.hasQuestVarSlot(index) || quest.getOwner() == null) return false;
        var manager = quest.getOwner().getQuestManager();
        if (manager.getMainQuestById(parent.getParentQuestId()) != parent) return false;
        switch (operation) {
            case QUEST_EXEC_SET_QUEST_VAR -> parent.setQuestVar(index, value);
            case QUEST_EXEC_INC_QUEST_VAR -> parent.incQuestVar(index, value);
            case QUEST_EXEC_DEC_QUEST_VAR -> parent.decQuestVar(index, value);
            default -> { return false; }
        }
        // Quest execs are queued after the quest transition's own save. Persist this new state,
        // as the batch and closed-random actions do, before the queued variable events are handled.
        // Avoid writing a removed/replaced parent from an obsolete queued action.
        if (manager.getMainQuestById(parent.getParentQuestId()) != parent) return false;
        parent.save();
        return true;
    }
}
