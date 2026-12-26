package emu.grasscutter.game.talk.exec;

import emu.grasscutter.Grasscutter;
import emu.grasscutter.data.excels.TalkConfigData;
import emu.grasscutter.data.excels.TalkConfigData.TalkExecParam;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.quest.content.ContentCurrentState;
import emu.grasscutter.game.talk.*;

/** Takes the player to a point after a talk. Newer quests write the point out: "[3_1:x,y,z]". */
@TalkValueExec(TalkExec.TALK_EXEC_TRANS_SCENE_DUMMY_POINT)
public final class ExecTransSceneDummyPoint extends TalkExecHandler {
    @Override
    public void execute(Player player, TalkConfigData talkData, TalkExecParam execParam) {
        var param = execParam.getParam();
        if (param == null || param.length < 2) return;

        int sceneId = Integer.parseInt(param[0]);
        var target = ContentCurrentState.parsePoint(param[1], sceneId);
        if (target == null) {
            Grasscutter.getLogger()
                    .debug("Talk {} leads to the unknown point {}.", talkData.getId(), param[1]);
            return;
        }
        player.getWorld().transferPlayerToScene(player, sceneId, target);
    }
}
