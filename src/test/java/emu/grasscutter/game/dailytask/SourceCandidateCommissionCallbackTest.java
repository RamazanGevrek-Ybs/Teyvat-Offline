package emu.grasscutter.game.dailytask;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.Gson;
import emu.grasscutter.Grasscutter;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.config.NaturalProfilePolicy;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.*;
import emu.grasscutter.game.inventory.*;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.ActionReason;
import emu.grasscutter.game.world.*;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.proto.DailyTaskDataNotifyOuterClass.DailyTaskDataNotify;
import emu.grasscutter.net.proto.WorldOwnerDailyTaskNotifyOuterClass.WorldOwnerDailyTaskNotify;
import emu.grasscutter.net.proto.TakeDailyTaskScoreRewardReq._TakeDailyTaskScoreRewardReq;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.recv.HandlerTakeDailyTaskScoreRewardReq;
import emu.grasscutter.server.packet.send.*;
import java.lang.reflect.Field;
import java.util.*;
import java.util.concurrent.ConcurrentMap;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import sun.misc.Unsafe;

/** Source-derived task/group/count tuples; synthetic reward/scene fixtures, not native certification. */
@ExtendWith(ServerResourceFixture.class)
class SourceCandidateCommissionCallbackTest {
    private static final Gson G = new Gson();
    private static final int TODAY=20261230, ITEM=990001, PREVIEW=990002, BONUS=990003;
    private static final int[] TASKS={10500,11100,10107,10203};
    private static final int[] GROUPS={133004253,133008493,133003503,133004263};
    private static final int[] COUNTS={1,1,5,5};
    private Object oldServer;
    private List<Map> maps;
    private List<Map> old;
    private String oldDb;
    private RecordingPlayer p;
    private Manager m;

