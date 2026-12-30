package emu.grasscutter.game.quest.exec;

import emu.grasscutter.Grasscutter;
import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.quest.*;
import emu.grasscutter.game.quest.enums.QuestExec;
import emu.grasscutter.game.quest.handlers.QuestExecHandler;
import emu.grasscutter.game.world.Scene;
import java.util.Collection;
import java.util.List;

@QuestValueExec(QuestExec.QUEST_EXEC_UNREGISTER_DYNAMIC_GROUP)
public class ExecUnregisterDynamicGroup extends QuestExecHandler {

    @Override
    public boolean execute(
            GameQuest quest, QuestData.QuestExecParam condition, String... paramStr) {
        // The second flag is optional, and it may be missing, as in the cleanup of MQ18000.
        if (paramStr == null || paramStr.length == 0) return false;
        int[] groupIds = ExecTargets.parse(paramStr[0]);
        if (groupIds.length == 0 || quest == null || quest.getOwner() == null) return false;
        var world = quest.getOwner().getWorld();
        if (world == null) return false;

        var parent = quest.getMainQuest();
        if (parent == null || quest.getOwner().getQuestManager().getMainQuestById(parent.getParentQuestId()) != parent) return false;
        boolean changed = unregisterAndReport(
                List.copyOf(world.getScenes().values()),
                parent.getQuestGroupSuites(),
                groupIds);
        // Actions are queued after the quest state is saved; persist the removed override now.
        // Do not resurrect a quest that was removed or replaced during deferred execution.
        if (changed && quest.getOwner().getQuestManager().getMainQuestById(parent.getParentQuestId()) == parent) parent.save();
        return true;
    }

    static boolean unregisterAndReport(
            Collection<Scene> scenes, List<QuestGroupSuite> savedSuites, int... groupIds) {
        boolean changed = false;
        for (int groupId : groupIds) {
            // The player may be somewhere else by now, for example in the domain of the quest.
            for (var scene : scenes) {
                if (scene.getLoadedGroups().stream().noneMatch(group -> group.id == groupId))
                    continue;
                scene.unregisterDynamicGroup(groupId);
                Grasscutter.getLogger()
                        .debug("Unregistered group {} in scene {}", groupId, scene.getId());
            }
            // Otherwise the next login would bring the group back.
            if (savedSuites != null) changed |= savedSuites.removeIf(saved -> saved.getGroup() == groupId);
        }
        return changed;
    }

    static void unregister(Collection<Scene> scenes, List<QuestGroupSuite> savedSuites, int... groupIds) {
        unregisterAndReport(scenes, savedSuites, groupIds);
    }
}
