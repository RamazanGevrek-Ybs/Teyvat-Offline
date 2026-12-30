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
    /** A sole required transfer did not apply; the talk must remain retryable. */
    public static final class TransferRejected extends RuntimeException {
        public TransferRejected() { super("Required talk transfer not applied"); }
    }

    @Override
    public void execute(Player player, TalkConfigData talkData, TalkExecParam execParam) {
        var actions = talkData.getFinishExec();
        boolean sole = actions != null && actions.size() == 1 && actions.getFirst() == execParam;
        var param = execParam.getParam();
        if (param == null || param.length < 2) {
            if (sole) throw new TransferRejected();
            return;
        }

        final int sceneId;
        try {
            sceneId = Integer.parseInt(param[0]);
        } catch (NumberFormatException malformed) {
            if (sole) throw new TransferRejected();
            throw malformed;
        }
        var target = ContentCurrentState.parsePoint(param[1], sceneId);
        if (target == null) {
            Grasscutter.getLogger()
                    .debug("Talk {} leads to the unknown point {}.", talkData.getId(), param[1]);
            if (sole) throw new TransferRejected();
            return;
        }
        var world = player.getWorld();
        if (world == null && sole) throw new TransferRejected();
        boolean transferred = world.transferPlayerToScene(player, sceneId, target);
        // Do not pretend the authored action succeeded. Mixed-action atomicity is not established;
        // preserve its existing behavior until its semantics and retry order are verified.
        if (!transferred && sole) throw new TransferRejected();
    }
}
