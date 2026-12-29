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

/** Synthetic metadata only. Never a native-certified quest ID or an account save. */
@ExtendWith(ServerResourceFixture.class)
class NaturalMondstadtCommissionTest {
    private static final Gson G = new Gson();
    private static final int TODAY=20261230, ITEM=990001, PREVIEW=990002, BONUS=990003;
    private static final int FIRST=990010, BASE_GROUP=133001900;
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
        for(int i=0;i<4;i++) row(FIRST+i,1,BASE_GROUP+i);
        for(int i=4;i<8;i++) row(FIRST+i,2,BASE_GROUP+i);
    }
    @AfterEach @SuppressWarnings({"rawtypes","unchecked"})
    void teardown(){
        Grasscutter.getConfig().databaseInfo.game.collection=oldDb;
        for(int i=0;i<maps.size();i++){maps.get(i).clear();maps.get(i).putAll(old.get(i));}
    }
    @SuppressWarnings("unchecked")
    private void row(int id,int city,int group){
        var row=G.fromJson("{id:"+id+",cityId:"+city+",type:DAILY_TASK_SCENE,finishType:DAILY_FINISH_MONSTER_NUM,finishProgress:1,taskRewardId:1,newGroupVec:["+group+"]}",DailyTaskData.class);
        GameData.getDailyTaskDataMap().put(id,row); maps.getLast().put(group,true);
    }
    private void certify(){m.cert=Set.of(FIRST,FIRST+1,FIRST+2,FIRST+3);}
    @Test void actualPermanentPolicyIsEnabled() {assertTrue(NaturalProfilePolicy.enabled());}
    @Test void emptyCertifiedPoolDoesNotIssueOrConsumeQuota(){
        assertEquals(0,m.ensureDailyTasksForToday());
        assertTrue(m.getDailyTasks().isEmpty());assertEquals(0,m.saves);assertEquals(0,m.getLastGenerationDate());
        assertFalse(m.hasCurrentBoard());
    }
    @Test void insufficientAndOtherCityNeverFallBack(){
        m.cert=Set.of(FIRST,FIRST+1,FIRST+2,FIRST+4);
        assertEquals(0,m.ensureDailyTasksForToday());assertEquals(0,m.saves);
        assertTrue(m.getDailyTasks().isEmpty());
    }
    @Test void rewardMissingDoesNotConsumeQuotaThenRetrySucceeds(){
        certify(); var saved=GameData.getRewardPreviewDataMap().remove(PREVIEW);
        assertEquals(0,m.ensureDailyTasksForToday());assertEquals(0,m.getLastGenerationDate());
        GameData.getRewardPreviewDataMap().put(PREVIEW,saved);
        assertEquals(4,m.ensureDailyTasksForToday());assertEquals(TODAY,m.getLastGenerationDate());
    }
    @Test void missingBonusPreventsBoardAndLeavesPriorQuotaAlone(){
        certify();assertEquals(4,m.ensureDailyTasksForToday());
        var copy=List.copyOf(m.getDailyTasks());
        m.date=TODAY+1;
        GameData.getRewardPreviewDataMap().remove(BONUS);
        assertEquals(0,m.resetDailyTasksForNewDay());
        assertEquals(TODAY,m.getLastGenerationDate());
        assertEquals(copy,m.getDailyTasks());
        assertFalse(m.hasCurrentBoard());
        assertEquals(1,m.saves);
    }
    @Test void belowRankDoesNotConsumeQuota(){
        certify(); p.rank=11;assertEquals(0,m.ensureDailyTasksForToday());
        assertEquals(0,m.getLastGenerationDate());assertTrue(m.getDailyTasks().isEmpty());
    }
    @Test void groupOverlapCannotCountOneKillForTwoTasks(){
        certify();row(FIRST+3,1,BASE_GROUP);
        assertEquals(0,m.ensureDailyTasksForToday());assertEquals(0,m.saves);
    }
    @Test void fourCertifiedOnlyAndNoAdminFinishOrReroll() {
        certify();assertEquals(4,m.ensureDailyTasksForToday());var copy=List.copyOf(m.getDailyTasks());
        assertEquals(Set.of(FIRST,FIRST+1,FIRST+2,FIRST+3),new HashSet<>(copy.stream().map(DailyTask::getTaskId).toList()));
        assertEquals(1,m.getCityId()); assertTrue(m.hasCurrentBoard());
        assertEquals(4,m.ensureDailyTasksForToday());assertEquals(copy,m.getDailyTasks());
        assertFalse(m.setCityIdAndReset(2));assertEquals(0,m.resetDailyTasks());
        assertFalse(m.finishDailyTask(FIRST));assertEquals(0,m.getFinishedCount());assertEquals(1,m.saves);
    }
    @Test void staleUncertifiedBoardNeverPublishedOrClaimed() throws Exception {
        certify();m.ensureDailyTasksForToday();m.cert=Set.of();
        assertFalse(m.hasCurrentBoard());
        assertEquals(4,m.getDailyTasks().size(),"persisted records retained");
        assertEquals(0,WorldOwnerDailyTaskNotify.parseFrom(new PacketWorldOwnerDailyTaskNotify(p).getData()).getTaskListCount());
        assertEquals(0,DailyTaskDataNotify.parseFrom(new PacketDailyTaskDataNotify(p).getData()).getScoreRewardId());
        assertFalse(m.claimScoreReward());assertEquals(0,m.ensureDailyTasksForToday());
    }
    @Test void naturalBoardProgressThroughActualDeathCallbackAndKatheryneHandler() throws Exception {
        certify();assertEquals(4,m.ensureDailyTasksForToday());
        var scene=allocate(RecordingScene.class);scene.players=List.of(p);
        scene.packets=new ArrayList<>();
        var session=new RecordingSession();session.p=p;
        var handler=new HandlerTakeDailyTaskScoreRewardReq();
        var req=_TakeDailyTaskScoreRewardReq.newBuilder().setIsClaimDailyAttendance(false).build().toByteArray();
        handler.handle(session,new byte[0],req);assertEquals(0,p.paid);
        m.onMonsterDeath(scene,BASE_GROUP,new Position(1000,0,0));assertEquals(0,m.getFinishedCount());
        m.onMonsterDeath(scene,999,new Position());assertEquals(0,m.getFinishedCount());
        for(int i=0;i<4;i++) {
            m.onMonsterDeath(scene,BASE_GROUP+i,new Position());
            assertEquals(i+1,m.getFinishedCount());
            m.onMonsterDeath(scene,BASE_GROUP+i,new Position());
            assertEquals(i+1,m.getFinishedCount());
        }
        assertEquals(8,p.paid);assertFalse(m.isScoreRewardTaken(),"do not auto-claim");
        handler.handle(session,new byte[0],req);assertEquals(13,p.paid);assertTrue(m.isScoreRewardTaken());
        handler.handle(session,new byte[0],req);assertEquals(13,p.paid);
        assertEquals(3,session.packets.size());
        var reload=G.fromJson(G.toJson(m),Manager.class);reload.setPlayer(p);p.manager=reload;
        reload.cert=Set.of(FIRST,FIRST+1,FIRST+2,FIRST+3);
        handler.handle(session,new byte[0],req);assertEquals(13,p.paid);
    }
    @Test void qaCanStillUseOtherCitiesAndAdminReroll() {
        Grasscutter.getConfig().databaseInfo.game.collection=oldDb;
        assertFalse(NaturalProfilePolicy.enabled());
        assertTrue(m.setCityIdAndReset(2));assertEquals(2,m.getActiveCityId());
        assertEquals(4,m.resetDailyTasks());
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
