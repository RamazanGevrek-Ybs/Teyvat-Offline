package emu.grasscutter.game.quest;

import emu.grasscutter.Grasscutter;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.avatar.*;
import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.quest.enums.*;
import emu.grasscutter.scripts.SceneScriptIndex;
import java.util.*;
import java.util.function.*;

/**
 * Starts the character quests of "Witch's Homework" and "Witch's Revelation".
 *
 * <p>The quest data names no start condition for them. The window of the feature does: the quest
 * that opens the feature is finished, and the player has the character at the level it asks for.
 */
public final class AvatarEnhanceQuests {
    private AvatarEnhanceQuests() {}

    /** Checks again after the player got a character or raised its level. */
    public static void onAvatarChanged(QuestManager manager) {
        if (manager != null) manager.queueAvatarEnhanceQuests();
    }

    static void onConditionEvent(QuestManager manager, QuestCond type, int... params) {
        if (type != QuestCond.QUEST_COND_STATE_EQUAL
                || params.length < 2
                || params[1] != QuestState.QUEST_STATE_FINISHED.getValue()
                || !GameData.getAvatarEnhanceOverallDataMap().containsKey(params[0])) return;
        startOpen(manager);
    }

    static void startOpen(QuestManager manager) {
        if (!QuestManager.isQuestingActive()) return;
        var player = manager.getPlayer();
        var open =
                open(
                        GameData.getAvatarEnhanceTopicDataMap().values(),
                        GameData.getAvatarEnhanceOverallDataMap().values(),
                        step -> {
                            var quest = manager.getQuestById(step);
                            return quest != null
                                    && quest.getState() == QuestState.QUEST_STATE_FINISHED;
                        },
                        id -> {
                            var avatar = player.getAvatars().getAvatarById(id);
                            return avatar == null ? 0 : avatar.getLevel();
                        },
                        manager::hasStarted);
        for (int step : open) {
            if (!canFinish(step)) continue;
            Grasscutter.getLogger().debug("Character quest: uid={} step {}", player.getUid(), step);
            manager.addQuest(step);
        }
    }

    /**
     * Whether some script reports every step that only a script can finish. The area of one of
     * the 12 quests of "Witch's Homework" (Varka) lacks one, and it would stay in the log for good.
     */
    public static boolean canFinish(int firstStep) {
        var first = GameData.getQuestDataMap().get(firstStep);
        if (first == null) return false;
        var scripts = SceneScriptIndex.get();
        return canFinish(
                GameData.getQuestDataMap().values().stream()
                        .filter(step -> step.getMainId() == first.getMainId())
                        .toList(),
                name -> !Boolean.FALSE.equals(scripts.mentions(name)));
    }

    static boolean canFinish(Collection<QuestData> steps, Predicate<String> scriptReports) {
        for (var step : steps) {
            if (step.getFinishCond() == null) continue;
            for (var cond : step.getFinishCond()) {
                if (cond != null
                        && cond.getType() == QuestContent.QUEST_CONTENT_LUA_NOTIFY
                        && cond.getParamStr() != null
                        && !cond.getParamStr().isBlank()
                        && !scriptReports.test(cond.getParamStr())) return false;
            }
        }
        return true;
    }

    /** The first steps of the character quests that can start now. */
    static List<Integer> open(
            Collection<AvatarEnhanceTopicData> topics,
            Collection<AvatarEnhanceOverallData> features,
            IntPredicate finished,
            IntUnaryOperator levelOf,
            IntPredicate started) {
        var types = new HashSet<String>();
        for (var feature : features)
            if (finished.test(feature.getGuideQuestId())) types.add(feature.getEnhanceType());
        return topics.stream()
                .filter(t -> t.getQuestId() > 0 && t.getEnhanceType() != null)
                .filter(t -> types.contains(t.getEnhanceType()))
                .filter(t -> levelOf.applyAsInt(t.getAvatarId()) >= Math.max(1, t.getNeedAvatarLevel()))
                .map(AvatarEnhanceTopicData::getQuestId)
                .filter(step -> !started.test(step))
                .sorted()
                .toList();
    }
}
