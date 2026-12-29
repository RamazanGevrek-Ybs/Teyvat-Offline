package emu.grasscutter.game.quest.exec;

import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.quest.*;
import emu.grasscutter.game.quest.enums.QuestExec;
import emu.grasscutter.game.quest.handlers.QuestExecHandler;

@QuestValueExec(QuestExec.QUEST_EXEC_UNLOCK_AREA)
public class ExecUnlockArea extends QuestExecHandler {
    @Override
    public boolean execute(
            GameQuest quest, QuestData.QuestExecParam condition, String... paramStr) {
        if (paramStr == null || paramStr.length < 2
                || paramStr[0] == null || paramStr[1] == null) return false;
        final int sceneId;
        var areaIds = new java.util.LinkedHashSet<Integer>();
        try {
            sceneId = Integer.parseInt(paramStr[0].trim());
            if (sceneId <= 0) return false;
            // Native action 7212301 names several areas in one comma-separated parameter.
            // Validate the entire list before changing any player state.
            for (var token : paramStr[1].split(",", -1)) {
                int areaId = Integer.parseInt(token.trim());
                if (areaId <= 0) return false;
                areaIds.add(areaId);
            }
        } catch (NumberFormatException e) {
            return false;
        }
        var progress = quest.getOwner().getProgressManager();
        for (int areaId : areaIds) progress.unlockSceneArea(sceneId, areaId);

        // Done.
        return true;
    }
}
