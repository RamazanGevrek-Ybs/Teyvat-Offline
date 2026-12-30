package emu.grasscutter.game.talk;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.Gson;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.Grasscutter;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.TalkConfigData;
import emu.grasscutter.data.excels.gcg.GcgGameGroupData;
import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.entity.EntityNPC;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.SceneType;
import emu.grasscutter.game.quest.*;
import emu.grasscutter.game.quest.enums.*;
import emu.grasscutter.game.systems.TestPlayers;
import emu.grasscutter.game.world.*;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.proto.NpcTalkReqOuterClass.NpcTalkReq;
import emu.grasscutter.net.proto.NpcTalkRspOuterClass.NpcTalkRsp;
import emu.grasscutter.server.game.*;
import emu.grasscutter.server.packet.recv.HandlerNpcTalkReq;
import emu.grasscutter.server.scheduler.ServerTaskScheduler;
import java.lang.reflect.Field;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

/** Actual talk admission, actual packet handler and real GCG scheduler; synthetic authored row
 * shaped like existing GcgSystemTest. No scheduled duel is executed. */
@ExtendWith(ServerResourceFixture.class)
final class NpcTalkGcgAdmissionTest {
    static final int MAIN=992301,STEP=992302,TALK=992303,NPC=992304,WRONG=992305,GROUP=992306;
    static final Gson JSON=new Gson();
    P p; GameMainQuest main; GameQuest step; EntityNPC correct,wrong;
    ServerTaskScheduler scheduler;
    TalkConfigData oldTalk;QuestData oldStep;GcgGameGroupData oldGroup;
    Field index;Object oldIndex;boolean oldScripts;
    static class P extends Player {
        boolean admit=true;
        int execs;
        boolean nativeTransfer;
        List<String> progress=new ArrayList<>();
        final TalkManager tm=new TalkManager(this,e->admit,(d,e)->{
            if(nativeTransfer)new emu.grasscutter.game.talk.exec.ExecTransSceneDummyPoint().execute(this,d,e);
            execs++;
        },
                (t,id)->progress.add(t.toString()+":"+id));
        @Override public TalkManager getTalkManager(){return tm;}
        @Override public void save(){}
    }
    static class Session extends GameSession {
        final P p;List<BasePacket> packets=new ArrayList<>();
        Session(P p){super(null);this.p=p;}
        @Override public Player getPlayer(){return p;}
        @Override public void send(BasePacket packet){packets.add(packet);}
    }
    @BeforeEach void setup()throws Exception {
        oldScripts=Grasscutter.getConfig().server.game.enableScriptInBigWorld;
        Grasscutter.getConfig().server.game.enableScriptInBigWorld=false;
        index=TalkManager.class.getDeclaredField("previousTalks");index.setAccessible(true);oldIndex=index.get(null);index.set(null,null);
        p=new P();p.setUid(992311);var server=TestPlayers.server();
        scheduler=new ServerTaskScheduler();var sf=GameServer.class.getDeclaredField("scheduler");sf.setAccessible(true);sf.set(server,scheduler);
        p.setSession(new GameSession(server));
        var world=TestWorld.create(p);var scene=new TestWorld.TestScene(world,3,SceneType.SCENE_WORLD);p.setScene(scene);
        correct=new EntityNPC(scene,NPC,new Position(),new Position());wrong=new EntityNPC(scene,WRONG,new Position(),new Position());
        scene.getEntities().put(correct.getId(),correct);scene.getEntities().put(wrong.getId(),wrong);
        var data=JSON.fromJson("{subId:"+STEP+",mainId:"+MAIN+",finishCond:[{type:'QUEST_CONTENT_GCG_GUIDE_PROGRESS',param:["+GROUP+",0]}],failCond:[],guide:{type:'QUEST_GUIDE_NPC',param:['"+NPC+"']}}",QuestData.class);
        oldStep=GameData.getQuestDataMap().put(STEP,data);
        oldGroup=GameData.getGcgGameGroupDataMap().put(GROUP,JSON.fromJson("{id:"+GROUP+",levelList:[30101]}",GcgGameGroupData.class));
        var talk=JSON.fromJson("{id:"+TALK+",questId:"+MAIN+",npcId:["+NPC+"],beginCond:[{type:'QUEST_COND_STATE_EQUAL',param:['"+STEP+"','2']}]}",TalkConfigData.class);
        talk.onLoad();talk.setFinishExec(List.of(new TalkConfigData.TalkExecParam()));
        oldTalk=GameData.getTalkConfigDataMap().put(TALK,talk);
        main=new GameMainQuest(p,MAIN){@Override public void save(){}};
        step=new GameQuest(main,data);step.setState(QuestState.QUEST_STATE_UNFINISHED);main.getChildQuests().put(STEP,step);
        p.getQuestManager().getMainQuests().put(MAIN,main);
    }
    @AfterEach void cleanup()throws Exception{
        Grasscutter.getConfig().server.game.enableScriptInBigWorld=oldScripts;
        if(index!=null)index.set(null,oldIndex);restore(GameData.getTalkConfigDataMap(),TALK,oldTalk);
        restore(GameData.getQuestDataMap(),STEP,oldStep);restore(GameData.getGcgGameGroupDataMap(),GROUP,oldGroup);
    }
    static<T>void restore(Map<Integer,T> map,int id,T old){if(old==null)map.remove(id);else map.put(id,old);}
    NpcTalkRsp request(int id,boolean fallback)throws Exception{
        var req=NpcTalkReq.newBuilder().setTalkId(TALK);
        if(fallback)req.setEntityId(id);else req.setNpcEntityId(id);
        var s=new Session(p);new HandlerNpcTalkReq().handle(s,new byte[0],req.build().toByteArray());
        assertEquals(1,s.packets.size());
        var rsp=NpcTalkRsp.parseFrom(s.packets.get(0).getData());
        assertEquals(TALK,rsp.getCurTalkId());assertEquals(fallback?0:id,rsp.getNpcEntityId());assertEquals(fallback?id:0,rsp.getEntityId());
        return rsp;
    }
    int tasks(){int i=0;while(scheduler.getTask(i)!=null)i++;return i;}
    void none(){assertEquals(0,p.execs);assertTrue(p.progress.isEmpty());assertTrue(main.getTalks().isEmpty());assertEquals(0,tasks());}
    void accepted(){
        assertEquals(1,p.execs);assertEquals(List.of("QUEST_CONTENT_COMPLETE_ANY_TALK:"+TALK,"QUEST_CONTENT_COMPLETE_TALK:"+TALK,"QUEST_COND_COMPLETE_TALK:"+TALK),p.progress);
        assertTrue(main.getTalks().containsKey(TALK));assertEquals(1,tasks());
    }
    @Test void pluginVetoCannotScheduleDuelAndRetryNormallyAccepts()throws Exception{
        p.admit=false;request(correct.getId(),false);none();
        p.admit=true;request(correct.getId(),false);accepted();
    }
    @Test void wrongLoadedNpcCannotScheduleDuel()throws Exception{
        request(wrong.getId(),false);none();
    }
    @Test void overlapWithPreparedTalkDoesNotScheduleDuelWithoutExecution()throws Exception{
        try(var reservation=p.tm.prepareQuestSkipTalk(TALK)){
            assertNotNull(reservation);request(correct.getId(),false);none();
        }
    }
    @Test void acceptedTalkRetainsExistingProgressAndSchedulesExactlyOneDuel()throws Exception{
        request(correct.getId(),false);accepted();
    }
    @Test void olderEntityIdFieldFallbackStillAcceptsCorrectNpc()throws Exception{
        request(correct.getId(),true);accepted();
    }
    @Tag("requires-transfer-receipt")
    @Test void rejectedSoleTransferRespondsFailureAndDoesNotScheduleActiveGcgLesson()throws Exception{
        p.nativeTransfer=true;
        var action=GameData.getTalkConfigDataMap().get(TALK).getFinishExec().getFirst();
        action.setType(TalkExec.TALK_EXEC_TRANS_SCENE_DUMMY_POINT);
        action.setParam(new String[]{"3","[4_1:1,2,3]"});
        var rsp=request(correct.getId(),false);assertNotEquals(0,rsp.getRetcode());none();
        p.nativeTransfer=false;request(correct.getId(),false);accepted();
    }
    @Test void acceptedTalkWithoutActiveGcgStepDoesNotScheduleDuel()throws Exception{
        step.setState(QuestState.QUEST_STATE_FINISHED);request(correct.getId(),false);
        assertEquals(1,p.execs);assertTrue(main.getTalks().containsKey(TALK));assertEquals(0,tasks());
    }
}
