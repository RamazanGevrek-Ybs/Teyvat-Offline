package emu.grasscutter.game.quest;

import static emu.grasscutter.game.quest.enums.QuestCond.*;
import static emu.grasscutter.game.quest.enums.QuestState.*;
import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonParser;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.quest.conditions.ConditionIsDaytime;
import emu.grasscutter.game.quest.enums.QuestState;
import emu.grasscutter.game.world.TestWorld;
import emu.grasscutter.game.world.World;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.server.game.GameServer;
import emu.grasscutter.utils.FileUtils;
import emu.grasscutter.utils.JsonUtils;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(ServerResourceFixture.class)
class DaytimeQuestAcceptanceTest {
    static final int TARGET=2074201, EARLIER=2074208, OTHER=99902;
    emu.grasscutter.data.binout.config.ConfigGlobalCombat previousCombat;
    @BeforeEach void capture(){previousCombat=GameData.getConfigGlobalCombat();}
    @AfterEach void restore(){GameData.setConfigGlobalCombat(previousCombat);}
    static QuestData authored() throws Exception {
        var rows=JsonParser.parseString(new String(FileUtils.readResource("/quests/restored_accept_conditions_5_0.json"),StandardCharsets.UTF_8)).getAsJsonArray();
        for(var element:rows) {
            var row=element.getAsJsonObject();
            if(row.get("subId").getAsInt()!=TARGET)continue;
            row.addProperty("mainId",20742);
            row.add("finishCond",new com.google.gson.JsonArray());row.add("failCond",new com.google.gson.JsonArray());
            return JsonUtils.decode(row.toString(),QuestData.class);
        }
        throw new AssertionError("authored acceptance absent");
    }
    static class RecordingPlayer extends Player {
        final GameServer server;
        RecordingPlayer()throws Exception {
            server=emu.grasscutter.game.systems.TestPlayers.server();
            var field=GameServer.class.getDeclaredField("questSystem");field.setAccessible(true);field.set(server,new QuestSystem(server));
        }
        @Override public GameServer getServer(){return server;}
        @Override public void sendPacket(BasePacket p){}
    }
    static class Fixture implements AutoCloseable {
        final RecordingPlayer p=new RecordingPlayer();
        final QuestManager manager=p.getQuestManager();
        final TestWorld world=TestWorld.create(p);
        final QuestData data=authored();
        final Map<String,List<QuestData>> index=GameData.getBeginCondQuestMap();
        final Map<String,List<QuestData>> oldIndex=new HashMap<>();
        final Map<Integer,QuestData> oldDefinitions=new HashMap<>();
        final GameMainQuest main=new GameMainQuest(p,20742), otherMain=new GameMainQuest(p,999);
        int starts;
        final GameQuest target=new GameQuest(main,data){
            @Override public void start(){starts++;setState(QUEST_STATE_UNFINISHED);}
        };
        final GameQuest earlier=prerequisite(main,EARLIER,20742), other=prerequisite(otherMain,OTHER,999);
        Fixture()throws Exception {
            var f=World.class.getDeclaredField("timeLocked");f.setAccessible(true);f.set(world,true);
            manager.getMainQuests().put(20742,main);manager.getMainQuests().put(999,otherMain);
            main.getChildQuests().put(TARGET,target);main.getChildQuests().put(EARLIER,earlier);otherMain.getChildQuests().put(OTHER,other);
            target.setState(QUEST_STATE_UNSTARTED); earlier.setState(QUEST_STATE_FINISHED);other.setState(QUEST_STATE_FINISHED);
            for(var q:List.of(target,earlier,other))oldDefinitions.put(q.getSubQuestId(),GameData.getQuestDataMap().put(q.getSubQuestId(),q.getQuestData()));
            for(var c:data.getAcceptCond()){
                var key=QuestData.questConditionKey(c.getType(),c.getParam()[0],c.getParamStr());
                oldIndex.put(key,index.put(key,List.of(data)));
            }
        }
        GameQuest prerequisite(GameMainQuest parent,int id,int parentId){
            return new GameQuest(parent,JsonUtils.decode("{subId:"+id+",mainId:"+parentId+",acceptCond:[],finishCond:[],failCond:[]}",QuestData.class));
        }
        void time(long absoluteHour){world.changeTime(absoluteHour*60*1000);}
        void tick(long absoluteHour)throws Exception{time(absoluteHour);manager.checkGameTimeWindow(absoluteHour);manager.flushPendingEvents();}
        boolean evaluate(int[] progress,emu.grasscutter.game.quest.enums.QuestCond event,int id){
            return QuestManager.meetsAcceptConditions(new QuestSystem(null),p,data,progress,event,"",id);
        }
        @Override public void close(){
            oldDefinitions.forEach((k,v)->{if(v==null)GameData.getQuestDataMap().remove((int)k);else GameData.getQuestDataMap().put(k,v);});
            oldIndex.forEach((k,v)->{if(v==null)index.remove(k);else index.put(k,v);});
        }
    }
    @Test void actualAuthoredStateEventCanAcceptWhenDaytimeAlreadyTrue()throws Exception{
        try(var f=new Fixture()){f.time(6);assertTrue(f.evaluate(new int[3],QUEST_COND_STATE_EQUAL,EARLIER));}
    }
    @Test void daytimeMustNotStayLatchedAfterNightBeforeOtherPrerequisite()throws Exception{
        try(var f=new Fixture()){f.other.setState(QUEST_STATE_UNFINISHED);f.time(18);var progress=new int[3];
            assertFalse(f.evaluate(progress,QUEST_COND_IS_DAYTIME,1));f.time(19);f.other.setState(QUEST_STATE_FINISHED);
            assertFalse(f.evaluate(progress,QUEST_COND_STATE_EQUAL,OTHER));}
    }
    @Test void actualQueuedDayTransitionNaturallyStartsIndexedAuthoredQuest()throws Exception{
        try(var f=new Fixture()){f.tick(5);assertEquals(0,f.starts);f.tick(6);assertEquals(1,f.starts);assertEquals(QUEST_STATE_UNFINISHED,f.target.getState());
            f.tick(6);f.tick(7);f.tick(19);f.tick(30);assertEquals(1,f.starts);}
    }
    @Test void dayEventCannotStartWithoutBothAuthoredPrerequisites()throws Exception{
        try(var f=new Fixture()){f.other.setState(QUEST_STATE_UNFINISHED);f.tick(5);f.tick(6);assertEquals(0,f.starts);
            assertArrayEquals(new int[]{1,1,0},f.manager.getAcceptProgressLists().get(TARGET));}
    }
    @Test void firstObservedDayAfterLoginWakesEvenWithoutPriorClockEvent()throws Exception{
        try(var f=new Fixture()){f.tick(30);assertEquals(1,f.starts);}
    }
    @Test void delayedMorningWakeCannotStartAtNight()throws Exception{
        try(var f=new Fixture()){
            var entered=new CountDownLatch(1);var release=new CountDownLatch(1);
            var blocker=QuestManager.eventExecutor.submit(()->{entered.countDown();try{assertTrue(release.await(5,TimeUnit.SECONDS));}catch(InterruptedException e){Thread.currentThread().interrupt();throw new AssertionError(e);}});
            try {
                assertTrue(entered.await(5,TimeUnit.SECONDS));
                f.time(6);f.manager.checkGameTimeWindow(6);f.time(19);
            } finally {release.countDown();}
            blocker.get(5,TimeUnit.SECONDS);f.manager.flushPendingEvents();assertEquals(0,f.starts);
        }
    }
    @Test void noWorldOrInvalidFlagCannotSatisfyCondition()throws Exception{
        var cond=authored().getAcceptCond().get(1);
        assertFalse(new ConditionIsDaytime().execute(new Player(),authored(),cond,"",1));
        try(var f=new Fixture()){cond.setParam(new int[]{2,0});f.time(23);assertFalse(new ConditionIsDaytime().execute(f.p,f.data,cond,"",2));}
    }
    @Test void existingInclusiveHoursArePreservedAcrossDays()throws Exception{
        try(var f=new Fixture()){
            var cond=f.data.getAcceptCond().get(1);var handler=new ConditionIsDaytime();
            for(long h:new long[]{5,6,18,19,29,30,42,43}){
                f.time(h);boolean expected=h%24>=6&&h%24<=18;
                assertEquals(expected,handler.execute(f.p,f.data,cond,"",1));
            }
        }
    }
}
