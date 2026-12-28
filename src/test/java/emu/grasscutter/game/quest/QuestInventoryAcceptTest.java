package emu.grasscutter.game.quest;

import static emu.grasscutter.game.quest.enums.QuestCond.*;
import static emu.grasscutter.game.quest.enums.QuestState.*;
import static org.junit.jupiter.api.Assertions.*;

import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.inventory.Inventory;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.PlayerProperty;
import emu.grasscutter.game.quest.enums.ParentQuestState;
import emu.grasscutter.game.quest.enums.QuestCond;
import emu.grasscutter.game.quest.enums.QuestContent;
import emu.grasscutter.game.systems.TestPlayers;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.server.game.GameServer;
import emu.grasscutter.utils.JsonUtils;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(ServerResourceFixture.class)
class QuestInventoryAcceptTest {
    private static final int ITEM = 99887766;
    private static final int PARENT = 98765;

    private static QuestData definition(int step, QuestCond condition, boolean secondGate) {
        return JsonUtils.decode(
                "{\"subId\":%d,\"mainId\":%d,\"acceptCondComb\":\"LOGIC_AND\","
                    .formatted(step, PARENT)
                    + "\"acceptCond\":[{\"type\":\"%s\",\"param\":[%d,3]}%s],\"finishCond\":[],\"failCond\":[]}"
                    .formatted(condition, ITEM, secondGate ? ",{\"type\":\"QUEST_COND_PLAYER_LEVEL_EQUAL_GREATER\",\"param\":[12]}" : ""),
                QuestData.class);
    }

    @Test
    void inventoryHeldBeforeOtherPrerequisiteCountsAndSpentItemDoesNotStayLatched() {
        var player = new InventoryPlayer();
        var quest = definition(9876501, QUEST_COND_PACK_HAVE_ITEM, true);
        var system = new QuestSystem(null);
        player.count = 3;
        player.getProperties().put(PlayerProperty.PROP_PLAYER_LEVEL.getId(), 12);
        assertTrue(QuestManager.meetsAcceptConditions(system, player, quest,
                new int[2], QUEST_COND_PLAYER_LEVEL_EQUAL_GREATER, "", 12));
        var progress = new int[] {1, 0}; // Previously held sufficient items.
        player.count = 0;
        assertFalse(QuestManager.meetsAcceptConditions(system, player, quest,
                progress, QUEST_COND_PLAYER_LEVEL_EQUAL_GREATER, "", 12));
        assertArrayEquals(new int[] {0, 1}, progress);
    }

    @Test
    void itemLessConditionUsesCurrentCountRatherThanAnEarlierMatch() {
        var player = new InventoryPlayer();
        var quest = definition(9876502, QUEST_COND_ITEM_NUM_LESS_THAN, true);
        var system = new QuestSystem(null);
        player.count = 1;
        player.getProperties().put(PlayerProperty.PROP_PLAYER_LEVEL.getId(), 12);
        assertTrue(QuestManager.meetsAcceptConditions(system, player, quest,
                new int[2], QUEST_COND_PLAYER_LEVEL_EQUAL_GREATER, "", 12));
        player.count = 5;
        var progress = new int[] {1, 0};
        assertFalse(QuestManager.meetsAcceptConditions(system, player, quest,
                progress, QUEST_COND_PLAYER_LEVEL_EQUAL_GREATER, "", 12));
        assertArrayEquals(new int[] {0, 1}, progress);
    }

    @Test
    void realInventoryCountNotificationQueuesBothAcceptConditionTypes() throws Exception {
        var player = new InventoryPlayer();
        var server = TestPlayers.server();
        var serverQuest = GameServer.class.getDeclaredField("questSystem");
        serverQuest.setAccessible(true);
        serverQuest.set(server, new QuestSystem(server));
        player.server = server;

        var haveData = definition(9876503, QUEST_COND_PACK_HAVE_ITEM, false);
        var lessData = definition(9876504, QUEST_COND_ITEM_NUM_LESS_THAN, false);
        var parent = new GameMainQuest() {
            @Override public ParentQuestState getState() {
                return ParentQuestState.PARENT_QUEST_STATE_NONE;
            }
            @Override public void tryFailSubQuests(QuestContent type, String spec, int... params) {}
            @Override public void tryFinishSubQuests(QuestContent type, String spec, int... params) {}
        };
        var children = GameMainQuest.class.getDeclaredField("childQuests");
        children.setAccessible(true);
        children.set(parent, new HashMap<Integer, GameQuest>());
        parent.setOwner(player);
        var haveStep = new RecordingStep(parent, haveData);
        var lessStep = new RecordingStep(parent, lessData);
        parent.getChildQuests().put(haveData.getId(), haveStep);
        parent.getChildQuests().put(lessData.getId(), lessStep);
        player.getQuestManager().getMainQuests().put(PARENT, parent);
        var haveKey = QuestData.questConditionKey(QUEST_COND_PACK_HAVE_ITEM, ITEM, null);
        var lessKey = QuestData.questConditionKey(QUEST_COND_ITEM_NUM_LESS_THAN, ITEM, null);
        var index = GameData.getBeginCondQuestMap();
        var oldHave = index.put(haveKey, List.of(haveData));
        var oldLess = index.put(lessKey, List.of(lessData));
        var dataMap = GameData.getQuestDataMap();
        var oldHaveData = dataMap.put(haveData.getId(), haveData);
        var oldLessData = dataMap.put(lessData.getId(), lessData);
        var changed = Inventory.class.getDeclaredMethod("triggerItemCountEvents", int.class);
        changed.setAccessible(true);
        try {
            player.count = 3;
            changed.invoke(player.getInventory(), ITEM);
            player.getQuestManager().flushPendingEvents();
            assertEquals(1, haveStep.starts);
            assertEquals(0, lessStep.starts);

            player.count = 0;
            changed.invoke(player.getInventory(), ITEM);
            player.getQuestManager().flushPendingEvents();
            assertEquals(1, haveStep.starts);
            assertEquals(1, lessStep.starts);
        } finally {
            restore(index, haveKey, oldHave);
            restore(index, lessKey, oldLess);
            restore(dataMap, haveData.getId(), oldHaveData);
            restore(dataMap, lessData.getId(), oldLessData);
        }
    }

    private static <K,V> void restore(Map<K,V> map, K key, V value) {
        if (value == null) map.remove(key);
        else map.put(key, value);
    }

    static final class RecordingStep extends GameQuest {
        int starts;
        RecordingStep(GameMainQuest parent, QuestData data) { super(parent, data); }
        @Override public void start() { starts++; setState(QUEST_STATE_UNFINISHED); }
    }

    static final class InventoryPlayer extends Player {
        int count;
        GameServer server;
        final Inventory inventory = new Inventory(this) {
            @Override public int getItemCountById(int itemId) {
                return itemId == ITEM ? count : 0;
            }
        };
        @Override public Inventory getInventory() { return inventory; }
        @Override public GameServer getServer() { return server; }
        @Override public void sendPacket(BasePacket packet) {}
    }
}