    @BeforeEach @SuppressWarnings({"rawtypes","unchecked"})
    void setup() throws Exception {
        var cache=DailyTaskManager.class.getDeclaredField("GROUP_RESOURCE_SUPPORT_CACHE");
        cache.setAccessible(true);
        maps=List.of(GameData.getDailyTaskDataMap(),GameData.getDailyTaskLevelDataMap(),
            GameData.getDailyTaskRewardDataMap(),GameData.getRewardPreviewDataMap(),
            GameData.getItemDataMap(),(ConcurrentMap) cache.get(null));
        old=maps.stream().map(HashMap::new).map(x -> (Map)x).toList();
        maps.forEach(Map::clear);
        var config=Grasscutter.getConfig();
        oldDb=config.databaseInfo.game.collection; config.databaseInfo.game.collection=NaturalProfilePolicy.DB;
        p=new RecordingPlayer();
        m=new Manager(p); p.manager=m;
        GameData.getDailyTaskLevelDataMap().put(1,G.fromJson("{ID:1,minPlayerLevel:12,maxPlayerLevel:60,scorePreviewRewardId:"+BONUS+"}",DailyTaskLevelData.class));
        GameData.getDailyTaskRewardDataMap().put(1,G.fromJson("{ID:1,dropVec:[{previewRewardId:"+PREVIEW+"}]}",DailyTaskRewardData.class));
        GameData.getItemDataMap().put(ITEM,G.fromJson("{id:"+ITEM+",itemType:ITEM_MATERIAL,materialType:MATERIAL_EXCHANGE}",ItemData.class));
        GameData.getRewardPreviewDataMap().put(PREVIEW,G.fromJson("{id:"+PREVIEW+",previewItemsArray:[{id:"+ITEM+",count:2}]}",RewardPreviewData.class));
        GameData.getRewardPreviewDataMap().put(BONUS,G.fromJson("{id:"+BONUS+",previewItemsArray:[{id:"+ITEM+",count:5}]}",RewardPreviewData.class));
        for(int i=0;i<4;i++) row(TASKS[i],1,GROUPS[i],COUNTS[i]);
        Field sf=Grasscutter.class.getDeclaredField("gameServer");sf.setAccessible(true);oldServer=sf.get(null);
        var server=allocate(emu.grasscutter.server.game.GameServer.class);
        Field sc=emu.grasscutter.server.game.GameServer.class.getDeclaredField("scheduler");sc.setAccessible(true);
        sc.set(server,new emu.grasscutter.server.scheduler.ServerTaskScheduler());sf.set(null,server);
    }
    @AfterEach @SuppressWarnings({"rawtypes","unchecked"})
    void teardown() throws Exception{
        Field sf=Grasscutter.class.getDeclaredField("gameServer");sf.setAccessible(true);sf.set(null,oldServer);
        Grasscutter.getConfig().databaseInfo.game.collection=oldDb;
        for(int i=0;i<maps.size();i++){maps.get(i).clear();maps.get(i).putAll(old.get(i));}
    }
    @SuppressWarnings("unchecked")
    private void row(int id,int city,int group,int progress){
        var row=G.fromJson("{id:"+id+",cityId:"+city+",type:DAILY_TASK_SCENE,finishType:DAILY_FINISH_MONSTER_NUM,finishProgress:"+progress+",taskRewardId:1,newGroupVec:["+group+"]}",DailyTaskData.class);
        GameData.getDailyTaskDataMap().put(id,row); maps.getLast().put(group,true);
    }
    private void certify(){m.cert=Set.of(TASKS[0],TASKS[1],TASKS[2],TASKS[3]);}
    @Test void naturalBoardProgressThroughActualDeathCallbackAndKatheryneHandler() throws Exception {
        certify();assertEquals(4,m.ensureDailyTasksForToday());
        var scene=allocate(RecordingScene.class);scene.players=List.of(p);
        scene.packets=new ArrayList<>();
        var session=new RecordingSession();session.p=p;
        var handler=new HandlerTakeDailyTaskScoreRewardReq();
        var req=_TakeDailyTaskScoreRewardReq.newBuilder().setIsClaimDailyAttendance(false).build().toByteArray();
        handler.handle(session,new byte[0],req);assertEquals(0,p.paid);
        m.onMonsterDeath(scene,GROUPS[0],new Position(1000,0,0));assertEquals(0,m.getFinishedCount());
        m.onMonsterDeath(scene,999,new Position());assertEquals(0,m.getFinishedCount());
        for(int i=0;i<4;i++){
            for(int j=1;j<=COUNTS[i];j++){
                m.onMonsterDeath(scene,GROUPS[i],new Position());
                assertEquals(j,m.getDailyTask(TASKS[i]).getProgress());
                assertEquals(j==COUNTS[i]?i+1:i,m.getFinishedCount());
                if(j<COUNTS[i]) assertEquals(i*2,p.paid);
            }
            m.onMonsterDeath(scene,GROUPS[i],new Position());
            assertEquals(i+1,m.getFinishedCount());
        }
        assertEquals(8,p.paid);assertFalse(m.isScoreRewardTaken(),"do not auto-claim");
        handler.handle(session,new byte[0],req);assertEquals(13,p.paid);assertTrue(m.isScoreRewardTaken());
        handler.handle(session,new byte[0],req);assertEquals(13,p.paid);
        assertEquals(3,session.packets.size());
        var reload=G.fromJson(G.toJson(m),Manager.class);reload.setPlayer(p);p.manager=reload;
        reload.cert=Set.of(TASKS[0],TASKS[1],TASKS[2],TASKS[3]);
        handler.handle(session,new byte[0],req);assertEquals(13,p.paid);
    }
    private static class Manager extends DailyTaskManager {
        transient Set<Integer> cert=Set.of(); transient int saves; int date=TODAY;
        Manager(Player p){super(p);}
        Set<Integer> certifiedNaturalCommissionIds(){return cert;}
        @Override int getCurrentDateKey(){return date;}
        @Override public void save(){saves++;}
    }
    private static class RecordingPlayer extends Player {
        Manager manager;int paid; int rank=12; final Position pos=new Position();
        final Inventory inv=new Inventory(this){
            @Override public InventoryAddResult addItems(Collection<GameItem> items,ActionReason reason){
                paid+=items.stream().mapToInt(GameItem::getCount).sum();
                return new InventoryAddResult(items.stream().map(item->new InventoryAddResult.Entry(item.getItemId(),item.getCount(),item.getCount(),InventoryAddResult.Status.ADDED)).toList());
            }
        };
        @Override public int getUid(){return 10001;}
        @Override public int getLevel(){return rank;}
        @Override public DailyTaskManager getDailyTaskManager(){return manager;}
        @Override public Inventory getInventory(){return inv;}
        @Override public Position getPosition(){return pos;}
        @Override public boolean isOnline(){return false;}
        @Override public void save(){}
        @Override public void sendPacket(BasePacket p){}
    }
    private static class RecordingScene extends Scene{
        List<Player> players;List<BasePacket> packets;
        RecordingScene(){super(null,null);}
        @Override public int getId(){return 3;}
        @Override public List<Player> getPlayers(){return players;}
        @Override public Set<emu.grasscutter.scripts.data.SceneGroup> getLoadedGroups(){return Set.of();}
        @Override public void broadcastPacket(BasePacket p){packets.add(p);}
    }
    private static class RecordingSession extends GameSession{
        RecordingPlayer p;List<BasePacket> packets=new ArrayList<>();
        RecordingSession(){super(null);}
        @Override public Player getPlayer(){return p;}
        @Override public void send(BasePacket p){packets.add(p);}
    }
    private static <T>T allocate(Class<T> c)throws Exception{
        Field f=Unsafe.class.getDeclaredField("theUnsafe");f.setAccessible(true);
        return c.cast(((Unsafe)f.get(null)).allocateInstance(c));
    }
}
