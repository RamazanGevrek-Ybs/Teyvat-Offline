package emu.grasscutter.game.quest.exec;

import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.quest.*;
import emu.grasscutter.game.quest.enums.QuestExec;
import emu.grasscutter.game.quest.handlers.QuestExecHandler;

@QuestValueExec(QuestExec.QUEST_EXEC_INIT_TIME_VAR)
public class ExecInitTimeVar extends QuestExecHandler {
    @Override
    public boolean execute(
            GameQuest quest, QuestData.QuestExecParam condition, String... paramStr) {
        // Restored native actions include a trailing literal zero; its other values are unknown.
        if (paramStr == null || paramStr.length < 1 || paramStr.length > 2
                || paramStr[0] == null
                || (paramStr.length == 2 && !"0".equals(paramStr[1]))) return false;
        try {
            return quest.getMainQuest().initTimeVar(Integer.parseInt(paramStr[0]));
        } catch (NumberFormatException ignored) {
            return false;
        }
    }
}
