package emu.grasscutter.scripts;

import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.Grasscutter;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.binout.config.ConfigGlobalCombat;
import emu.grasscutter.game.entity.GameEntity;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.SceneType;
import emu.grasscutter.game.world.Scene;
import emu.grasscutter.game.world.SceneGroupInstance;
import emu.grasscutter.game.world.TestWorld;
import emu.grasscutter.scripts.data.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

/** Real suite state machine; no resources, native client, quest completion, or DB.
 * Entity/trigger operations are counted boundary doubles on deliberately empty synthetic suites.
 */
@ExtendWith(ServerResourceFixture.class)
final class PendingSuiteRepeatStateTest {
    private boolean oldEnable;
    private ConfigGlobalCombat oldCombat;
    @BeforeEach void setUp() {
        oldEnable=Grasscutter.getConfig().server.game.enableScriptInBigWorld;
        oldCombat=GameData.getConfigGlobalCombat();
        Grasscutter.getConfig().server.game.enableScriptInBigWorld=false;
    }
    @AfterEach void reset() {
        Grasscutter.getConfig().server.game.enableScriptInBigWorld=oldEnable;
        GameData.setConfigGlobalCombat(oldCombat);
    }
    private static final class Scripts extends SceneScriptManager {
        int removed, added, events;
        Scripts(Scene scene) { super(scene); }
        @Override public void removeGroupSuite(SceneGroup group, SceneSuite suite) {
            assertTrue(suite.sceneMonsters.isEmpty());
            removed++;
        }
        @Override public void addGroupSuite(SceneGroupInstance instance, SceneSuite suite, List<GameEntity> entities) {
            assertTrue(suite.sceneMonsters.isEmpty());
            added++;
        }
        @Override public Future<?> callEvent(ScriptArgs args) {
            events++;
            return CompletableFuture.completedFuture(null);
        }
    }
    private record F(Scripts scripts, SceneGroupInstance instance) {
        int refresh(int dest){return scripts.refreshGroup(instance,dest,false);}
        void state(int active,int target,int calls) {
            assertEquals(active,instance.getActiveSuiteId());
            assertEquals(target,instance.getTargetSuiteId());
            assertEquals(calls,scripts.removed);
            assertEquals(calls,scripts.added);
            assertEquals(calls,scripts.events);
        }
    }
    private F fixture(int active) {
        var owner=new Player();
        var world=TestWorld.create(owner);
        var scene=new TestWorld.TestScene(world,3,SceneType.SCENE_WORLD);
        var group=new SceneGroup();
        group.id=990442;
        group.variables=List.of();
        var a=new SceneSuite(); a.ban_refresh=true;
        var b=new SceneSuite();
        var c=new SceneSuite();
        var d=new SceneSuite(); d.ban_refresh=true;
        group.suites=List.of(a,b,c,d);
        var instance=new SceneGroupInstance(group,owner);
        instance.setActiveSuiteId(active);
        return new F(new Scripts(scene),instance);
    }
    @Test void firstRequestDefersAndIdenticalRepeatReleasesDestination() {
        var f=fixture(1);
        assertEquals(0,f.refresh(2)); f.state(1,2,0);
        assertEquals(2,f.refresh(2)); f.state(2,0,1);
    }
    @Test void changedDestinationWaitsForItsOwnRepeat() {
        var f=fixture(1);
        assertEquals(0,f.refresh(2)); f.state(1,2,0);
        assertEquals(0,f.refresh(3)); f.state(1,3,0);
        assertEquals(3,f.refresh(3)); f.state(3,0,1);
    }
    @Test void ordinaryUnbannedSuiteTransitionIsImmediate() {
        var f=fixture(2);
        assertEquals(3,f.refresh(3)); f.state(3,0,1);
    }
    @Test void bothBannedTransitionIsNotAccidentallyDeferred() {
        var f=fixture(1);
        assertEquals(4,f.refresh(4)); f.state(4,0,1);
    }
    @Test void switchingToBannedDestinationReleasesOldPendingRequestImmediately() {
        var f=fixture(1);
        assertEquals(0,f.refresh(2)); f.state(1,2,0);
        assertEquals(4,f.refresh(4)); f.state(4,0,1);
    }
}
