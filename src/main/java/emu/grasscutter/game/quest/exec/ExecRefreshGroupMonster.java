package emu.grasscutter.game.quest.exec;

import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.quest.*;
import emu.grasscutter.game.quest.enums.QuestExec;
import emu.grasscutter.game.quest.handlers.QuestExecHandler;

@QuestValueExec(QuestExec.QUEST_EXEC_REFRESH_GROUP_MONSTER)
public class ExecRefreshGroupMonster extends QuestExecHandler {

    @Override
    public boolean execute(
            GameQuest quest, QuestData.QuestExecParam condition, String... paramStr) {
        if (quest == null || quest.getOwner() == null || quest.getOwner().getScene() == null
                || paramStr == null || paramStr.length == 0 || paramStr[0] == null) return false;
        final int groupId;
        try {
            groupId = Integer.parseInt(paramStr[0]);
        } catch (NumberFormatException ex) {
            return false;
        }
        if (groupId <= 0) return false;
        var scripts = quest.getOwner().getScene().getScriptManager();
        if (scripts == null) return false;
        // Quest refresh may run before the player has streamed in a valid scene group.
        // Use the same authored-group loading path as refreshGroupSuite; leave boss callers unchanged.
        if (scripts.getGroupInstanceById(groupId) == null) {
            if (!scripts.isInit() || scripts.getGroupById(groupId) == null
                    || scripts.getGroupInstanceById(groupId) == null)
                return false;
        }
        return scripts.refreshGroupMonster(groupId);
    }
}
