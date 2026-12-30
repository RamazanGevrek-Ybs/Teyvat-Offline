package emu.grasscutter.game.quest.exec;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonParser;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.quest.*;
import emu.grasscutter.game.quest.enums.QuestExec;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.proto.QuestGlobalVarNotifyOuterClass.QuestGlobalVarNotify;
import emu.grasscutter.server.packet.send.PacketQuestGlobalVarNotify;
import emu.grasscutter.utils.FileUtils;
import emu.grasscutter.utils.JsonUtils;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(ServerResourceFixture.class)
class DeferredGlobalQuestVarReceiptTest {
    static class RecordingPlayer extends Player {
        final List<BasePacket> notices=new ArrayList<>();
        Map<Integer,Integer> snapshot;
        int writes;
        @Override public void save() { writes++; snapshot=Map.copyOf(getQuestGlobalVariables()); }
        @Override public void sendPacket(BasePacket packet) {
            if(packet instanceof PacketQuestGlobalVarNotify) notices.add(packet);
        }
    }
    static class Fixture {
        final RecordingPlayer player=new RecordingPlayer();
        final GameMainQuest parent=new GameMainQuest(player,991939);
        final GameQuest quest=new GameQuest(parent,JsonUtils.decode("{subId:99193901,mainId:991939,finishCond:[],failCond:[]}",QuestData.class));
        Fixture() {
            player.getQuestManager().getMainQuests().put(991939,parent);
            player.save();
        }
        void dispatch(QuestData.QuestExecParam action) throws Exception {
            new QuestSystem(null).triggerExec(quest,action,action.getParam());
            QuestManager.eventExecutor.submit(()->{}).get(5,TimeUnit.SECONDS);
            QuestManager.eventExecutor.submit(()->{}).get(5,TimeUnit.SECONDS);
        }
        void receipt(int key,int value,int writes,int notices) throws Exception {
            var packet=QuestGlobalVarNotify.parseFrom(player.notices.getLast().getData());
            assertAll(
                ()->assertEquals(value,player.getQuestGlobalVariables().get(key)),
                ()->assertEquals(value,player.snapshot.get(key)),
                ()->assertEquals(writes,player.writes),
                ()->assertEquals(notices,player.notices.size()),
                ()->assertTrue(packet.getVarListList().stream().anyMatch(v->v.getKey()==key&&v.getValue()==value))
            );
        }
    }
    static QuestData.QuestExecParam authored(int subId,QuestExec type) throws Exception {
        for(var row:JsonParser.parseString(new String(FileUtils.readResource("/quests/restored_execs_6_5.json"),StandardCharsets.UTF_8)).getAsJsonArray()) {
            var data=row.getAsJsonObject();
            if(data.get("subId").getAsInt()!=subId) continue;
            for(var e:data.getAsJsonArray("beginExec")) {
                if(e.getAsJsonObject().get("type").getAsString().equals(type.name()))
                    return JsonUtils.decode(e.toString(),QuestData.QuestExecParam.class);
            }
        }
        throw new AssertionError("authored row absent");
    }
    static QuestData.QuestExecParam action(QuestExec type,String... args) {
        var a=new QuestData.QuestExecParam(); a.setType(type); a.setParam(args); return a;
    }
    @Test void exactAuthoredSetAndResetPersist() throws Exception {
        var f=new Fixture(); var a=authored(102401,QuestExec.QUEST_EXEC_SET_QUEST_GLOBAL_VAR);
        var b=authored(102402,QuestExec.QUEST_EXEC_SET_QUEST_GLOBAL_VAR);
        assertArrayEquals(new String[]{"10009","5"},a.getParam());
        assertArrayEquals(new String[]{"10009","0"},b.getParam());
        f.dispatch(a); f.receipt(10009,5,2,1);
        f.dispatch(b); f.receipt(10009,0,3,2);
    }
    @Test void exactAuthoredIncrementPersists() throws Exception {
        var f=new Fixture(); var a=authored(7380401,QuestExec.QUEST_EXEC_INC_QUEST_GLOBAL_VAR);
        assertArrayEquals(new String[]{"23042","1"},a.getParam());
        int previous=f.player.getQuestManager().getQuestGlobalVarValue(23042);
        f.dispatch(a); f.receipt(23042,previous+1,2,1);
        f.dispatch(a); f.receipt(23042,previous+2,3,2);
    }
    @Test void decrementKeepsExistingSignedMath() throws Exception {
        var f=new Fixture(); f.dispatch(action(QuestExec.QUEST_EXEC_SET_QUEST_GLOBAL_VAR,"23042","1"));
        f.dispatch(action(QuestExec.QUEST_EXEC_DEC_QUEST_GLOBAL_VAR,"23042","7")); f.receipt(23042,-6,3,2);
    }
    @Test void batchPersistsAllPairsInOneWrite() throws Exception {
        var f=new Fixture(); f.dispatch(action(QuestExec.QUEST_EXEC_SET_QUEST_GLOBAL_VAR,"10009,23042","5,9"));
        f.receipt(10009,5,2,2); f.receipt(23042,9,2,2);
    }
    @Test void invalidSetCannotChangeMapOrWrite() {
        var f=new Fixture();
        assertFalse(new ExecSetQuestGlobalVar().execute(f.quest,null,"10009,23042","5,bad"));
        assertEquals(1,f.player.writes);
        assertTrue(f.player.getQuestGlobalVariables().isEmpty());
        assertTrue(f.player.notices.isEmpty());
    }
}
