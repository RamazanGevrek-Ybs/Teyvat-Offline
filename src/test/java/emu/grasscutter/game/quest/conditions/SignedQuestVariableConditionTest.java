package emu.grasscutter.game.quest.conditions;

import static org.junit.jupiter.api.Assertions.*;

import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.binout.MainQuestData;
import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.quest.GameMainQuest;
import emu.grasscutter.utils.JsonUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/** Quest variable storage is signed; a valid negative value cannot mean "not found". */
@ExtendWith(ServerResourceFixture.class)
final class SignedQuestVariableConditionTest {
    private static final int MAIN = 991849;
    private static QuestData questData() {
        return JsonUtils.decode(
                "{subId:99184901,mainId:991849,acceptCond:[],finishCond:[],failCond:[]}",
                QuestData.class);
    }

    @Test
    void negativeSentinelValuesAreStillValidQuestVariableStates() {
        var player = new Player();
        var parent = setupParent(player);
        parent.setQuestVar(0, -1);
        assertTrue(new ConditionQuestVarEqual().execute(player, questData(), cond(0, -1), ""));
        assertTrue(new ConditionQuestVarLess().execute(player, questData(), cond(0, 0), ""));
        assertFalse(new ConditionQuestVarGreater().execute(player, questData(), cond(0, 0), ""));

        parent.decQuestVar(0, 1);
        assertEquals(-2, parent.getQuestVar(0));
        assertTrue(new ConditionQuestVarEqual().execute(player, questData(), cond(0, -2), ""));
        assertTrue(new ConditionQuestVarGreater().execute(player, questData(), cond(0, -3), ""));
        assertFalse(new ConditionQuestVarLess().execute(player, questData(), cond(0, -3), ""));
    }

    @Test
    void missingParentAndInvalidSlotDoNotMasqueradeAsNegativeValues() {
        var player = new Player();
        assertFalse(new ConditionQuestVarEqual().execute(player, questData(), cond(0, -1), ""));
        assertFalse(new ConditionQuestVarLess().execute(player, questData(), cond(0, 0), ""));
        var parent = setupParent(player);
        parent.setQuestVar(0, -2);
        assertFalse(new ConditionQuestVarEqual().execute(player, questData(), cond(100, -2), ""));
        assertFalse(new ConditionQuestVarLess().execute(player, questData(), cond(-1, 0), ""));
        assertTrue(new ConditionQuestVarEqual().execute(player, questData(), cond(0, -2), ""));
    }

    @Test
    void malformedConditionCannotAbortOtherQuestAcceptanceChecks() {
        var player = new Player();
        setupParent(player);
        var malformed = new QuestData.QuestAcceptCondition();
        assertDoesNotThrow(() -> assertFalse(
                new ConditionQuestVarEqual().execute(player, questData(), malformed, "")));
        malformed.setParam(new int[] {0});
        assertDoesNotThrow(() -> assertFalse(
                new ConditionQuestVarLess().execute(player, questData(), malformed, "")));
    }

    @Test
    void zeroAndPositiveValuesRetainOriginalSemantics() {
        var player = new Player();
        var parent = setupParent(player);
        parent.setQuestVar(0, 0);
        assertTrue(new ConditionQuestVarEqual().execute(player, questData(), cond(0, 0), ""));
        assertFalse(new ConditionQuestVarLess().execute(player, questData(), cond(0, 0), ""));
        parent.setQuestVar(0, 5);
        assertTrue(new ConditionQuestVarEqual().execute(player, questData(), cond(0, 5), ""));
        assertTrue(new ConditionQuestVarGreater().execute(player, questData(), cond(0, 4), ""));
        assertTrue(new ConditionQuestVarLess().execute(player, questData(), cond(0, 6), ""));
        assertFalse(new ConditionQuestVarEqual().execute(player, questData(), cond(0, 6), ""));
    }

    private static QuestData.QuestAcceptCondition cond(int slot, int value) {
        var condition = new QuestData.QuestAcceptCondition();
        condition.setParam(new int[] {slot, value});
        return condition;
    }

    private static GameMainQuest setupParent(Player player) {
        var map = GameData.getMainQuestDataMap();
        var before = map.put(MAIN, JsonUtils.decode("{subQuests:[]}", MainQuestData.class));
        try {
            var parent = new GameMainQuest(player, MAIN) {
                @Override
                public void triggerQuestVarAction(int index, int value) {
                    // Compare actual storage without dispatching unrelated queued events.
                }
            };
            player.getQuestManager().getMainQuests().put(MAIN, parent);
            return parent;
        } finally {
            if (before == null) map.remove(MAIN);
            else map.put(MAIN, before);
        }
    }
}
