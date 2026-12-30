package emu.grasscutter.game.fishing;

import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.Grasscutter;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.ItemData;
import emu.grasscutter.data.excels.GadgetData;
import emu.grasscutter.data.excels.fishing.FishData;
import emu.grasscutter.data.excels.fishing.FishBaitData;
import emu.grasscutter.data.excels.monster.MonsterData;
import emu.grasscutter.game.entity.EntityFish;
import emu.grasscutter.game.entity.EntityGadget;
import emu.grasscutter.game.entity.gadget.GadgetFishPool;
import emu.grasscutter.game.inventory.GameItem;
import emu.grasscutter.game.inventory.ItemType;
import emu.grasscutter.game.props.SceneType;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.systems.TestPlayers;
import emu.grasscutter.game.world.*;
import emu.grasscutter.net.packet.PacketOpcodes;
import emu.grasscutter.net.proto.FishBattleBeginRspOuterClass.FishBattleBeginRsp;
import emu.grasscutter.net.proto.FishBattleEndReqOuterClass.FishBattleEndReq;
import emu.grasscutter.net.proto.FishBattleEndRspOuterClass.FishBattleEndRsp;
import emu.grasscutter.net.proto.FishBattleResultOuterClass.FishBattleResult;
import emu.grasscutter.scripts.SceneScriptManager;
import emu.grasscutter.scripts.data.*;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.recv.HandlerFishBattleBeginReq;
import emu.grasscutter.server.packet.recv.HandlerFishBattleEndReq;
import emu.grasscutter.utils.JsonUtils;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

