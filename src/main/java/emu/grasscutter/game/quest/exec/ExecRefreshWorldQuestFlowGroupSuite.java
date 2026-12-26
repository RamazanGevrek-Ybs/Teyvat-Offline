package emu.grasscutter.game.quest.exec;

import emu.grasscutter.Grasscutter;
import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.quest.GameQuest;
import emu.grasscutter.game.quest.QuestValueExec;
import emu.grasscutter.game.quest.enums.QuestExec;
import emu.grasscutter.game.quest.handlers.QuestExecHandler;
import emu.grasscutter.scripts.SceneScriptManager;

/** Moves flow groups on: "group,suite" pairs without a scene, the group's number names it. */
@QuestValueExec(QuestExec.QUEST_EXEC_REFRESH_WORLD_QUEST_FLOW_GROUP_SUITE)
public class ExecRefreshWorldQuestFlowGroupSuite extends QuestExecHandler {
    @Override
    public boolean execute(GameQuest quest, QuestData.QuestExecParam condition, String... params) {
        var world = quest.getOwner().getWorld();
        if (world == null || params == null) return false;
        boolean valid = false;
        for (var param : params) {
            for (var entry : param.split(";")) {
                var pair = entry.split(",");
                if (pair.length != 2) continue;
                final int groupId, suite;
                try {
                    groupId = Integer.parseInt(pair[0].trim());
                    suite = Integer.parseInt(pair[1].trim());
                } catch (NumberFormatException e) {
                    continue;
                }
                var scene = world.getSceneById(sceneOf(groupId));
                if (scene == null) continue;
                var scripts = scene.getScriptManager();
                valid = true;
                if (scripts.isInit()) apply(quest, scripts, groupId, suite);
                else
                    scripts.whenInitialized(ready -> {
                        if (!ready) return;
                        // Changes belong on the scene's scheduler, never on its loader thread.
                        scene.getScheduler()
                                .scheduleDelayedTask(
                                        () -> {
                                            if (!scripts.isDestroyed())
                                                apply(quest, scripts, groupId, suite);
                                        },
                                        1);
                    });
            }
        }
        return valid;
    }

    private static void apply(GameQuest quest, SceneScriptManager scripts, int groupId, int suite) {
        if (!scripts.goToFlowSuite(groupId, suite))
            Grasscutter.getLogger()
                    .warn(
                            "Quest {} could not move flow group {} to suite {}",
                            quest.getSubQuestId(),
                            groupId,
                            suite);
    }

    /** Open-world groups carry their scene twice: 133303011 lies in scene 3, 155005001 in 5. */
    static int sceneOf(int groupId) {
        return groupId / 1_000_000 % 10;
    }
}
