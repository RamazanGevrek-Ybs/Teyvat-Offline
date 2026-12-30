package emu.grasscutter.game.home;

import emu.grasscutter.game.home.farm.HomeCrop;
import emu.grasscutter.game.entity.EntityGadget;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.Gson;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.*;
import emu.grasscutter.data.excels.scene.SceneData;
import emu.grasscutter.game.entity.GameEntity;
import emu.grasscutter.game.home.*;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.systems.TestPlayers;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.proto.GadgetInteractReqOuterClass.GadgetInteractReq;
import emu.grasscutter.net.proto.HomeBlockArrangementInfoOuterClass.HomeBlockArrangementInfo;
import emu.grasscutter.net.proto.HomeBlockFieldDataOuterClass.HomeBlockFieldData;
import emu.grasscutter.net.proto.HomeBlockSubFieldDataOuterClass.HomeBlockSubFieldData;
import emu.grasscutter.net.proto.VisionTypeOuterClass.VisionType;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(ServerResourceFixture.class)
final class HomeBundleHarvestTest {
    private static final Gson GSON = new Gson();
    private static final int SCENE=2001, FIELD=991890, SEED=991891, GATHER=991892,
            BUNDLE=991893, PICK=991894, BASE=991895;
    private final List<Runnable> restore = new ArrayList<>();
    private TestHome home;
    private HomeSceneItem layout;
    private TestScene scene;

    @BeforeEach
    void setup() {
        replace(GameData.getHomeWorldPlantDataMap(),SEED,
            GSON.fromJson("{\"seedID\":"+SEED+",\"fieldID\":"+FIELD+",\"sproutTime\":1,\"time\":2,\"configHomeGather\":[{\"homeGatherID\":"+GATHER+",\"weight\":1,\"bundleID\":"+BUNDLE+"}]}",HomeWorldPlantData.class));
        replace(GameData.getGatherBundleDataMap(), BUNDLE,
            GSON.fromJson("{\"id\":"+BUNDLE+",\"baseGadgetId\":"+BASE+",\"points\":[{\"pointType\":"+GATHER+",\"offsetX\":1},{\"pointType\":"+GATHER+",\"offsetX\":2}]}",GatherBundleData.class));
        replace(GameData.getGatherDataMap(),GATHER,
            GSON.fromJson("{\"pointType\":"+GATHER+",\"gadgetId\":"+PICK+",\"itemId\":202}",GatherData.class));
        replace(GameData.getGadgetDataMap(),PICK,
            GSON.fromJson("{\"id\":"+PICK+",\"type\":\"GatherObject\",\"jsonName\":\"FixtureCropGather\"}",GadgetData.class));
        replace(GameData.getGadgetDataMap(),BASE,
            GSON.fromJson("{\"id\":"+BASE+",\"type\":\"Gadget\",\"jsonName\":\"FixtureCropBase\"}",GadgetData.class));
        replace(GameData.getItemDataMap(),202,GSON.fromJson("{\"id\":202,\"itemType\":\"ITEM_VIRTUAL\"}",ItemData.class));
        var block=HomeBlockItem.of().blockId(1).build();
        block.update(HomeBlockArrangementInfo.newBuilder().setBlockId(1)
                .addFieldList(HomeBlockFieldData.newBuilder().setGuid(7).setFurnitureId(FIELD)
                        .addSubFieldList(HomeBlockSubFieldData.getDefaultInstance())).build(),(Player)null);
        layout=HomeSceneItem.of().blockItems(Map.of(1,block)).build();
        home=new TestHome();
        home.getCrops().add(new HomeCrop(SCENE,7,0,SEED,GATHER,1));
        scene=scene(home);
    }

    @AfterEach void cleanup() { restore.reversed().forEach(Runnable::run); }

    @Test
    void partialBundleDoesNotRespawnAfterEditingAndPersistsAfterEachPick() {
        scene.getFarm().tick();
        assertEquals(2,picks(scene).size());
        var first=picks(scene).getFirst();
        pick(scene,first);
        assertEquals(1,((TestOwner)scene.getHost()).mora);
        assertEquals(1,picks(scene).size());
        assertEquals(1,home.getCrops().size());
        scene.getFarm().onEditMode(true);
        scene.getFarm().onEditMode(false);
        assertEquals(1,picks(scene).size());
        assertEquals(2,picks(scene).getFirst().getPosition().getX(),0.001);
        assertEquals(1,home.saves);
        pick(scene,picks(scene).getFirst());
        assertTrue(home.getCrops().isEmpty());
        assertEquals(2,home.saves);
        assertEquals(2,((TestOwner)scene.getHost()).mora);
    }

