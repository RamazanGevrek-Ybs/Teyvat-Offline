package emu.grasscutter.game.quest.exec;

import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.quest.*;
import emu.grasscutter.game.quest.enums.QuestExec;
import emu.grasscutter.game.quest.handlers.QuestExecHandler;

/** Shows the scenery a quest only needs while it runs: scene, kind, id. */
@QuestValueExec(QuestExec.QUEST_EXEC_ADD_SCENE_TEMP_RES)
public final class ExecAddSceneTempRes extends QuestExecHandler {
    /** The id is a scene tag. The other kinds are not known, and nothing here loads them. */
    private static final String SCENE_TAG = "5";

    @Override
    public boolean execute(
            GameQuest quest, QuestData.QuestExecParam condition, String... params) {
        if (params.length < 3 || !SCENE_TAG.equals(params[1])) return true;
        quest.getOwner()
                .getProgressManager()
                .addTemporarySceneTag(Integer.parseInt(params[0]), Integer.parseInt(params[2]));
        return true;
    }
}
