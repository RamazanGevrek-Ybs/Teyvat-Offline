package emu.grasscutter.game.city;

import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.*;
import emu.grasscutter.game.inventory.*;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.quest.*;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.proto.TakeCityReputationLevelRewardReqOuterClass.TakeCityReputationLevelRewardReq;
import emu.grasscutter.net.proto.TakeCityReputationParentQuestReqOuterClass.TakeCityReputationParentQuestReq;
import emu.grasscutter.net.proto.TakeTribalReputationLevelRewardReqOuterClass.TakeTribalReputationLevelRewardReq;
import emu.grasscutter.net.proto.TakeTribalReputationParentQuestReqOuterClass.TakeTribalReputationParentQuestReq;
import emu.grasscutter.server.packet.recv.*;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.utils.JsonUtils;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import java.lang.management.ManagementFactory;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(ServerResourceFixture.class)
final class ReputationClaimAuthorityTest {
    static final int CITY=998801, TRIBE=998802, LEVEL=998803, ITEM=998804, R1=998805,R2=998806,Q1=998807,Q2=998808;
    final List<Runnable> restore=new ArrayList<>();
    TestPlayer player;GameSession session;CityReputationData city,tribe;GameItem material;
    <T> void row(Map<Integer,T> map,int id,T value){var old=map.put(id,value);restore.add(()->{if(old==null)map.remove(id);else map.put(id,old);});}
    RewardData reward(int id,int count){return JsonUtils.decode("{rewardId:"+id+",rewardItemList:[{id:"+ITEM+",count:"+count+"}]}",RewardData.class);}
    @BeforeEach void setup()throws Exception{
        row(GameData.getReputationCityDataMap(),CITY,JsonUtils.decode("{cityId:"+CITY+"}",ReputationCityData.class));
        row(GameData.getReputationLevelDataMap(),(CITY<<8)+1,JsonUtils.decode("{cityId:"+CITY+",level:1,rewardId:"+R1+"}",ReputationLevelData.class));
        row(GameData.getTribalReputationDataMap(),TRIBE,JsonUtils.decode("{tribeId:"+TRIBE+",cityId:"+CITY+"}",TribalReputationData.class));
        row(GameData.getTribalReputationLevelDataMap(),LEVEL,JsonUtils.decode("{id:"+LEVEL+",tribeId:"+TRIBE+",rewardId:"+R1+"}",TribalReputationLevelData.class));
        for(int q:List.of(Q1,Q2)){
            int r=q==Q1?R1:R2;
            row(GameData.getReputationQuestDataMap(),q,JsonUtils.decode("{parentQuestId:"+q+",cityId:"+CITY+",rewardId:"+r+"}",ReputationQuestData.class));
            row(GameData.getTribalReputationQuestDataMap(),q,JsonUtils.decode("{parentQuestId:"+q+",tribeId:"+TRIBE+",rewardId:"+r+"}",TribalReputationQuestData.class));
        }
        row(GameData.getItemDataMap(),ITEM,JsonUtils.decode("{id:"+ITEM+",itemType:'ITEM_MATERIAL',materialType:'MATERIAL_NONE',stackLimit:1000}",ItemData.class));
        row(GameData.getRewardDataMap(),R1,reward(R1,3));
        var prior=GameData.getRewardDataMap().remove(R2);restore.add(()->{if(prior==null)GameData.getRewardDataMap().remove(R2);else GameData.getRewardDataMap().put(R2,prior);});
        player=new TestPlayer();city=new CityReputationData();tribe=new CityReputationData();
        for(int q:List.of(Q1,Q2)){var quest=new GameMainQuest();var finished=GameMainQuest.class.getDeclaredField("isFinished");finished.setAccessible(true);finished.setBoolean(quest,true);var state=GameMainQuest.class.getDeclaredField("state");state.setAccessible(true);state.set(quest,emu.grasscutter.game.quest.enums.ParentQuestState.PARENT_QUEST_STATE_FINISHED);player.getQuestManager().getMainQuests().put(q,quest);}
        player.setCityReputation(new HashMap<>(Map.of(CITY,city)));player.setTribalReputation(new HashMap<>(Map.of(TRIBE,tribe)));
        material=new GameItem(GameData.getItemDataMap().get(ITEM),10){@Override public void save(){}};
        player.getInventory().getInventoryTab(ItemType.ITEM_MATERIAL).onAddItem(material);
        session=new GameSession(null){@Override public Player getPlayer(){return player;}@Override public void send(BasePacket p){player.sent.add(p);}};
    }
    @AfterEach void restoreRows(){Collections.reverse(restore);restore.forEach(Runnable::run);}
    void request(boolean tribal,boolean quests)throws Exception{
        if(tribal){
            if(quests)new HandlerTakeTribalReputationParentQuestReq().handle(session,null,TakeTribalReputationParentQuestReq.newBuilder().setTribeId(TRIBE).addParentQuestList(Q1).addParentQuestList(Q2).build().toByteArray());
            else new HandlerTakeTribalReputationLevelRewardReq().handle(session,null,TakeTribalReputationLevelRewardReq.newBuilder().setTribeId(TRIBE).setLevel(1).build().toByteArray());
        }else{
            if(quests)new HandlerTakeCityReputationParentQuestReq().handle(session,null,TakeCityReputationParentQuestReq.newBuilder().setCityId(CITY).addParentQuestList(Q1).addParentQuestList(Q2).build().toByteArray());
            else new HandlerTakeCityReputationLevelRewardReq().handle(session,null,TakeCityReputationLevelRewardReq.newBuilder().setCityId(CITY).setLevel(1).build().toByteArray());
        }
    }
    Thread worker(boolean tribal,boolean quests,AtomicReference<Throwable> error){
        var t=new Thread(()->{try{request(tribal,quests);}catch(Throwable e){error.set(e);}},"fixture-reputation");t.setDaemon(true);t.start();return t;
    }
    void awaitInventoryBlock(Thread thread)throws Exception{
        int expected=System.identityHashCode(player.getInventory());long until=System.nanoTime()+TimeUnit.SECONDS.toNanos(3);
        while(System.nanoTime()<until){
            var info=ManagementFactory.getThreadMXBean().getThreadInfo(thread.threadId());
            if(info!=null&&info.getThreadState()==Thread.State.BLOCKED&&info.getLockInfo()!=null&&info.getLockInfo().getIdentityHashCode()==expected)return;
            if(!thread.isAlive())fail("returned before inventory monitor");Thread.sleep(2);
        }
        fail("not blocked at inventory monitor");
    }
    void overlap(boolean tribal,boolean quests)throws Exception{
        if(quests)GameData.getRewardDataMap().put(R2,reward(R2,4));
        var e1=new AtomicReference<Throwable>();var e2=new AtomicReference<Throwable>();Thread a,b;
        synchronized(player.getInventory()){a=worker(tribal,quests,e1);awaitInventoryBlock(a);b=worker(tribal,quests,e2);awaitInventoryBlock(b);}
        a.join(5000);b.join(5000);assertFalse(a.isAlive());assertFalse(b.isAlive());assertNull(e1.get());assertNull(e2.get());
        if(quests){assertEquals(17,material.getCount());assertEquals(Set.of(Q1,Q2),(tribal?tribe:city).getTakenQuests());}
        else {assertEquals(13,material.getCount());assertEquals(Set.of(1),(tribal?tribe:city).getTakenLevels());}
    }
    void missingBatch(boolean tribal)throws Exception{
        var data=tribal?tribe:city;
        request(tribal,true);assertEquals(10,material.getCount());assertTrue(data.getTakenQuests().isEmpty());
        GameData.getRewardDataMap().put(R2,reward(R2,4));
        request(tribal,true);assertEquals(17,material.getCount());assertEquals(Set.of(Q1,Q2),data.getTakenQuests());
        request(tribal,true);assertEquals(17,material.getCount());
    }
    @Test void duplicateCityLevelClaimOnlyPaysOnce()throws Exception{overlap(false,false);}
    @Test void duplicateTribalLevelClaimOnlyPaysOnce()throws Exception{overlap(true,false);}
    @Test void duplicateCityQuestClaimOnlyPaysOnce()throws Exception{overlap(false,true);}
    @Test void duplicateTribalQuestClaimOnlyPaysOnce()throws Exception{overlap(true,true);}
    @Test void cityMissingRewardBatchStaysPendingForRetry()throws Exception{missingBatch(false);}
    @Test void tribalMissingRewardBatchStaysPendingForRetry()throws Exception{missingBatch(true);}
    @Test void ordinaryCityAndTribalLevelClaimsRemainIndependent()throws Exception{
        request(false,false);request(true,false);request(false,false);request(true,false);
        assertEquals(16,material.getCount());assertEquals(Set.of(1),city.getTakenLevels());assertEquals(Set.of(1),tribe.getTakenLevels());
    }
    static final class TestPlayer extends Player{
        final List<BasePacket> sent=Collections.synchronizedList(new ArrayList<>());
        final QuestManager manager=new QuestManager(this);
        @Override public QuestManager getQuestManager(){return manager;}
        @Override public void sendPacket(BasePacket p){sent.add(p);}
        @Override public void save(){}
    }
}