/** Synthetic selected-fish state followed by actual battle handlers, real inventory and catch ledger. */
@ExtendWith(ServerResourceFixture.class)
final class FishingLiveCatchAuthorityTest {
    static final int POOL=998961,GADGET=998962,BAIT=998963,REWARD=998964;
    FixturePlayer player;
    GameSession session;
    RecordingScene scene;
    EntityGadget pool;
    EntityFish fish;
    GameItem baitStock,rewardStock;
    ItemData priorBait,priorReward;GadgetData priorGadget;
    boolean oldMode;
    static ItemData material(int id){return JsonUtils.decode("{id:"+id+",itemType:'ITEM_MATERIAL',materialType:'MATERIAL_NONE',stackLimit:1000}",ItemData.class);}
    @BeforeEach void setup()throws Exception{
        oldMode=Grasscutter.getConfig().server.game.enableScriptInBigWorld;
        Grasscutter.getConfig().server.game.enableScriptInBigWorld=false;
        player=new FixturePlayer(TestPlayers.server());
        session=new GameSession(player.getServer()){@Override public Player getPlayer(){return player;}};
        var world=new World(player);player.setWorld(world);
        scene=new RecordingScene(world,998966);player.setScene(scene);
        priorBait=GameData.getItemDataMap().put(BAIT,material(BAIT));priorReward=GameData.getItemDataMap().put(REWARD,material(REWARD));
        priorGadget=GameData.getGadgetDataMap().put(GADGET,JsonUtils.decode("{id:"+GADGET+",type:'Gadget'}",GadgetData.class));
        baitStock=stock(BAIT,10);rewardStock=stock(REWARD,5);
        pool=new EntityGadget(scene,GADGET,new Position());var meta=new SceneGadget();meta.fishing_id=POOL;pool.setMetaGadget(meta);
        pool.setContent(new GadgetFishPool(pool));
        fish=new EntityFish(scene,pool,JsonUtils.decode("{id:998967,itemId:"+REWARD+"}",FishData.class),
                JsonUtils.decode("{id:998968,hpBase:1}",MonsterData.class),new Position()){@Override public void initAbilities(){}};
        scene.getEntities().put(pool.getId(),pool);scene.getEntities().put(fish.getId(),fish);
        var manager=player.getFishingManager();
        inject(manager,"pool",pool);inject(manager,"chosen",fish);
        inject(manager,"bait",JsonUtils.decode("{id:"+BAIT+"}",FishBaitData.class));
        inject(manager,"baitPosition",new Position());
        inject(manager,"phase",FishingManager.Phase.CHOSEN);
    }
    @AfterEach void cleanup(){
        Grasscutter.getConfig().server.game.enableScriptInBigWorld=oldMode;
        if(priorBait==null)GameData.getItemDataMap().remove(BAIT);else GameData.getItemDataMap().put(BAIT,priorBait);
        if(priorReward==null)GameData.getItemDataMap().remove(REWARD);else GameData.getItemDataMap().put(REWARD,priorReward);
        if(priorGadget==null)GameData.getGadgetDataMap().remove(GADGET);else GameData.getGadgetDataMap().put(GADGET,priorGadget);
    }
    static void inject(FishingManager target,String field,Object value)throws Exception{
        var f=FishingManager.class.getDeclaredField(field);f.setAccessible(true);f.set(target,value);
    }
    GameItem stock(int id,int count)throws Exception{
        var item=new GameItem(GameData.getItemDataMap().get(id),count){@Override public void save(){}};
        var guid=GameItem.class.getDeclaredField("guid");guid.setAccessible(true);guid.set(item,(long)id);
        player.getInventory().getItems().put(item.getGuid(),item);
        player.getInventory().getInventoryTab(ItemType.ITEM_MATERIAL).onAddItem(item);return item;
    }
    void begin()throws Exception{
        player.sent.clear();new HandlerFishBattleBeginReq().handle(session,new byte[0],new byte[0]);
        var rsp=FishBattleBeginRsp.parseFrom(player.sent.stream().filter(p->p.getOpcode()==PacketOpcodes.FishBattleBeginRsp).findFirst().orElseThrow().getData());
        assertEquals(0,rsp.getRetcode());assertEquals(9,baitStock.getCount());
        assertEquals(FishingManager.Phase.BATTLE,player.getFishingManager().getPhase());
    }
    FishBattleEndRsp end()throws Exception{
        player.sent.clear();
        new HandlerFishBattleEndReq().handle(session,new byte[0],FishBattleEndReq.newBuilder()
                .setBattleResult(FishBattleResult.FishBattleResult_FISH_BATTLE_RESULT_SUCC).build().toByteArray());
        return FishBattleEndRsp.parseFrom(player.sent.stream().filter(p->p.getOpcode()==PacketOpcodes.FishBattleEndRsp).findFirst().orElseThrow().getData());
    }
    void assertNoCatch(FishBattleEndRsp rsp){
        assertEquals(5,rewardStock.getCount());
        assertTrue(player.getFishPools().isEmpty());
        assertNotEquals(0,rsp.getRetcode());assertFalse(rsp.getIsGotReward());
        assertEquals(0,scene.scriptEvents);
    }
    @Test void removedPoolCannotChargeNewBattleBait()throws Exception{
        scene.getEntities().remove(pool.getId());
        player.sent.clear();new HandlerFishBattleBeginReq().handle(session,new byte[0],new byte[0]);
        var rsp=FishBattleBeginRsp.parseFrom(player.sent.stream().filter(p->p.getOpcode()==PacketOpcodes.FishBattleBeginRsp).findFirst().orElseThrow().getData());
        assertEquals(10,baitStock.getCount());assertNotEquals(0,rsp.getRetcode());
    }
    @Test void alreadyRemovedFishCannotBeCreditedByLateBattleResult()throws Exception{
        begin();scene.getEntities().remove(fish.getId());assertNoCatch(end());
    }
    @Test void removedPoolCannotCreditLeftoverFish()throws Exception{
        begin();scene.getEntities().remove(pool.getId());assertNoCatch(end());
    }
    @Test void changedSceneCannotCreditPriorSceneFish()throws Exception{
        begin();player.setScene(new RecordingScene(player.getWorld(),998969));assertNoCatch(end());
    }
    @Test void stillPresentSelectedBattleFishCanBeRewardedOnce()throws Exception{
        begin();var rsp=end();
        assertEquals(0,rsp.getRetcode());assertTrue(rsp.getIsGotReward());
        assertEquals(6,rewardStock.getCount());
        assertEquals(1,player.getFishPools().get(POOL).missing(emu.grasscutter.utils.Utils.getCurrentSeconds()));
        assertNull(scene.getEntityById(fish.getId()));
        assertEquals(1,scene.scriptEvents);
        assertNotEquals(0,end().getRetcode());assertEquals(6,rewardStock.getCount());
    }
    static final class FixturePlayer extends Player {
        final List<emu.grasscutter.net.packet.BasePacket> sent=new ArrayList<>();
        private final emu.grasscutter.game.player.TeamManager team;
        FixturePlayer(emu.grasscutter.server.game.GameServer server){
            setUid(998965);setSession(new GameSession(server));team=new emu.grasscutter.game.player.TeamManager(this);
        }
        @Override public emu.grasscutter.game.player.TeamManager getTeamManager(){return team;}
        @Override public void sendPacket(emu.grasscutter.net.packet.BasePacket packet){sent.add(packet);}
        @Override public void save(){}
    }
    static final class RecordingScene extends Scene{
        int scriptEvents;
        private SceneScriptManager scripts;
        RecordingScene(World world,int id){super(world,TestWorld.sceneData(id,SceneType.SCENE_WORLD));}
        @Override public SceneScriptManager getScriptManager(){
            if(scripts==null)scripts=new SceneScriptManager(this){
                @Override public Future<?> callEvent(ScriptArgs args){scriptEvents++;return CompletableFuture.completedFuture(null);}
                @Override public void removeMonstersInGroup(SceneGroup group){}
            };return scripts;
        }
    }
}
