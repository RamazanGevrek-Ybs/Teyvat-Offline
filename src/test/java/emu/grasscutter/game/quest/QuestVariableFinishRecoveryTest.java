package emu.grasscutter.game.quest;

import static emu.grasscutter.game.quest.enums.QuestContent.*;
import static emu.grasscutter.game.quest.enums.QuestState.*;
import static org.junit.jupiter.api.Assertions.*;

import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.binout.MainQuestData;
import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.quest.enums.LogicType;
import emu.grasscutter.game.quest.enums.QuestContent;
import emu.grasscutter.game.systems.TestPlayers;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.server.game.GameServer;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.utils.JsonUtils;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(ServerResourceFixture.class)
final class QuestVariableFinishRecoveryTest {
    private static final int MAIN = 991851;

    @Test
    void andFinishConditionsMustHoldInTheSameCurrentParentState() {
        var player = new Player();
        var parent = setupParent(player, new AtomicInteger());
        var quest = quest(parent, mixedConditions());
        var system = new QuestSystem(null);
        var progress = quest.getFinishProgressList();

        parent.setQuestVar(0, 1);
        GameMainQuest.updateContentProgress(system, quest, quest.getQuestData().getFinishCond(),
                progress, QUEST_CONTENT_QUEST_VAR_EQUAL, "", 0, 1, MAIN);
        assertArrayEquals(new int[] {1, 0}, progress);

        // A was true, but is false when B becomes true; historical truth is not enough.
        parent.setQuestVar(0, 0);
        parent.setQuestVar(1, 2);
        GameMainQuest.updateContentProgress(system, quest, quest.getQuestData().getFinishCond(),
                progress, QUEST_CONTENT_QUEST_VAR_GREATER, "", 1, 2, MAIN);
        assertArrayEquals(new int[] {0, 1}, progress);
        assertFalse(LogicType.calculate(LogicType.LOGIC_AND, progress));

        parent.setQuestVar(0, 1);
        GameMainQuest.updateContentProgress(system, quest, quest.getQuestData().getFinishCond(),
                progress, QUEST_CONTENT_QUEST_VAR_EQUAL, "", 0, 1, MAIN);
        assertArrayEquals(new int[] {1, 1}, progress);
    }

    @Test
    void aTalkCannotCompleteAnAndStepWithAnObsoleteVariableValue() {
        var player = new Player();
        var parent = setupParent(player, new AtomicInteger());
        var quest = quest(parent, """
                {"subId":99185101,"mainId":991851,"finishCondComb":"LOGIC_AND","finishCond":[
                  {"type":"QUEST_CONTENT_QUEST_VAR_EQUAL","param":[0,1]},
                  {"type":"QUEST_CONTENT_COMPLETE_TALK","param":[99185102,0]}],"failCond":[]}
                """);
        var system = new QuestSystem(null);
        var progress = quest.getFinishProgressList();
        parent.setQuestVar(0, 1);
        GameMainQuest.updateContentProgress(system, quest, quest.getQuestData().getFinishCond(),
                progress, QUEST_CONTENT_QUEST_VAR_EQUAL, "", 0, 1, MAIN);
        parent.setQuestVar(0, 2);
        GameMainQuest.updateContentProgress(system, quest, quest.getQuestData().getFinishCond(),
                progress, QUEST_CONTENT_COMPLETE_TALK, "", 99185102);
        assertArrayEquals(new int[] {0, 1}, progress);
        assertFalse(LogicType.calculate(LogicType.LOGIC_AND, progress));
    }

    @Test
    void aForeignParentVariableUpdateDoesNotCreditThisQuest() {
        var player = new Player();
        var parent = setupParent(player, new AtomicInteger());
        var quest = quest(parent, mixedConditions());
        parent.setQuestVar(0, 1);
        parent.setQuestVar(1, 2);
        var system = new QuestSystem(null);

        GameMainQuest.updateContentProgress(system, quest, quest.getQuestData().getFinishCond(),
                quest.getFinishProgressList(), QUEST_CONTENT_QUEST_VAR_EQUAL, "", 0, 1, MAIN + 1);
        assertArrayEquals(new int[] {0, 0}, quest.getFinishProgressList());
        GameMainQuest.updateContentProgress(system, quest, quest.getQuestData().getFinishCond(),
                quest.getFinishProgressList(), QUEST_CONTENT_QUEST_VAR_EQUAL, "", 0, 1, MAIN);
        assertArrayEquals(new int[] {1, 1}, quest.getFinishProgressList());
    }

