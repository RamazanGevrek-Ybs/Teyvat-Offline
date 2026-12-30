package emu.grasscutter.game.world;

import static org.junit.jupiter.api.Assertions.*;

import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.GadgetData;
import emu.grasscutter.game.entity.EntityGadget;
import emu.grasscutter.game.props.SceneType;
import emu.grasscutter.game.systems.TestPlayers;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.proto.VisionTypeOuterClass.VisionType;
import emu.grasscutter.utils.JsonUtils;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(ServerResourceFixture.class)
final class WorldBossFlowerSweepTest {
    private static final int GROUP=991940, OTHER=991941, FLOWER=70210106, ORDINARY=991942;
    private final QuietScene scene=new QuietScene(new World(new TestPlayers.TestPlayer(TestPlayers.server(),0)));
    private GadgetData oldFlower,oldOrdinary;

    @BeforeEach
    void setup(){
        oldFlower=GameData.getGadgetDataMap().put(FLOWER,JsonUtils.decode("{id:"+FLOWER+",type:'Gadget'}",GadgetData.class));
        oldOrdinary=GameData.getGadgetDataMap().put(ORDINARY,JsonUtils.decode("{id:"+ORDINARY+",type:'Gadget'}",GadgetData.class));
        WorldBossClaimHelper.clearFlowerSuppress(GROUP);
    }

    @AfterEach
    void cleanup(){
        WorldBossClaimHelper.clearFlowerSuppress(GROUP);
        if(oldFlower==null)GameData.getGadgetDataMap().remove(FLOWER);else GameData.getGadgetDataMap().put(FLOWER,oldFlower);
        if(oldOrdinary==null)GameData.getGadgetDataMap().remove(ORDINARY);else GameData.getGadgetDataMap().put(ORDINARY,oldOrdinary);
    }

    @Test
    void newCombatKillInvalidatesPreviousClaimSweep() throws Exception {
        WorldBossClaimHelper.suppressFlower(GROUP,2500);
        schedule(1);schedule(2);schedule(3);
        scene.getScheduler().runTasks();
        // Exact invalidation already called by WorldBossSpawnHelper.onWorldBossKilled before
        // spawning a new flower. This fixture tests the downstream cleanup, not boss spawning.
        WorldBossClaimHelper.clearFlowerSuppress(GROUP);
        var newFlower=flower(GROUP,FLOWER);
        scene.getScheduler().runTasks();
        scene.getScheduler().runTasks();
        assertTrue(scene.isInScene(newFlower),"a fresh kill's legitimate flower was swept");
    }

    @Test
    void replacementSuppressionCannotAuthorizeAnOlderSweep() throws Exception {
        WorldBossClaimHelper.suppressFlower(GROUP,2500);
        schedule(1);
        WorldBossClaimHelper.clearFlowerSuppress(GROUP);
        WorldBossClaimHelper.suppressFlower(GROUP,2500);
        var newFlower=flower(GROUP,FLOWER);
        scene.getScheduler().runTasks();
        assertTrue(scene.isInScene(newFlower));
        schedule(1); // a new cleanup generation can still sweep its own residue.
        scene.getScheduler().runTasks();
        assertFalse(scene.isInScene(newFlower));
    }

    @Test
    void currentClaimSweepStillRemovesOnlyItsGroupFlowers() throws Exception {
        WorldBossClaimHelper.suppressFlower(GROUP,2500);
        var current=flower(GROUP,FLOWER);
        var other=flower(OTHER,FLOWER);
        var ordinary=flower(GROUP,ORDINARY);
        schedule(1);
        scene.getScheduler().runTasks();
        assertFalse(scene.isInScene(current));
        assertTrue(scene.isInScene(other));
        assertTrue(scene.isInScene(ordinary));
    }

    @Test
    void elapsedSuppressionWindowDoesNotCancelSameGenerationCleanup() throws Exception {
        WorldBossClaimHelper.suppressFlower(GROUP,1);
        var oldResidue=flower(GROUP,FLOWER);
        schedule(3);
        Thread.sleep(30);
        assertFalse(WorldBossClaimHelper.isFlowerSuppressed(GROUP));
        scene.getScheduler().runTasks();
        scene.getScheduler().runTasks();
        scene.getScheduler().runTasks();
        assertFalse(scene.isInScene(oldResidue));
    }

    private void schedule(int tick) throws Exception {
        var method=WorldBossClaimHelper.class.getDeclaredMethod("scheduleFlowerSweep",Scene.class,int.class,int.class);
        method.setAccessible(true);
        method.invoke(null,scene,GROUP,tick);
    }
    private EntityGadget flower(int group,int gadget){
        var e=new EntityGadget(scene,gadget,new Position());
        e.setGroupId(group);
        e.setConfigId(0); // avoids any world death ledger I/O.
        scene.getEntities().put(e.getId(),e);
        return e;
    }
    private static final class QuietScene extends TestWorld.TestScene {
        QuietScene(World world){super(world,991943,SceneType.SCENE_WORLD);}
        @Override public void broadcastPacket(BasePacket packet){}
        @Override public void removeEntity(emu.grasscutter.game.entity.GameEntity entity,VisionType vision){getEntities().remove(entity.getId());}
    }
}
