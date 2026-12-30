package emu.grasscutter.game.home;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.Gson;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.*;
import emu.grasscutter.data.excels.scene.SceneData;
import emu.grasscutter.game.entity.GameEntity;
import emu.grasscutter.game.inventory.GameItem;
import emu.grasscutter.game.inventory.ItemType;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.systems.TestPlayers;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.proto.HomeBlockArrangementInfoOuterClass.HomeBlockArrangementInfo;
import emu.grasscutter.net.proto.HomeBlockFieldDataOuterClass.HomeBlockFieldData;
import emu.grasscutter.net.proto.HomeBlockSubFieldDataOuterClass.HomeBlockSubFieldData;
import emu.grasscutter.net.proto.HomePlantSeedReqOuterClass.HomePlantSeedReq;
import emu.grasscutter.net.proto.HomePlantSeedRspOuterClass.HomePlantSeedRsp;
import emu.grasscutter.net.proto.RetcodeOuterClass.Retcode;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.recv.HandlerHomePlantSeedReq;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(ServerResourceFixture.class)
final class HomeSowAdmissionTest {
    private static final Gson GSON = new Gson();
    private static final int SCENE=2001, FIELD=991897, SEED=991898, OTHER=991899,GATHER=991900;
    private final List<Runnable> restore = new ArrayList<>();
    private TestHome home;
    private TestOwner owner;
    private TestScene scene;
    private RecordingSession session;

    @BeforeEach
    void setup() {
        replace(GameData.getHomeWorldFarmFieldDataMap(),FIELD,GSON.fromJson("{\"fieldItemID\":"+FIELD+",\"fieldSlotNum\":4}",HomeWorldFarmFieldData.class));
        for(int seed: new int[]{SEED,OTHER}) {
            replace(GameData.getHomeWorldPlantDataMap(),seed,
                GSON.fromJson("{\"seedID\":"+seed+",\"fieldID\":"+FIELD+",\"sproutTime\":86400,\"time\":172800,\"configHomeGather\":[{\"homeGatherID\":"+GATHER+",\"weight\":1}]}",HomeWorldPlantData.class));
            replace(GameData.getItemDataMap(),seed,
                GSON.fromJson("{\"id\":"+seed+",\"itemType\":\"ITEM_MATERIAL\",\"materialType\":\"MATERIAL_GENERIC\",\"stackLimit\":100}",ItemData.class));
        }
        home=new TestHome();
        owner=new TestOwner(home);
        owner.setUid(991800);
        var world=new HomeWorld(TestPlayers.server(),owner);
        scene=new TestScene(world,GSON.fromJson("{\"id\":"+SCENE+",\"type\":\"SCENE_HOME_WORLD\"}",SceneData.class),layout(2));
        owner.setScene(scene);
        session=new RecordingSession(owner);
    }

    @AfterEach void cleanup() { restore.reversed().forEach(Runnable::run); }

    @Test
    void authoredCapacityCannotAuthorizeNonexistentPhysicalSlot() throws Exception {
        stock(SEED,2);
        assertEquals(Retcode.RET_HOME_PLANT_SUB_FIELD_NUM_NOT_ENOUGH_VALUE,sow(2,SEED));
        assertEquals(2,count(SEED));
        assertTrue(home.getCrops().isEmpty());
        assertEquals(0,home.saves);
    }

    @Test
    void repeatedCostIsQuotedBeforeAnySeedIsConsumed() throws Exception {
        stock(SEED,1);
        assertEquals(Retcode.RET_ITEM_COUNT_NOT_ENOUGH_VALUE,sow(0,SEED,SEED));
        assertEquals(1,count(SEED));
        assertTrue(home.getCrops().isEmpty());
        assertEquals(0,home.saves);
        stock(SEED,2);
        assertEquals(0,sow(0,SEED,SEED));
        assertEquals(0,count(SEED));
        assertEquals(2,home.getCrops().size());
    }

    @Test
    void missingSecondSpeciesDoesNotPlantFirst() throws Exception {
        stock(SEED,2);
        assertEquals(Retcode.RET_ITEM_COUNT_NOT_ENOUGH_VALUE,sow(0,SEED,OTHER));
        assertEquals(2,count(SEED));
        assertTrue(home.getCrops().isEmpty());
    }

