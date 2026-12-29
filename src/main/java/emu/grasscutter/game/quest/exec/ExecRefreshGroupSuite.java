package emu.grasscutter.game.quest.exec;

import emu.grasscutter.Grasscutter;
import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.quest.GameQuest;
import emu.grasscutter.game.quest.QuestValueExec;
import emu.grasscutter.game.quest.enums.QuestExec;
import emu.grasscutter.game.quest.handlers.QuestExecHandler;
import emu.grasscutter.scripts.data.SceneGroup;
import java.util.Arrays;
import java.util.function.BooleanSupplier;

/** Apply native group-suite actions after scene scripts initialize, without timed polling. */
@QuestValueExec(QuestExec.QUEST_EXEC_REFRESH_GROUP_SUITE)
public class ExecRefreshGroupSuite extends QuestExecHandler {
    @Override
    public boolean execute(GameQuest quest, QuestData.QuestExecParam condition, String... params) {
        if (params == null || params.length < 2) {
            Grasscutter.getLogger()
                    .warn(
                            "Quest {} refresh-group-suite exec has invalid params {}",
                            quest.getSubQuestId(),
                            Arrays.toString(params));
            return false;
        }
        final int sceneId;
        try {
            sceneId = Integer.parseInt(params[0]);
        } catch (NumberFormatException e) {
            return false;
        }
        if (sceneId <= 0 || quest.getOwner().getWorld() == null) return false;
        var world = quest.getOwner().getWorld();
        var scene = world.getSceneById(sceneId);
        if (scene == null) return false;
        var scripts = scene.getScriptManager();
        var dispatchedState = quest.getState();
        boolean retryFailedQuestSuite = isSelfRollbackFailureRefresh(quest, condition)
                && Arrays.equals(condition.getParam(), params);

        if (!scripts.isInit()) {
            scripts.whenInitialized(ready -> {
                if (!ready) {
                    Grasscutter.getLogger()
                            .warn(
                                    "Quest {} could not refresh group suite: scene {} scripts unavailable",
                                    quest.getSubQuestId(),
                                    sceneId);
                    return;
                }
                // Execute mutations on the scene scheduler, never its loader thread.
                scene.getScheduler()
                        .scheduleDelayedTask(
                                () -> {
                                    if (quest.getState() == dispatchedState
                                            && quest.getOwner().getWorld() == world
                                            && world.getScenes().get(sceneId) == scene
                                            && !scripts.isDestroyed()) {
                                        // No retry-death reset after an unverified deferred scene
                                        // transition: the quest may have restarted again meanwhile.
                                        apply(quest, params, sceneId, scene, false);
                                    }
                                },
                                1);
            });
            return true;
        }
        return apply(quest, params, sceneId, scene, retryFailedQuestSuite
                && quest.getState() == emu.grasscutter.game.quest.enums.QuestState.QUEST_STATE_UNFINISHED);
    }

    // The action object is the exact entry supplied by GameQuest.executeActions. Do not treat
    // merely equal begin/finish entries, login reload, or another quest's rollback as retry.
    static boolean isSelfRollbackFailureRefresh(GameQuest quest, QuestData.QuestExecParam action) {
        if (quest == null || action == null || quest.getQuestData() == null
                || action.getType() != QuestExec.QUEST_EXEC_REFRESH_GROUP_SUITE) return false;
        var fail = quest.getQuestData().getFailExec();
        var begin = quest.getQuestData().getBeginExec();
        if (fail == null || begin == null || action.getParam() == null) return false;
        // Require exact same authored scene/group/suite refresh as begin, and the self-rollback
        // must be earlier in the fail list (the actual quest executor runs these in order).
        if (begin.stream().noneMatch(entry -> entry != null
                && entry.getType() == QuestExec.QUEST_EXEC_REFRESH_GROUP_SUITE
                && Arrays.equals(entry.getParam(), action.getParam()))) return false;
        boolean rolledBackSelf = false;
        for (var entry : fail) {
            if (entry == action) return rolledBackSelf;
            if (entry != null && entry.getType() == QuestExec.QUEST_EXEC_ROLLBACK_QUEST
                    && entry.getParam() != null && entry.getParam().length > 0
                    && Integer.toString(quest.getSubQuestId()).equals(entry.getParam()[0]))
                rolledBackSelf = true;
        }
        return false;
    }

    /** Keep a group visible only while a successful quest suite override owns it. */
    static boolean pinAfterRefresh(
            boolean oldPin, boolean success, int suite, boolean anotherOverride) {
        return !success ? oldPin : suite > 0 || anotherOverride;
    }

    static boolean refreshWithVisibilityPin(
            SceneGroup group,
            int suite,
            BooleanSupplier refresh,
            BooleanSupplier anotherOverrideCheck) {
        boolean wasPinned = group.dontUnload;
        group.dontUnload = true;
        boolean success = false;
        try {
            success = refresh.getAsBoolean();
            return success;
        } finally {
            // Restore even when an attempted refresh or ownership check throws.
            group.dontUnload = wasPinned;
            if (success) {
                boolean another = suite == 0 && anotherOverrideCheck.getAsBoolean();
                group.dontUnload = pinAfterRefresh(wasPinned, true, suite, another);
            }
        }
    }

    private boolean apply(
            GameQuest quest, String[] params, int sceneId, emu.grasscutter.game.world.Scene scene,
            boolean retryFailedQuestSuite) {
        var scripts = scene.getScriptManager();
        if (!scripts.isInit() || scripts.isDestroyed()) return false;
        boolean complete = true;
        for (String entry : params[1].split(";")) {
            String[] pair = entry.split(",");
            if (pair.length != 2) {
                Grasscutter.getLogger()
                        .warn("Quest {} invalid group-suite pair {}", quest.getSubQuestId(), entry);
                complete = false;
                continue;
            }
            final int groupId, suiteId;
            try {
                groupId = Integer.parseInt(pair[0].trim());
                suiteId = Integer.parseInt(pair[1].trim());
            } catch (NumberFormatException e) {
                Grasscutter.getLogger()
                        .warn(
                                "Quest {} malformed group-suite pair {}",
                                quest.getSubQuestId(),
                                entry);
                complete = false;
                continue;
            }
            if (groupId <= 0 || suiteId < 0) {
                complete = false;
                continue;
            }
            var group = scripts.getGroupById(groupId);
            if (group == null) {
                Grasscutter.getLogger()
                        .warn(
                                "Quest {} group {} is missing in scene {}",
                                quest.getSubQuestId(),
                                groupId,
                                sceneId);
                complete = false;
                continue;
            }
            boolean applied =
                    refreshWithVisibilityPin(
                            group,
                            suiteId,
                            () -> retryFailedQuestSuite
                                    ? scripts.refreshQuestGroupSuite(groupId, suiteId, quest, true)
                                    : scripts.refreshGroupSuite(groupId, suiteId, quest),
                            () ->
                                    quest
                                            .getOwner()
                                            .getQuestManager()
                                            .getSceneGroupSuite(sceneId)
                                            .stream()
                                            .anyMatch(saved -> saved.getGroup() == groupId));
            if (!applied) {
                Grasscutter.getLogger()
                        .warn(
                                "Quest {} failed to refresh group {} suite {} in scene {}",
                                quest.getSubQuestId(),
                                groupId,
                                suiteId,
                                sceneId);
                complete = false;
            }
        }
        return complete;
    }
}
