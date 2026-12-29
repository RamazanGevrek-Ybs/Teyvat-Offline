package emu.grasscutter.game.quest;

import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.entity.EntityGadget;
import emu.grasscutter.game.entity.gadget.GadgetWorktop;
import emu.grasscutter.game.quest.enums.ParentQuestState;
import emu.grasscutter.game.quest.enums.QuestCond;
import emu.grasscutter.game.quest.enums.QuestContent;
import emu.grasscutter.game.quest.enums.QuestState;
import emu.grasscutter.scripts.SceneScriptIndex;
import emu.grasscutter.scripts.SceneScriptManager;
import emu.grasscutter.scripts.constants.EventType;
import emu.grasscutter.scripts.data.SceneGroup;
import emu.grasscutter.scripts.data.ScriptArgs;
import emu.grasscutter.utils.FileUtils;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;

/**
 * Compatibility for one verified, older puzzle script whose two native worktop actions both
 * emit the first key. No skip, no alternate source, and no replay of unobserved actions.
 */
public final class SumeruWorktopProgressCompatibility {
    static final int SCENE = 20162;
    static final int GROUP = 220162002;
    static final int MAIN = 3022;
    static final int FIRST = 302232;
    static final int SECOND = 302249;
    static final String OLD = "2201620021";
    static final String NEW = "2201620022";
    static final String SCRIPT_SHA256 =
            "1f37711209e7b20a8cd2cc3e195b32fc80ab84a1d0820ae2a48d00926613d854";

    private SumeruWorktopProgressCompatibility() {}

