package emu.grasscutter.game.quest;

import static org.junit.jupiter.api.Assertions.*;

import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.excels.TalkConfigData;
import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.quest.enums.QuestExec;
import emu.grasscutter.game.talk.TalkExec;
import emu.grasscutter.game.talk.TalkSystem;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.proto.QuestGlobalVarNotifyOuterClass.QuestGlobalVarNotify;
import emu.grasscutter.server.packet.send.PacketQuestGlobalVarNotify;
import emu.grasscutter.utils.JsonUtils;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(ServerResourceFixture.class)
final class QuestGlobalVarPersistenceTest {
    private static final int FIRST = 991827;
    private static final int SECOND = 991828;

    @Test
    void authoredQuestSetsTwoGlobalVariablesAndRequestsPlayerPersistenceBeforeAnnouncements() {
        var player = new RecordingPlayer();
        triggerQuestAction(player, QuestExec.QUEST_EXEC_SET_QUEST_GLOBAL_VAR,
                FIRST + "," + SECOND, "7,-3");

        assertEquals(Map.of(FIRST, 7, SECOND, -3), player.getQuestGlobalVariables());
        assertEquals(List.of(Map.of(FIRST, 7), Map.of(FIRST, 7, SECOND, -3)),
                player.saved);
        assertEquals(player.saved, player.announced);
        assertEquals(List.of("save", "notify", "save", "notify"), player.order);
    }

    @Test
    void authoredTalkIncrementRequestsPlayerPersistenceNotJustParentQuestSave() {
        var player = new RecordingPlayer();
        player.getQuestGlobalVariables().put(FIRST, 4);
        var talk = new TalkConfigData();
        talk.setId(991829);
        var action = new TalkConfigData.TalkExecParam();
        action.setType(TalkExec.TALK_EXEC_INC_QUEST_GLOBAL_VAR);
        action.setParam(new String[] {String.valueOf(FIRST), "3"});

        new TalkSystem(null).triggerExec(player, talk, action);
        player.getQuestManager().flushPendingEvents();

        assertEquals(7, player.getQuestGlobalVariables().get(FIRST));
        assertEquals(List.of(Map.of(FIRST, 7)), player.saved);
        assertEquals(player.saved, player.announced);
        assertEquals(List.of("save", "notify"), player.order);
    }

    @Test
    void authoredQuestDecrementRequestsPlayerPersistenceOfResult() {
        var player = new RecordingPlayer();
        player.getQuestGlobalVariables().put(FIRST, 2);
        triggerQuestAction(player, QuestExec.QUEST_EXEC_DEC_QUEST_GLOBAL_VAR,
                String.valueOf(FIRST), "5");

        assertEquals(-3, player.getQuestGlobalVariables().get(FIRST));
        assertEquals(List.of(Map.of(FIRST, -3)), player.saved);
        assertEquals(player.saved, player.announced);
        assertEquals(List.of("save", "notify"), player.order);
    }

    @Test
    void readingDefaultDoesNotRequestPlayerPersistenceOrNotify() {
        var player = new RecordingPlayer();
        player.getQuestManager().getQuestGlobalVarValue(FIRST);

        assertTrue(player.saved.isEmpty());
        assertTrue(player.announced.isEmpty());
    }

    private static void triggerQuestAction(RecordingPlayer player, QuestExec type, String... params) {
        var parent = new GameMainQuest(player, 991826);
        var definition = JsonUtils.decode(
                "{subId:991830,mainId:991826,finishCond:[],failCond:[]}", QuestData.class);
        var quest = new GameQuest(parent, definition);
        var action = new QuestData.QuestExecParam();
        action.setType(type);
        action.setParam(params);
        new QuestSystem(null).triggerExec(quest, action, params);
        player.getQuestManager().flushPendingEvents();
    }

    private static final class RecordingPlayer extends Player {
        private final List<Map<Integer, Integer>> saved = new ArrayList<>();
        private final List<Map<Integer, Integer>> announced = new ArrayList<>();
        private final List<String> order = new ArrayList<>();

        @Override
        public void save() {
            saved.add(Map.copyOf(getQuestGlobalVariables()));
            order.add("save");
        }

        @Override
        public void sendPacket(BasePacket packet) {
            if (!(packet instanceof PacketQuestGlobalVarNotify)) return;
            try {
                var values = new HashMap<Integer, Integer>();
                for (var variable : QuestGlobalVarNotify.parseFrom(packet.getData()).getVarListList()) {
                    values.put(variable.getKey(), variable.getValue());
                }
                announced.add(Map.copyOf(values));
                order.add("notify");
            } catch (com.google.protobuf.InvalidProtocolBufferException failure) {
                throw new AssertionError(failure);
            }
        }
    }
}