    @Test
    void partialBundleSurvivesSerializedCropAndFreshScene() {
        scene.getFarm().tick();
        pick(scene,picks(scene).getFirst());
        String serialized=GSON.toJson(home.getCrops().getFirst());
        var reloaded=new TestHome();
        reloaded.getCrops().add(GSON.fromJson(serialized,HomeCrop.class));
        var next=scene(reloaded);
        next.getFarm().tick();
        assertEquals(1,picks(next).size());
        assertEquals(2,picks(next).getFirst().getPosition().getX(),0.001);
        pick(next,picks(next).getFirst());
        assertTrue(reloaded.getCrops().isEmpty());
    }

    @Test
    void ordinarySingleCropStillDisappearsOnPick() {
        GameData.getGatherBundleDataMap().remove(BUNDLE);
        scene.getFarm().tick();
        assertEquals(1,picks(scene).size());
        pick(scene,picks(scene).getFirst());
        assertTrue(home.getCrops().isEmpty());
        assertEquals(1,home.saves);
    }

    @Test
    void duplicateStaleDeathCannotConsumeFreshlyShownPoint() {
        scene.getFarm().tick();
        var stale=picks(scene).getFirst();
        pick(scene,stale);
        stale.onDeath(0);
        assertEquals(1,picks(scene).size());
        // This control checks that a duplicate callback never removes another living point.
        assertEquals(1,((TestOwner)scene.getHost()).mora);
        assertEquals(1,home.getCrops().size());
    }

    private TestScene scene(TestHome h) {
        var p=new TestOwner(h);
        var world=new HomeWorld(TestPlayers.server(),p);
        return new TestScene(world,GSON.fromJson("{\"id\":"+SCENE+",\"type\":\"SCENE_HOME_WORLD\"}",SceneData.class),layout);
    }
    private static void pick(TestScene scene, GameEntity entity) {
        ((EntityGadget)entity).onInteract(scene.getHost(),GadgetInteractReq.getDefaultInstance());
    }

    private static final class TestOwner extends Player {
        final TestHome home;
        int mora;
        TestOwner(TestHome home) {this.home=home;}
        @Override public GameHome getHome() {return home;}
        @Override public int getMora() {return mora;}
        @Override public boolean setMora(int value) {mora=value;return true;}
        @Override public void save() {}
        @Override public void sendPacket(BasePacket packet) {}
        @Override public void onGadgetInteracted(int gadget) {}
    }

    private static List<GameEntity> picks(TestScene scene) {
        return scene.getEntities().values().stream().filter(e->e instanceof EntityGadget gadget&&gadget.getGadgetId()==PICK&&!e.isDead()).sorted(Comparator.comparingDouble(e->e.getPosition().getX())).toList();
    }
    private <T> void replace(Map<Integer,T> map,int id,T value) {
        var old=map.put(id,value);
        restore.add(()->{if(old==null)map.remove(id);else map.put(id,old);});
    }
    private static final class TestHome extends GameHome {
        int saves;
        TestHome() { super(null,0,null,1,0,0,0,0,0,new ArrayList<>(),new ConcurrentHashMap<>(),new ConcurrentHashMap<>(),new HashSet<>(),0,new HashMap<>(),new HashSet<>(),null); }
        @Override public void save() { saves++; }
    }
    private static final class TestScene extends HomeScene {
        private final HomeSceneItem layout;
        TestScene(HomeWorld world, SceneData sceneData,HomeSceneItem layout) {super(world,sceneData);this.layout=layout;}
        @Override public HomeSceneItem getSceneItem() {return layout;}
        @Override public void broadcastPacket(BasePacket packet) {}
        @Override public void addEntities(Collection<? extends GameEntity> entities) { entities.forEach(e->getEntities().put(e.getId(),e));}
        @Override public void removeEntities(List<GameEntity> entities,VisionType vision) {entities.forEach(e->getEntities().remove(e.getId()));}
    }
}