    @Test
    void startingOrResumingUsesSavedVariableStateWithoutInventingFailureEvents() throws Exception {
        var server = TestPlayers.server();
        var systemField = GameServer.class.getDeclaredField("questSystem");
        systemField.setAccessible(true);
        systemField.set(server, new QuestSystem(server));
        var player = new Player() {
            @Override public void sendPacket(BasePacket packet) {}
        };
        player.setSession(new GameSession(server));
        var failureEvents = new AtomicInteger();
        var parent = setupParent(player, failureEvents);
        parent.setQuestVar(0, 1);
        parent.setQuestVar(1, 2);
        var completions = new AtomicInteger();
        var data = JsonUtils.decode(mixedConditions(), QuestData.class);
        var quest = new GameQuest(parent, data) {
            @Override public void finish() {
                completions.incrementAndGet();
                setState(QUEST_STATE_FINISHED);
            }
        };
        quest.setState(QUEST_STATE_UNFINISHED);
        parent.getChildQuests().put(quest.getSubQuestId(), quest);
        player.getQuestManager().checkQuestAlreadyFulfilled(quest);
        player.getQuestManager().flushPendingEvents();

        assertEquals(1, completions.get());
        assertArrayEquals(new int[] {1, 1}, quest.getFinishProgressList());
        assertEquals(0, failureEvents.get());
    }

    @Test
    void ordinaryTalkOnlyStepKeepsItsOriginalProgress() {
        var player = new Player();
        var parent = setupParent(player, new AtomicInteger());
        var quest = quest(parent, """
                {"subId":99185101,"mainId":991851,"finishCondComb":"LOGIC_AND","finishCond":[
                  {"type":"QUEST_CONTENT_COMPLETE_TALK","param":[99185102,0]}],"failCond":[]}
                """);
        var system = new QuestSystem(null);
        var progress = quest.getFinishProgressList();
        GameMainQuest.updateContentProgress(system, quest, quest.getQuestData().getFinishCond(),
                progress, QUEST_CONTENT_COMPLETE_TALK, "", 99185103);
        assertArrayEquals(new int[] {0}, progress);
        GameMainQuest.updateContentProgress(system, quest, quest.getQuestData().getFinishCond(),
                progress, QUEST_CONTENT_COMPLETE_TALK, "", 99185102);
        assertArrayEquals(new int[] {1}, progress);
    }

    private static String mixedConditions() {
        return """
                {"subId":99185101,"mainId":991851,"finishCondComb":"LOGIC_AND","finishCond":[
                  {"type":"QUEST_CONTENT_QUEST_VAR_EQUAL","param":[0,1]},
                  {"type":"QUEST_CONTENT_QUEST_VAR_GREATER","param":[1,1]}],
                 "failCond":[{"type":"QUEST_CONTENT_QUEST_VAR_EQUAL","param":[0,1]}]}
                """;
    }

    private static GameQuest quest(GameMainQuest parent, String spec) {
        var q = new GameQuest(parent, JsonUtils.decode(spec, QuestData.class));
        q.setState(QUEST_STATE_UNFINISHED);
        parent.getChildQuests().put(q.getSubQuestId(), q);
        return q;
    }

    private static GameMainQuest setupParent(Player player, AtomicInteger failureEvents) {
        var map = GameData.getMainQuestDataMap();
        var previous = map.put(MAIN, JsonUtils.decode("{subQuests:[]}", MainQuestData.class));
        try {
            var parent = new GameMainQuest(player, MAIN) {
                @Override public void triggerQuestVarAction(int index, int value) {
                    // Simulate data saved before this step starts; no new variable event.
                }

                @Override public void tryFailSubQuests(QuestContent type, String spec, int... params) {
                    if (type == QUEST_CONTENT_QUEST_VAR_EQUAL || type == QUEST_CONTENT_QUEST_VAR_GREATER || type == QUEST_CONTENT_QUEST_VAR_LESS || type == QUEST_CONTENT_QUEST_VAR_NOT_EQUAL) failureEvents.incrementAndGet();
                }

                @Override public void save() {}
            };
            player.getQuestManager().getMainQuests().put(MAIN, parent);
            return parent;
        } finally {
            if (previous == null) map.remove(MAIN);
            else map.put(MAIN, previous);
        }
    }
}
