package emu.grasscutter.game.quest.exec;

import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.quest.*;
import emu.grasscutter.game.quest.enums.QuestExec;
import emu.grasscutter.game.quest.handlers.QuestExecHandler;
import emu.grasscutter.scripts.SceneScriptManager;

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
        var owner = quest.getOwner();
        var scene = owner.getScene();
        var scripts = scene.getScriptManager();
        if (scripts == null || scripts.isDestroyed()) return false;
        if (scripts.isInit()) return refresh(scripts, groupId);

        // A valid scene can still be initializing when the quest's deferred action runs.
        // Do not resolve group metadata on the loading thread or mutate an abandoned scene.
        var world = owner.getWorld();
        var parent = quest.getMainQuest();
        var state = quest.getState();
        if (world == null || parent == null || state == null
                || owner.getQuestManager().getMainQuestById(parent.getParentQuestId()) != parent
                || world.getScenes().get(scene.getId()) != scene) return false;
        scripts.whenInitialized(ready -> {
            if (!ready) return;
            scene.getScheduler().scheduleDelayedTask(() -> {
                if (owner.getWorld() == world
                        && owner.getScene() == scene
                        && world.getScenes().get(scene.getId()) == scene
                        && owner.getQuestManager().getMainQuestById(parent.getParentQuestId()) == parent
                        && quest.getState() == state
                        && scripts.isInit()
                        && !scripts.isDestroyed()) {
                    refresh(scripts, groupId);
                }
            }, 1);
        });
        return true; // accepted for later readiness, not a completed refresh
    }

    private boolean refresh(SceneScriptManager scripts, int groupId) {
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