    @Test
    void validMixedBatchPlantsBothExactPositionsAndChargesOnce() throws Exception {
        stock(SEED,2);stock(OTHER,1);
        assertEquals(0,sow(0,SEED,OTHER));
        assertEquals(1,count(SEED));
        assertEquals(0,count(OTHER));
        assertEquals(2,home.getCrops().size());
        assertEquals(List.of(0,1),home.getCrops().stream().map(c->c.getIndex()).toList());
        assertEquals(List.of(SEED,OTHER),home.getCrops().stream().map(c->c.getSeedId()).toList());
        assertEquals(1,home.saves);
        assertEquals(Retcode.RET_HOME_PLANT_FIELD_NOT_EMPTY_VALUE,sow(0,SEED));
        assertEquals(1,count(SEED));
    }

    @Test
    void invalidWholeGeometryRejectsWithoutPayment() throws Exception {
        stock(SEED,3);
        assertEquals(Retcode.RET_HOME_PLANT_SUB_FIELD_NUM_NOT_ENOUGH_VALUE,sow(-1,SEED));
        assertEquals(Retcode.RET_HOME_PLANT_FIELD_PARAM_ERROR_VALUE,sow(0));
        assertEquals(3,count(SEED));
        assertTrue(home.getCrops().isEmpty());
    }

    private int sow(int index,int... seeds) throws Exception {
        var req=HomePlantSeedReq.newBuilder().setFieldGuid(7).setIndex(index);
        for(int seed:seeds)req.addSeedIdList(seed);
        new HandlerHomePlantSeedReq().handle(session,null,req.build().toByteArray());
        return HomePlantSeedRsp.parseFrom(session.last.getData()).getRetcode();
    }
    private void stock(int id,int amount) {
        var item=new GameItem(GameData.getItemDataMap().get(id),amount);
        // Fixture ownerId=0: real material tab/removal and save call without database.
        owner.getInventory().getInventoryTab(ItemType.ITEM_MATERIAL).onAddItem(item);
    }
    private int count(int id) {return owner.getInventory().getItemCountById(id);}
    private static HomeSceneItem layout(int count) {
        var field=HomeBlockFieldData.newBuilder().setGuid(7).setFurnitureId(FIELD);
        for(int i=0;i<count;i++)field.addSubFieldList(HomeBlockSubFieldData.getDefaultInstance());
        var block=HomeBlockItem.of().blockId(1).build();
        block.update(HomeBlockArrangementInfo.newBuilder().setBlockId(1).addFieldList(field).build(),(Player)null);
        return HomeSceneItem.of().blockItems(Map.of(1,block)).build();
    }
    private <T> void replace(Map<Integer,T> map,int id,T value) {
        var old=map.put(id,value);
        restore.add(()->{if(old==null)map.remove(id);else map.put(id,old);});
    }
    private static final class TestHome extends GameHome {
        int saves;
        TestHome() {super(null,0,null,1,0,0,0,0,0,new ArrayList<>(),new ConcurrentHashMap<>(),new ConcurrentHashMap<>(),new HashSet<>(),0,new HashMap<>(),new HashSet<>(),null);}
        @Override public void save(){saves++;}
    }
    private static final class TestOwner extends Player {
        final TestHome home;
        TestOwner(TestHome home){this.home=home;}
        @Override public GameHome getHome(){return home;}
        @Override public void sendPacket(BasePacket packet){}
        @Override public void save(){}
    }
    private static final class RecordingSession extends GameSession {
        final Player owner; BasePacket last;
        RecordingSession(Player p){super(null);owner=p;}
        @Override public Player getPlayer(){return owner;}
        @Override public void send(BasePacket packet){last=packet;}
    }
    private static final class TestScene extends HomeScene {
        final HomeSceneItem layout;
        TestScene(HomeWorld world,SceneData data,HomeSceneItem layout){super(world,data);this.layout=layout;}
        @Override public HomeSceneItem getSceneItem(){return layout;}
        @Override public void broadcastPacket(BasePacket packet){}
        @Override public void addEntities(Collection<? extends GameEntity> entities){entities.forEach(e->getEntities().put(e.getId(),e));}
    }
}
