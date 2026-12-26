package emu.grasscutter.game.quest;

import emu.grasscutter.Grasscutter;
import emu.grasscutter.data.RestoredAcceptConditions;
import emu.grasscutter.game.quest.enums.QuestCond;
import java.util.List;
import java.util.function.IntUnaryOperator;

/**
 * World quests whose first step lost its start condition.
 *
 * <p>{@code Server/world_quest_starts.json} in the resource pack names the quest step each of them
 * comes after, and the conditions of later steps where those are lost as well. The conditions
 * themselves are set with the rest of the quest data, see {@link RestoredAcceptConditions}. A start
 * is only checked when the step it waits for changes, so a save where that lies in the past is
 * checked at login.
 */
public final class WorldQuestStarts {
    public static final String FILE = "Server/world_quest_starts.json";

    /** One step that opens a world quest, with the steps and states it waits for. */
    public record Start(int subId, List<int[]> after) {}

    private static volatile List<Start> starts = List.of();

    private WorldQuestStarts() {}

    public static void set(List<Start> loaded) {
        starts = List.copyOf(loaded);
    }

    static void resumeOnLogin(QuestManager manager) {
        if (manager == null || !QuestManager.isQuestingActive()) return;
        int uid = manager.getPlayer().getUid();
        for (int[] event : events(starts, step -> stateOf(manager, step), manager::hasStarted)) {
            Grasscutter.getLogger()
                    .debug("World quest start: uid={} after step {} ({})", uid, event[0], event[1]);
            manager.queueEvent(QuestCond.QUEST_COND_STATE_EQUAL, event[0], event[1]);
        }
    }

    /** The step states to report again, for starts that did not happen yet. */
    static List<int[]> events(
            List<Start> starts,
            IntUnaryOperator stateOf,
            java.util.function.IntPredicate started) {
        var seen = new java.util.HashSet<Long>();
        var events = new java.util.ArrayList<int[]>();
        for (var start : starts) {
            if (started.test(start.subId())) continue;
            for (int[] step : start.after()) {
                if (stateOf.applyAsInt(step[0]) == step[1]
                        && seen.add(((long) step[0] << 8) | step[1])) events.add(step);
            }
        }
        return events;
    }

    private static int stateOf(QuestManager manager, int step) {
        var quest = manager.getQuestById(step);
        return quest == null || quest.getState() == null ? 0 : quest.getState().getValue();
    }
}
