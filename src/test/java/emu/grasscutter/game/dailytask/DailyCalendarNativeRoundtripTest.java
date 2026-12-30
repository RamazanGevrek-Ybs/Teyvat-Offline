package emu.grasscutter.game.dailytask;

import static org.junit.jupiter.api.Assertions.*;
import com.mongodb.client.MongoClients;
import dev.morphia.Morphia;
import dev.morphia.mapping.MapperOptions;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.database.*;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.*;
import emu.grasscutter.game.inventory.*;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.SceneType;
import emu.grasscutter.game.systems.TestPlayers;
import emu.grasscutter.game.world.*;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.proto.TakeDailyTaskScoreRewardReq._TakeDailyTaskScoreRewardReq;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.recv.HandlerTakeDailyTaskScoreRewardReq;
import emu.grasscutter.utils.JsonUtils;
import java.lang.reflect.Modifier;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import org.bson.Document;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.extension.ExtendWith;

/** Isolated Mongo7 synthetic ordinary daily fixture; no certified IDs and no real accounts. */
@ExtendWith(ServerResourceFixture.class)
@EnabledIfSystemProperty(named="qa.daily.phase",matches="write|read")
final class DailyCalendarNativeRoundtripTest {
    static final String URI="mongodb://127.0.0.1:29019/?serverSelectionTimeoutMS=3000";
    static final String DB="teyvat_qa_daily_calendar_fixture";
    static final int UID=998980,TASK=998991,GROUP=133001990,REWARD=998995,OTHER_REWARD=998996,PREVIEW=998997,BONUS=998998,ITEM=998999;
    List<Map> maps,old;
    P player;GameItem stock;
    @BeforeEach @SuppressWarnings({"rawtypes","unchecked"}) void setup()throws Exception{
        var cache=DailyTaskManager.class.getDeclaredField("GROUP_RESOURCE_SUPPORT_CACHE");cache.setAccessible(true);
        maps=List.of(GameData.getDailyTaskDataMap(),GameData.getDailyTaskLevelDataMap(),GameData.getDailyTaskRewardDataMap(),GameData.getRewardPreviewDataMap(),GameData.getItemDataMap(),(Map)cache.get(null));
        old=maps.stream().map(HashMap::new).map(x->(Map)x).toList();maps.forEach(Map::clear);
        player=new P();player.setUid(UID);player.setSession(new GameSession(TestPlayers.server()));
        GameData.getDailyTaskLevelDataMap().put(1,JsonUtils.decode("{ID:1,minPlayerLevel:12,maxPlayerLevel:60,scorePreviewRewardId:"+BONUS+"}",DailyTaskLevelData.class));
        for(int id:List.of(REWARD,OTHER_REWARD))GameData.getDailyTaskRewardDataMap().put(id,JsonUtils.decode("{ID:"+id+",dropVec:[{previewRewardId:"+PREVIEW+"}]}",DailyTaskRewardData.class));
        GameData.getItemDataMap().put(ITEM,JsonUtils.decode("{id:"+ITEM+",itemType:'ITEM_MATERIAL',materialType:'MATERIAL_NONE',stackLimit:1000}",ItemData.class));
        GameData.getRewardPreviewDataMap().put(PREVIEW,JsonUtils.decode("{id:"+PREVIEW+",previewItemsArray:[{id:"+ITEM+",count:2}]}",RewardPreviewData.class));
        GameData.getRewardPreviewDataMap().put(BONUS,JsonUtils.decode("{id:"+BONUS+",previewItemsArray:[{id:"+ITEM+",count:5}]}",RewardPreviewData.class));
        stock=new GameItem(GameData.getItemDataMap().get(ITEM),10){@Override public void save(){}};
        player.getInventory().getInventoryTab(ItemType.ITEM_MATERIAL).onAddItem(stock);
        for(int i=0;i<4;i++){
            int id=TASK+i,group=GROUP+i,mapping=i==3?OTHER_REWARD:REWARD;
            GameData.getDailyTaskDataMap().put(id,JsonUtils.decode("{id:"+id+",cityId:1,type:'DAILY_TASK_SCENE',finishType:'DAILY_FINISH_MONSTER_NUM',finishProgress:1,taskRewardId:"+mapping+",newGroupVec:["+group+"]}",DailyTaskData.class));
            maps.getLast().put(group,true);
        }
    }
    @AfterEach @SuppressWarnings({"rawtypes","unchecked"}) void cleanup(){for(int i=0;i<maps.size();i++){maps.get(i).clear();maps.get(i).putAll(old.get(i));}}
    void claim()throws Exception{
        var session=new GameSession(player.getServer()){@Override public Player getPlayer(){return player;}@Override public void send(BasePacket p){player.sendPacket(p);}};
        new HandlerTakeDailyTaskScoreRewardReq().handle(session,new byte[0],_TakeDailyTaskScoreRewardReq.newBuilder().build().toByteArray());
    }
    Scene scene(){
        var world=new World(player);player.setWorld(world);
        var scene=new Scene(world,TestWorld.sceneData(998990,SceneType.SCENE_WORLD));scene.getPlayers().add(player);player.setScene(scene);return scene;
    }
    @Test @SuppressWarnings("removal") void persistedPaidBoardSurvivesBackwardAndReturn()throws Exception{
        String phase=System.getProperty("qa.daily.phase");
        try(var client=MongoClients.create(URI)){
            var db=client.getDatabase(DB);assertEquals("7.0.50",db.runCommand(new Document("buildInfo",1)).getString("version"));
            var field=DatabaseManager.class.getDeclaredField("gameDatastore");field.setAccessible(true);var previous=field.get(null);
            var ds=Morphia.createDatastore(client,DB,MapperOptions.builder().storeEmpties(true).storeNulls(false).build());
            ds.getMapper().map(DailyTaskManager.class,DailyTask.class);
            field.set(null,ds);
            try{
                var collection=db.getCollection("dailytasks");
                if(phase.equals("write")){
                    assertEquals(0,collection.countDocuments());
                    var manager=DatabaseHelper.loadDailyTaskManager(player);player.manager=manager;
                    assertEquals(4,manager.ensureDailyTasksForToday());var sc=scene();
                    for(int i=0;i<4;i++)manager.onMonsterDeath(sc,GROUP+i,player.getPosition());
                    claim();assertEquals(23,stock.getCount());assertTrue(manager.isScoreRewardTaken());
                    // Simulate a persisted issued date later than current wall clock, never change OS clock.
                    int future=Integer.parseInt(LocalDate.parse(Integer.toString(manager.getLastGenerationDate()),DateTimeFormatter.BASIC_ISO_DATE).plusDays(1).format(DateTimeFormatter.BASIC_ISO_DATE));
                    var date=DailyTaskManager.class.getDeclaredField("lastGenerationDate");date.setAccessible(true);date.setInt(manager,future);manager.save();
                    assertEquals(1,collection.countDocuments());var doc=collection.find(new Document("ownerUid",UID)).first();assertNotNull(doc);
                    assertEquals(future,doc.getInteger("lastGenerationDate"));assertTrue(doc.getBoolean("scoreRewardTaken"));
                }else{
                    var original=collection.find(new Document("ownerUid",UID)).first();assertNotNull(original);
                    var loaded=DatabaseHelper.loadDailyTaskManager(player);player.manager=loaded;
                    assertTrue(loaded.isScoreRewardTaken());assertEquals(4,loaded.getFinishedCount());
                    int future=loaded.getLastGenerationDate();assertTrue(future>loaded.getCurrentDateKey());
                    assertEquals(0,loaded.ensureDailyTasksForToday());
                    loaded.onPlayerLogin();claim();assertEquals(10,stock.getCount());assertEquals(original,collection.find(new Document("ownerUid",UID)).first());
                    // Same reconstructed persisted fields, test-only date override represents clock returning.
                    var returned=new ReturnedDate(player,future);
                    for(var f:DailyTaskManager.class.getDeclaredFields())if(!Modifier.isStatic(f.getModifiers())){f.setAccessible(true);f.set(returned,f.get(loaded));}
                    player.manager=returned;
                    assertEquals(4,returned.ensureDailyTasksForToday());claim();assertEquals(10,stock.getCount());
                    assertEquals(4,returned.getFinishedCount());assertTrue(returned.isScoreRewardTaken());assertEquals(original,collection.find(new Document("ownerUid",UID)).first());
                }
            }finally{field.set(null,previous);}
        }
    }
    static final class P extends Player{
        DailyTaskManager manager;
        @Override public DailyTaskManager getDailyTaskManager(){return manager;}
        @Override public int getLevel(){return 12;}
        @Override public boolean isOnline(){return false;}
        @Override public void save(){}
        @Override public void sendPacket(BasePacket p){}
    }
    static final class ReturnedDate extends DailyTaskManager{
        final int day;
        ReturnedDate(Player p,int day){super(p);this.day=day;}
        @Override int getCurrentDateKey(){return day;}
        @Override public void save(){fail("returning to saved date must not rewrite issued board");}
    }
}
