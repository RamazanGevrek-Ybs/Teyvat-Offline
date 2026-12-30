package emu.grasscutter.game.quest.exec;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonParser;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.binout.MainQuestData;
import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.quest.*;
import emu.grasscutter.game.quest.enums.QuestExec;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.proto.QuestUpdateQuestVarNotifyOuterClass.QuestUpdateQuestVarNotify;
import emu.grasscutter.server.packet.send.PacketQuestUpdateQuestVarNotify;
import emu.grasscutter.utils.FileUtils;
import emu.grasscutter.utils.JsonUtils;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(ServerResourceFixture.class)
class DeferredQuestVarReceiptTest {
    static final int PARENT=991939, CHILD=99193901;
    static class RecordingPlayer extends Player {
        final List<BasePacket> notices=new ArrayList<>();
        @Override public void sendPacket(BasePacket packet) {
            if(packet instanceof PacketQuestUpdateQuestVarNotify) notices.add(packet);
        }
    }
    static class RecordingParent extends GameMainQuest {
        int writes;
        int[] savedVars;
        RecordingParent(Player player) { super(player,PARENT); }
        @Override public void save() { writes++; savedVars=getQuestVars().clone(); }
    }
    static class Fixture {
        final RecordingPlayer player=new RecordingPlayer();
        final RecordingParent parent=new RecordingParent(player);
        final GameQuest quest=new GameQuest(parent,JsonUtils.decode("{subId:"+CHILD+",mainId:"+PARENT+",finishCond:[],failCond:[]}",QuestData.class));
        Fixture() {
            player.getQuestManager().getMainQuests().put(PARENT,parent);
            parent.save(); // represents initial quest transition snapshot, before deferred action
        }
        void dispatch(QuestData.QuestExecParam action) throws Exception {
            new QuestSystem(null).triggerExec(quest,action,action.getParam());
            QuestManager.eventExecutor.submit(()->{}).get(5,TimeUnit.SECONDS);
            QuestManager.eventExecutor.submit(()->{}).get(5,TimeUnit.SECONDS);
        }
        void dispatch(QuestExec type,int slot,int value) throws Exception {
            var action=new QuestData.QuestExecParam();
            action.setType(type); action.setParam(new String[]{""+slot,""+value});
            dispatch(action);
        }
        void assertReceipt(int slot,int value,int writes,int notifications) throws Exception {
            assertAll(
                ()->assertEquals(value,parent.getQuestVar(slot)),
                ()->assertEquals(value,parent.savedVars[slot]),
                ()->assertEquals(writes,parent.writes),
                ()->assertEquals(notifications,player.notices.size()),
                ()->{
                    var packet=QuestUpdateQuestVarNotify.parseFrom(player.notices.getLast().getData());
                    assertEquals(PARENT,packet.getParentQuestId());
                    assertEquals(value,packet.getQuestVar(slot));
                }
            );
        }
    }
    private static QuestData.QuestExecParam restoredInc(int subId) throws Exception {
        var rows=JsonParser.parseString(new String(FileUtils.readResource("/quests/restored_execs_6_5.json"),StandardCharsets.UTF_8)).getAsJsonArray();
        for(var row:rows) {
            var data=row.getAsJsonObject();
            if(data.get("subId").getAsInt()!=subId) continue;
            for(var exec:data.getAsJsonArray("beginExec")) {
                if(exec.getAsJsonObject().get("type").getAsString().equals("QUEST_EXEC_INC_QUEST_VAR"))
                    return JsonUtils.decode(exec.toString(),QuestData.QuestExecParam.class);
            }
        }
        throw new AssertionError("restored action absent");
    }
    @Test void exactRestoredIncrementsPersistIndependently() throws Exception {
        var f=new Fixture();
        var first=restoredInc(1204210); var second=restoredInc(1204211);
        assertArrayEquals(new String[]{"2","1"},first.getParam());
        assertArrayEquals(new String[]{"3","1"},second.getParam());
        f.dispatch(first); f.assertReceipt(2,1,2,1);
        f.dispatch(second); f.assertReceipt(3,1,3,2);
        assertEquals(1,f.parent.savedVars[2]);
    }
    @Test void setAndSignedDecrementPersistWithExistingMath() throws Exception {
        var f=new Fixture();
        f.dispatch(QuestExec.QUEST_EXEC_SET_QUEST_VAR,1,4); f.assertReceipt(1,4,2,1);
        f.dispatch(QuestExec.QUEST_EXEC_DEC_QUEST_VAR,1,7); f.assertReceipt(1,-3,3,2);
        f.dispatch(QuestExec.QUEST_EXEC_INC_QUEST_VAR,1,-2); f.assertReceipt(1,-5,4,3);
    }
    @Test void consecutiveAuthoredIncrementsAreNotDroppedOrReplayedFromOldSnapshot() throws Exception {
        var f=new Fixture();
        var a=restoredInc(7210301); var b=restoredInc(7210302);
        f.dispatch(a); f.dispatch(b);
        f.assertReceipt(1,2,3,2);
    }
    @Test void staleRemovedParentCannotMutateOrResave() throws Exception {
        var f=new Fixture();
        f.player.getQuestManager().getMainQuests().remove(PARENT);
        f.dispatch(restoredInc(7210301));
        assertEquals(0,f.parent.getQuestVar(1));
        assertEquals(1,f.parent.writes);
        assertTrue(f.player.notices.isEmpty());
    }
    @Test void staleReplacementParentIsUntouchedAndOldVarsNotRepublished() throws Exception {
        var f=new Fixture();
        var replacement=new RecordingParent(f.player);
        f.player.getQuestManager().getMainQuests().put(PARENT,replacement);
        f.dispatch(QuestExec.QUEST_EXEC_SET_QUEST_VAR,1,8);
        assertEquals(0,f.parent.getQuestVar(1));
        assertEquals(0,replacement.getQuestVar(1));
        assertEquals(1,f.parent.writes);
        assertEquals(0,replacement.writes);
        assertTrue(f.player.notices.isEmpty());
    }
    @Test void malformedAndUnknownSlotCannotMutate() {
        var f=new Fixture();
        var action=new QuestData.QuestExecParam(); action.setType(QuestExec.QUEST_EXEC_INC_QUEST_VAR);
        assertFalse(new ExecIncQuestVar().execute(f.quest,action,"1","bad"));
        assertFalse(new ExecIncQuestVar().execute(f.quest,action,"-1","1"));
        assertFalse(new ExecIncQuestVar().execute(f.quest,action,"999999","1"));
        assertEquals(1,f.parent.writes);
        assertTrue(f.player.notices.isEmpty());
    }
    @Test void rewardIndexAliasKeepsItsOwnReceiptWithoutExtraVariableSave() {
        var f=new Fixture();
        var map=GameData.getMainQuestDataMap();
        var old=map.put(PARENT,JsonUtils.decode("{subQuests:[],rewardIdList:[991,992]}",MainQuestData.class));
        try {
            var action=new QuestData.QuestExecParam(); action.setType(QuestExec.QUEST_EXEC_UPDATE_PARENT_QUEST_REWARD_INDEX);
            assertTrue(new ExecSetQuestVar().execute(f.quest,action,"1"));
            assertEquals(2,f.parent.writes);
            assertEquals(1,f.parent.getRewardIndex());
            assertEquals(0,f.parent.getQuestVar(1));
            assertTrue(f.player.notices.isEmpty());
        } finally { if(old==null)map.remove(PARENT); else map.put(PARENT,old); }
    }
}
