package emu.grasscutter.game.dailytask;

import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.*;
import emu.grasscutter.game.inventory.*;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.SceneType;
import emu.grasscutter.game.systems.TestPlayers;
import emu.grasscutter.game.world.*;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.packet.PacketOpcodes;
import emu.grasscutter.net.proto.TakeDailyTaskScoreRewardReq._TakeDailyTaskScoreRewardReq;
import emu.grasscutter.net.proto.TakeDailyTaskScoreRewardRsp._TakeDailyTaskScoreRewardRsp;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.recv.HandlerTakeDailyTaskScoreRewardReq;
import emu.grasscutter.utils.JsonUtils;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

/** Actual level/reward mapping, generation, nearby death and Katheryne packet. */
@ExtendWith(ServerResourceFixture.class)
final class DailyTaskRewardMappingAuthorityTest {
    static final int DAY=20261229, TASK=998991, GROUP=133001990, REWARD=998995, OTHER_REWARD=998996,
            PREVIEW=998997, BONUS=998998, ITEM=998999;
    List<Map> maps,old;
    P player;M manager;GameItem stock;
    @BeforeEach @SuppressWarnings({"rawtypes","unchecked"}) void setup()throws Exception{
        var cache=DailyTaskManager.class.getDeclaredField("GROUP_RESOURCE_SUPPORT_CACHE");cache.setAccessible(true);
        maps=List.of(GameData.getDailyTaskDataMap(),GameData.getDailyTaskLevelDataMap(),GameData.getDailyTaskRewardDataMap(),
                GameData.getRewardPreviewDataMap(),GameData.getItemDataMap(),(Map)cache.get(null));
        old=maps.stream().map(HashMap::new).map(x->(Map)x).toList();maps.forEach(Map::clear);
        player=new P();player.setSession(new GameSession(TestPlayers.server()));
        manager=new M(player);player.manager=manager;
        GameData.getDailyTaskLevelDataMap().put(1,JsonUtils.decode("{ID:1,minPlayerLevel:12,maxPlayerLevel:60,scorePreviewRewardId:"+BONUS+"}",DailyTaskLevelData.class));
        putMapping(REWARD);putMapping(OTHER_REWARD);
        GameData.getItemDataMap().put(ITEM,JsonUtils.decode("{id:"+ITEM+",itemType:'ITEM_MATERIAL',materialType:'MATERIAL_NONE',stackLimit:1000}",ItemData.class));
        GameData.getRewardPreviewDataMap().put(PREVIEW,JsonUtils.decode("{id:"+PREVIEW+",previewItemsArray:[{id:"+ITEM+",count:2}]}",RewardPreviewData.class));
        GameData.getRewardPreviewDataMap().put(BONUS,JsonUtils.decode("{id:"+BONUS+",previewItemsArray:[{id:"+ITEM+",count:5}]}",RewardPreviewData.class));
        stock=new GameItem(GameData.getItemDataMap().get(ITEM),10){@Override public void save(){}};
        player.getInventory().getInventoryTab(ItemType.ITEM_MATERIAL).onAddItem(stock);
        for(int i=0;i<4;i++){
            int id=TASK+i,group=GROUP+i, mapping=i==3?OTHER_REWARD:REWARD;
            GameData.getDailyTaskDataMap().put(id,JsonUtils.decode("{id:"+id+",cityId:1,type:'DAILY_TASK_SCENE',finishType:'DAILY_FINISH_MONSTER_NUM',finishProgress:1,taskRewardId:"+mapping+",newGroupVec:["+group+"]}",DailyTaskData.class));
            maps.getLast().put(group,true);
        }
    }
    @AfterEach @SuppressWarnings({"rawtypes","unchecked"}) void cleanup(){for(int i=0;i<maps.size();i++){maps.get(i).clear();maps.get(i).putAll(old.get(i));}}
    void putMapping(int id){GameData.getDailyTaskRewardDataMap().put(id,JsonUtils.decode("{ID:"+id+",dropVec:[{previewRewardId:"+PREVIEW+"}]}",DailyTaskRewardData.class));}
    void setManager(String name,Object value)throws Exception{var field=DailyTaskManager.class.getDeclaredField(name);field.setAccessible(true);field.set(manager,value);}
    @Test void entireMissingMappingCannotConsumeDayAndRecoveryPaysOrdinaryRewards()throws Exception{
        GameData.getDailyTaskRewardDataMap().clear();
        assertEquals(0,manager.getRewardId(REWARD));
        assertEquals(0,manager.ensureDailyTasksForToday());
        assertEquals(0,manager.getLastGenerationDate());assertEquals(0,manager.saves);
        assertTrue(manager.getDailyTasks().isEmpty());
        putMapping(REWARD);putMapping(OTHER_REWARD);
        assertEquals(4,manager.ensureDailyTasksForToday());
        assertEquals(DAY,manager.getLastGenerationDate());assertEquals(1,manager.saves);
        for(var task:manager.getDailyTasks())assertEquals(PREVIEW,task.getRewardId());
        var world=new World(player);player.setWorld(world);
        var scene=new Scene(world,TestWorld.sceneData(998990,SceneType.SCENE_WORLD));scene.getPlayers().add(player);
        player.setScene(scene);
        for(int i=0;i<4;i++)manager.onMonsterDeath(scene,GROUP+i,player.getPosition());
        assertEquals(4,manager.getFinishedCount());assertEquals(18,stock.getCount());
        assertFalse(manager.isScoreRewardTaken());assertTrue(manager.getPendingTaskRewards().isEmpty());
        var session=new GameSession(player.getServer()){
            @Override public Player getPlayer(){return player;}
            @Override public void send(BasePacket packet){player.sendPacket(packet);}
        };
        var req=_TakeDailyTaskScoreRewardReq.newBuilder().build().toByteArray();
        var handler=new HandlerTakeDailyTaskScoreRewardReq();
        handler.handle(session,new byte[0],req);
        assertEquals(23,stock.getCount());assertTrue(manager.isScoreRewardTaken());
        handler.handle(session,new byte[0],req);
        assertEquals(23,stock.getCount());
    }
    @Test void oneMissingMappingKeepsPriorBoardDateAndClaimFlag()throws Exception{
        assertEquals(4,manager.ensureDailyTasksForToday());var before=List.copyOf(manager.getDailyTasks());
        setManager("scoreRewardTaken",true);setManager("claimedScoreRewardId",BONUS);
        manager.day=20261230;GameData.getDailyTaskRewardDataMap().remove(OTHER_REWARD);
        assertEquals(0,manager.ensureDailyTasksForToday());
        assertEquals(DAY,manager.getLastGenerationDate());assertTrue(manager.isScoreRewardTaken());
        assertEquals(1,manager.saves);assertEquals(before,manager.getDailyTasks());assertSame(before.getFirst(),manager.getDailyTasks().getFirst());
        putMapping(OTHER_REWARD);assertEquals(4,manager.ensureDailyTasksForToday());
        assertEquals(20261230,manager.getLastGenerationDate());assertFalse(manager.isScoreRewardTaken());assertEquals(2,manager.saves);
    }
    @Test void nullDropRowIsUnavailableRatherThanThrowingAndCanBeRetried(){
        GameData.getDailyTaskRewardDataMap().put(OTHER_REWARD,JsonUtils.decode("{ID:"+OTHER_REWARD+",dropVec:[null]}",DailyTaskRewardData.class));
        assertEquals(0,manager.getRewardId(OTHER_REWARD));assertEquals(0,manager.ensureDailyTasksForToday());
        assertEquals(0,manager.saves);assertEquals(0,manager.getLastGenerationDate());
        putMapping(OTHER_REWARD);assertEquals(4,manager.ensureDailyTasksForToday());
    }
    @Test void positiveMappedRewardIdCanRemainPendingWhenPreviewResourceUnavailable(){
        GameData.getRewardPreviewDataMap().remove(PREVIEW);
        assertEquals(4,manager.ensureDailyTasksForToday());
        for(var task:manager.getDailyTasks())assertEquals(PREVIEW,task.getRewardId());
        var world=new World(player);player.setWorld(world);
        var scene=new Scene(world,TestWorld.sceneData(998990,SceneType.SCENE_WORLD));scene.getPlayers().add(player);player.setScene(scene);
        manager.onMonsterDeath(scene,GROUP,player.getPosition());
        assertEquals(List.of(PREVIEW),manager.getPendingTaskRewards());assertEquals(10,stock.getCount());
        GameData.getRewardPreviewDataMap().put(PREVIEW,JsonUtils.decode("{id:"+PREVIEW+",previewItemsArray:[{id:"+ITEM+",count:2}]}",RewardPreviewData.class));
        manager.onPlayerLogin();assertEquals(12,stock.getCount());assertTrue(manager.getPendingTaskRewards().isEmpty());
        manager.onPlayerLogin();assertEquals(12,stock.getCount());
    }
    @Test void backwardDateCannotReopenPaidBoardAndBonus()throws Exception{
        assertEquals(4,manager.ensureDailyTasksForToday());
        var world=new World(player);player.setWorld(world);
        var scene=new Scene(world,TestWorld.sceneData(998990,SceneType.SCENE_WORLD));scene.getPlayers().add(player);
        player.setScene(scene);
        for(int i=0;i<4;i++)manager.onMonsterDeath(scene,GROUP+i,player.getPosition());
        var session=new GameSession(player.getServer()){
            @Override public Player getPlayer(){return player;}
            @Override public void send(BasePacket packet){player.sendPacket(packet);}
        };
        var req=_TakeDailyTaskScoreRewardReq.newBuilder().build().toByteArray();
        var handler=new HandlerTakeDailyTaskScoreRewardReq();
        handler.handle(session,new byte[0],req);
        assertEquals(23,stock.getCount());assertTrue(manager.isScoreRewardTaken());
        var before=List.copyOf(manager.getDailyTasks());int saves=manager.saves;
        manager.day=20261228;
        int rollback=manager.resetDailyTasksForNewDay();
        manager.onPlayerLogin();
        int savedDate=manager.getLastGenerationDate(),rollbackSaves=manager.saves;
        var rollbackBoard=List.copyOf(manager.getDailyTasks());
        boolean paid=manager.isScoreRewardTaken(),published=manager.hasCurrentBoard();
        for(int i=0;i<4;i++)manager.onMonsterDeath(scene,GROUP+i,player.getPosition());
        handler.handle(session,new byte[0],req);
        int rollbackStock=stock.getCount();
        manager.day=DAY;
        assertEquals(4,manager.ensureDailyTasksForToday());
        for(int i=0;i<4;i++)manager.onMonsterDeath(scene,GROUP+i,player.getPosition());
        handler.handle(session,new byte[0],req);
        assertEquals(23,stock.getCount());assertEquals(23,rollbackStock);
        assertEquals(0,rollback);assertEquals(DAY,savedDate);assertEquals(before,rollbackBoard);
        assertTrue(paid);assertEquals(saves,rollbackSaves);assertFalse(published);assertEquals(before,manager.getDailyTasks());
        manager.day=20261230;
        assertEquals(4,manager.resetDailyTasksForNewDay());assertFalse(manager.isScoreRewardTaken());assertEquals(20261230,manager.getLastGenerationDate());
    }
    @Test void rollbackCannotPublishOrReplaceUncertifiedPermanentBoard(){
        assertEquals(4,manager.ensureDailyTasksForToday());var board=List.copyOf(manager.getDailyTasks());
        var cfg=emu.grasscutter.Grasscutter.getConfig();String db=cfg.databaseInfo.game.collection;
        try{
            cfg.databaseInfo.game.collection=emu.grasscutter.config.NaturalProfilePolicy.DB;
            manager.day=20261228;
            assertEquals(0,manager.ensureDailyTasksForToday());assertEquals(DAY,manager.getLastGenerationDate());assertEquals(board,manager.getDailyTasks());
            assertTrue(manager.getActiveGroupIds().isEmpty());assertFalse(manager.hasPublishableBoard());
        }finally{cfg.databaseInfo.game.collection=db;}
    }
    static final class P extends Player{
        M manager;final List<BasePacket> packets=new ArrayList<>();
        @Override public DailyTaskManager getDailyTaskManager(){return manager;}
        @Override public int getLevel(){return 12;}
        @Override public boolean isOnline(){return false;}
        @Override public void save(){}
        @Override public void sendPacket(BasePacket p){packets.add(p);}
    }
    static final class M extends DailyTaskManager{
        int day=DAY,saves;
        M(Player player){super(player);}
        @Override int getCurrentDateKey(){return day;}
        @Override public void save(){saves++;}
        @Override public void syncAll(){}
    }
}
