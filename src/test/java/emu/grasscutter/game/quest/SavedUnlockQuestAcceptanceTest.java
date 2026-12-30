package emu.grasscutter.game.quest;

import static emu.grasscutter.game.quest.enums.QuestCond.*;
import static emu.grasscutter.game.quest.enums.QuestState.*;
import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonParser;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.quest.conditions.ConditionOpenStateEqual;
import emu.grasscutter.game.quest.conditions.ConditionPersonalLineUnlock;
import emu.grasscutter.game.quest.enums.QuestCond;
import emu.grasscutter.game.activity.ActivityManager;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.server.game.GameServer;
import emu.grasscutter.utils.FileUtils;
import emu.grasscutter.utils.JsonUtils;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import sun.misc.Unsafe;

@ExtendWith(ServerResourceFixture.class)
class SavedUnlockQuestAcceptanceTest {
    static QuestData authored(int subId, int parent) throws Exception {
        var rows=JsonParser.parseString(new String(FileUtils.readResource("/quests/restored_accept_conditions_5_0.json"),StandardCharsets.UTF_8)).getAsJsonArray();
        for(var element:rows) {
            var row=element.getAsJsonObject();
            if(row.get("subId").getAsInt()!=subId)continue;
            row.addProperty("mainId",parent);row.add("finishCond",new com.google.gson.JsonArray());row.add("failCond",new com.google.gson.JsonArray());
            return JsonUtils.decode(row.toString(),QuestData.class);
        }
        throw new AssertionError("authored row absent "+subId);
    }
    static class A extends ActivityManager {
        boolean ended;
        A(){super(null);}
        @Override public boolean hasActivityEnded(int id){return id==5051001&&ended;}
    }
    static class P extends Player {
        final GameServer server;A activities;
        P()throws Exception {
            server=emu.grasscutter.game.systems.TestPlayers.server();
            setSession(new emu.grasscutter.server.game.GameSession(server){@Override public void send(BasePacket p){}});
            var f=GameServer.class.getDeclaredField("questSystem");f.setAccessible(true);f.set(server,new QuestSystem(server));
            var uf=Unsafe.class.getDeclaredField("theUnsafe");uf.setAccessible(true);activities=(A)((Unsafe)uf.get(null)).allocateInstance(A.class);
        }
        @Override public GameServer getServer(){return server;}
        @Override public ActivityManager getActivityManager(){return activities;}
        @Override public void sendPacket(BasePacket p){}
    }
    static class Fixture implements AutoCloseable {
        final P p=new P(); final QuestManager manager=p.getQuestManager();final QuestData data;
        int starts;
        final Map<String,List<QuestData>> index=GameData.getBeginCondQuestMap();
        final Map<String,List<QuestData>> oldIndex=new HashMap<>();
        final Map<Integer,QuestData> oldDefinitions=new HashMap<>();
        final GameQuest target;
        Fixture(int subId,int parentId)throws Exception {
            data=authored(subId,parentId);
            var main=new GameMainQuest(p,parentId);
            manager.getMainQuests().put(parentId,main);
            target=new GameQuest(main,data){@Override public void start(){starts++;setState(QUEST_STATE_UNFINISHED);}};
            main.getChildQuests().put(subId,target);target.setState(QUEST_STATE_UNSTARTED);
            oldDefinitions.put(subId,GameData.getQuestDataMap().put(subId,data));
            for(var c:data.getAcceptCond()) {
                var key=QuestData.questConditionKey(c.getType(),c.getParam()[0],c.getParamStr());
                oldIndex.put(key,index.put(key,List.of(data)));
            }
        }
        GameQuest prerequisite(int id,int parent){
            var m=new GameMainQuest(p,parent);manager.getMainQuests().put(parent,m);
            var q=new GameQuest(m,JsonUtils.decode("{subId:"+id+",mainId:"+parent+",acceptCond:[],finishCond:[],failCond:[]}",QuestData.class));
            m.getChildQuests().put(id,q);oldDefinitions.put(id,GameData.getQuestDataMap().put(id,q.getQuestData()));q.setState(QUEST_STATE_UNFINISHED);return q;
        }
        boolean evaluate(int[] progress,QuestCond type,int id){
            return QuestManager.meetsAcceptConditions(new QuestSystem(null),p,data,progress,type,"",id);
        }
        void ready(){
            manager.onActivitiesReady();manager.flushPendingEvents();
        }
        @Override public void close(){
            oldDefinitions.forEach((k,v)->{if(v==null)GameData.getQuestDataMap().remove((int)k);else GameData.getQuestDataMap().put(k,v);});
            oldIndex.forEach((k,v)->{if(v==null)index.remove(k);else index.put(k,v);});
        }
    }
    @Test void paidPersonalLineReevaluatedOnOtherAuthoredEvent()throws Exception {
        try(var f=new Fixture(1012001,1012)) {
            f.p.getPersonalLineList().add(13);f.p.getQuestGlobalVariables().put(10003,1);
            assertTrue(f.evaluate(new int[2],QUEST_COND_QUEST_GLOBAL_VAR_EQUAL,10003));
        }
    }
    @Test void paidPersonalLineRecoveredByActualActivitiesReadyAndNeverChargedAgain()throws Exception {
        try(var f=new Fixture(1012001,1012)) {
            f.p.getPersonalLineList().add(13);f.p.getQuestGlobalVariables().put(10003,1);
            int keys=f.p.getLegendaryKey();f.ready();assertEquals(1,f.starts);assertEquals(QUEST_STATE_UNFINISHED,f.target.getState());
            f.ready();assertEquals(1,f.starts);assertEquals(keys,f.p.getLegendaryKey());assertEquals(Set.of(13),f.p.getPersonalLineList());
        }
    }
    @Test void unpaidLineNeverInferredDespiteOtherPrerequisite()throws Exception {
        try(var f=new Fixture(1012001,1012)) {
            f.p.getQuestGlobalVariables().put(10003,1);f.ready();assertEquals(0,f.starts);assertTrue(f.p.getPersonalLineList().isEmpty());
            assertFalse(f.evaluate(new int[2],QUEST_COND_QUEST_GLOBAL_VAR_EQUAL,10003));
        }
    }
    @Test void actualOpenStateOnlyQuestRescannedWithoutNewUnlock()throws Exception {
        try(var f=new Fixture(7065101,70651)) {
            f.p.getOpenStates().put(1404,1);f.ready();assertEquals(1,f.starts);assertEquals(QUEST_STATE_UNFINISHED,f.target.getState());
            f.ready();assertEquals(1,f.starts);assertEquals(Map.of(1404,1),f.p.getOpenStates());
        }
    }
    @Test void missingOrExplicitClosedStateCannotStartOrBeInferred()throws Exception {
        try(var f=new Fixture(7065101,70651)) {
            f.ready();assertEquals(0,f.starts);assertTrue(f.p.getOpenStates().isEmpty());
            f.p.getOpenStates().put(1404,0);f.ready();assertEquals(0,f.starts);
            assertArrayEquals(new int[]{0},f.manager.getAcceptProgressLists().get(7065101));
        }
    }
    @Test void oldOpenStateMatchCannotStartAfterActualStateClosed()throws Exception {
        try(var f=new Fixture(7267201,72672)) {
            var previous=f.prerequisite(200711,2007);f.p.activities.ended=true;f.p.getOpenStates().put(1502,1);
            var progress=new int[3];assertFalse(f.evaluate(progress,QUEST_COND_OPEN_STATE_EQUAL,1502));
            f.p.getOpenStates().put(1502,0);previous.setState(QUEST_STATE_FINISHED);
            assertFalse(f.evaluate(progress,QUEST_COND_STATE_EQUAL,200711));
            f.p.getOpenStates().put(1502,1);assertTrue(f.evaluate(progress,QUEST_COND_OPEN_STATE_EQUAL,1502));
        }
    }
    @Test void originalLiveOpenStatePublisherStillAdmitsExactQuestOnce()throws Exception {
        try(var f=new Fixture(7065101,70651)){
            f.p.getProgressManager().forceSetOpenState(1404,1);f.manager.flushPendingEvents();
            assertEquals(1,f.starts);f.p.getProgressManager().forceSetOpenState(1404,1);f.manager.flushPendingEvents();
            assertEquals(1,f.starts);
        }
    }
    @Test void originalPaidLineEventStillAdmitsExactQuest()throws Exception {
        try(var f=new Fixture(1012001,1012)){
            f.p.getQuestGlobalVariables().put(10003,1);f.p.addPersonalLine(13);f.manager.flushPendingEvents();
            assertEquals(1,f.starts);
        }
    }
    @Test void missingOpenStateIsNotProofOfExplicitZero()throws Exception {
        var p=new P();var data=authored(7065101,70651);var c=data.getAcceptCond().getFirst();c.setParam(new int[]{1404,0});
        assertFalse(new ConditionOpenStateEqual().execute(p,data,c,"",1404));
        p.getOpenStates().put(1404,0);assertTrue(new ConditionOpenStateEqual().execute(p,data,c,"",1404));
    }
}