    static boolean matchesDigest(Path path) {
        try {
            if (!Files.isRegularFile(path) || Files.size(path) > 1024 * 1024) return false;
            var sha = MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(path));
            return SCRIPT_SHA256.equals(HexFormat.of().formatHex(sha));
        } catch (Exception failure) {
            return false;
        }
    }

    private static boolean matchingSource() {
        return matchesDigest(FileUtils.getScriptPath(
                "Scene/20162/scene20162_group220162002.lua"));
    }

    static boolean matchesFinish(QuestData data, int subId, String key) {
        if (data == null
                || data.getMainId() != MAIN
                || data.getSubId() != subId
                || data.getFinishCond() == null
                || data.getFinishCond().size() != 1) return false;
        var finish = data.getFinishCond().get(0);
        return finish != null
                && finish.getType() == QuestContent.QUEST_CONTENT_LUA_NOTIFY
                && key.equals(finish.getParamStr())
                && finish.getCount() == 1;
    }

    static boolean matchesSecondSchema(QuestData data) {
        if (!matchesFinish(data, SECOND, NEW)
                || data.getAcceptCond() == null
                || data.getAcceptCond().size() != 1) return false;
        var accept = data.getAcceptCond().get(0);
        if (accept == null
                || accept.getType() != QuestCond.QUEST_COND_STATE_EQUAL
                || accept.getParam() == null
                || accept.getParam().length != 2) return false;
        return accept.getParam()[0] == FIRST
                && accept.getParam()[1] == QuestState.QUEST_STATE_FINISHED.getValue();
    }

    /** Only the exact known mismatch may bypass the missing-Lua-literal classifier. */
    static boolean handlesMissingNotify(QuestData data, SceneScriptIndex index, String reason) {
        return ("no script sends notify " + NEW).equals(reason)
                && matchesSecondSchema(data)
                && index.hasBlocks(SCENE)
                && index.hasGroup(GROUP)
                && !index.isStub(GROUP)
                && Boolean.TRUE.equals(index.sendsNotify(OLD))
                && Boolean.FALSE.equals(index.sendsNotify(NEW))
                && matchingSource();
    }

    static boolean matchesEvent(
            String key, int scene, int currentGroup, int eventGroup,
            int eventType, int config, int option) {
        return OLD.equals(key)
                && scene == SCENE
                && currentGroup == GROUP
                && eventGroup == GROUP
                && eventType == EventType.EVENT_SELECT_OPTION
                && (config == 2017 || config == 2018)
                && option == 64;
    }

    static boolean effectsComplete(
            int var3, int var4, boolean firstOptionConsumed, boolean secondOptionConsumed,
            boolean firstRemoved, boolean secondRemoved, boolean firstExtraRemoved,
            boolean secondExtraRemoved, int oldProgress, int newProgress) {
        return var3 == 1 && var4 == 1
                && firstOptionConsumed && secondOptionConsumed
                && firstRemoved && secondRemoved && firstExtraRemoved && secondExtraRemoved
                && oldProgress >= 2 && newProgress < 1;
    }

    private static boolean optionConsumed(SceneScriptManager scripts, int config) {
        var entity = scripts.getScene().getEntityByConfigId(config, GROUP);
        return entity instanceof EntityGadget gadget
                && gadget.getGroupId() == GROUP
                && gadget.getContent() instanceof GadgetWorktop worktop
                && !worktop.getWorktopOptions().contains(64);
    }

    private static boolean removed(SceneScriptManager scripts, int config) {
        return scripts.getScene().getEntityByConfigId(config, GROUP) == null;
    }

    /** Called only after the original AddQuestProgress path has retained its normal counter. */
    public static void onNativeProgress(
            SceneScriptManager scripts, SceneGroup group, ScriptArgs args, String key) {
        if (scripts == null || group == null || args == null || scripts.isDestroyed()) return;
        var scene = scripts.getScene();
        if (scene == null || !matchesEvent(key, scene.getId(), group.id, args.getGroupId(),
                args.type, args.param1, args.param2)) return;
        if (!QuestManager.isQuestingActive() || !matchingSource()) return;
        var world = scene.getWorld();
        var player = world == null ? null : world.getHost();
        if (player == null || player.getScene() != scene || player.getWorld() != world
                || !scene.getPlayers().contains(player) || args.uid == null
                || args.uid != player.getUid()) return;

        var manager = player.getQuestManager();
        var main = manager.getMainQuestById(MAIN);
        if (main == null || main.getOwner() != player || main.isFinished()
                || main.getState() != ParentQuestState.PARENT_QUEST_STATE_NONE) return;
        var first = main.getChildQuestById(FIRST);
        var second = main.getChildQuestById(SECOND);
        if (first == null || second == null
                || first.getState() != QuestState.QUEST_STATE_FINISHED
                || second.getState() != QuestState.QUEST_STATE_UNFINISHED
                || !matchesFinish(first.getQuestData(), FIRST, OLD)
                || !matchesSecondSchema(second.getQuestData())) return;
        var instance = scripts.getGroupInstanceById(GROUP);
        if (instance == null || instance.getLuaGroup() != group || instance.isDead()) return;
        var vars = scripts.getVariables(GROUP);
        if (vars == null) return;

        var progress = player.getPlayerProgress();
        synchronized (progress) {
            if (second.getState() != QuestState.QUEST_STATE_UNFINISHED
                    || first.getState() != QuestState.QUEST_STATE_FINISHED
                    || !effectsComplete(
                            vars.getOrDefault("Var_3", 0), vars.getOrDefault("Var_4", 0),
                            optionConsumed(scripts, 2017), optionConsumed(scripts, 2018),
                            removed(scripts, 2016), removed(scripts, 2021),
                            removed(scripts, 2025), removed(scripts, 2026),
                            progress.getCurrentProgress(OLD), progress.getCurrentProgress(NEW))) {
                return;
            }
            progress.addToCurrentProgress(NEW, 1);
            player.save();
        }
        manager.queueEvent(QuestCond.QUEST_COND_LUA_NOTIFY, NEW, 0);
        manager.queueEvent(QuestContent.QUEST_CONTENT_LUA_NOTIFY, NEW, 0);
    }
}
