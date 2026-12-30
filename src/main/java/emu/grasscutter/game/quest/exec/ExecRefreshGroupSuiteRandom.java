package emu.grasscutter.game.quest.exec;

import static emu.grasscutter.utils.Utils.random;

import emu.grasscutter.Grasscutter;
import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.quest.*;
import emu.grasscutter.game.quest.enums.QuestExec;
import emu.grasscutter.game.quest.handlers.QuestExecHandler;
import emu.grasscutter.scripts.SceneScriptManager;
import java.util.ArrayList;
import java.util.List;

@QuestValueExec(QuestExec.QUEST_EXEC_REFRESH_GROUP_SUITE_RANDOM)
public class ExecRefreshGroupSuiteRandom extends QuestExecHandler {
    @Override
    public boolean execute(
            GameQuest quest, QuestData.QuestExecParam condition, String... paramStr) {
        if (paramStr == null || paramStr.length < 2
                || paramStr[0] == null || paramStr[1] == null) return false;
        final int sceneId;
        var choices = new ArrayList<int[]>();
        try {
            sceneId = Integer.parseInt(paramStr[0].trim());
            if (sceneId <= 0) return false;
            for (var entry : paramStr[1].split(";", -1)) {
                var fields = entry.split(",", -1);
                if (fields.length < 2) return false;
                int group = Integer.parseInt(fields[0].trim());
                if (group <= 0) return false;
                var suites = new int[fields.length - 1];
                for (int i = 1; i < fields.length; i++) {
                    suites[i - 1] = Integer.parseInt(fields[i].trim());
                    if (suites[i - 1] < 0) return false;
                }
                choices.add(new int[] {group, suites[random.nextInt(suites.length)]});
            }
        } catch (NumberFormatException e) {
            return false;
        }
        var world = quest.getOwner().getWorld();
        if (world == null) return false;
        var scene = world.getSceneById(sceneId);
        if (scene == null) return false;
        var scripts = scene.getScriptManager();
        if (scripts.isDestroyed()) return false;
        if (scripts.isInit()) return apply(quest, scripts, choices);

        // Keep the one authored draw and defer the mutation to the scene's scheduler,
        // following the ordinary REFRESH_GROUP_SUITE initialization contract.
        var dispatchedState = quest.getState();
        scripts.whenInitialized(ready -> {
            if (!ready) return;
            scene.getScheduler().scheduleDelayedTask(() -> {
                if (quest.getState() == dispatchedState
                        && quest.getOwner().getWorld() == world
                        && world.getScenes().get(sceneId) == scene
                        && scripts.isInit() && !scripts.isDestroyed()
                        && !apply(quest, scripts, choices)) {
                    Grasscutter.getLogger().warn(
                            "Quest {} could not apply random suite refresh in scene {}",
                            quest.getSubQuestId(), sceneId);
                }
            }, 1);
        });
        return true;
    }

    private static boolean apply(GameQuest quest, SceneScriptManager scripts, List<int[]> choices) {
        boolean result = true;
        for (var choice : choices) {
            if (!scripts.refreshGroupSuite(choice[0], choice[1], quest)) result = false;
        }
        return result;
    }
}
