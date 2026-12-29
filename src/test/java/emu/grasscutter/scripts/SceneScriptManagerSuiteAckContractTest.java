package emu.grasscutter.scripts;

import static org.junit.jupiter.api.Assertions.*;

import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.game.world.Scene;
import emu.grasscutter.game.world.SceneGroupInstance;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.proto.GroupSuiteNotifyOuterClass.GroupSuiteNotify;
import emu.grasscutter.scripts.data.SceneGroup;
import emu.grasscutter.scripts.data.SceneSuite;
import java.lang.reflect.Field;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import sun.misc.Unsafe;

/**
 * Real SceneScriptManager.refreshGroupSuite acknowledgement boundary with a controlled
 * lower-level refresh return value. Synthetic group metadata only; no live scenes/resources.
 * The invalid-positive test intentionally fails on the old implementation.
 */
@ExtendWith(ServerResourceFixture.class)
final class SceneScriptManagerSuiteAckContractTest {
    private static final int GROUP = 901;

    static final class RecordingScene extends Scene {
        int broadcasts;
        BasePacket last;
        private RecordingScene() { super(null, null); } // allocated without real scene
        @Override public int getId() { return 3; }
        @Override public void broadcastPacket(BasePacket packet) { broadcasts++; last=packet; }
    }

    static final class ControlledManager extends SceneScriptManager {
        SceneGroupInstance instance;
        int result;
        int requested;
        int calls;
        private ControlledManager() { super(null); } // allocated without script loader
        @Override public SceneGroupInstance getGroupInstanceById(int id) {
            return id == GROUP ? instance : null;
        }
        @Override public int refreshGroup(SceneGroupInstance current, int suite, boolean excludePrev) {
            calls++;
            requested=suite;
            return result;
        }
    }

    private record Fixture(RecordingScene scene, ControlledManager manager) {}

    @SuppressWarnings("unchecked")
    private static <T> T allocate(Class<T> type) throws ReflectiveOperationException {
        Field f=Unsafe.class.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        return (T)((Unsafe)f.get(null)).allocateInstance(type);
    }

    private static Fixture fixture(int numberOfSuites, int applied) throws Exception {
        var scene=allocate(RecordingScene.class);
        var manager=allocate(ControlledManager.class);
        var field=SceneScriptManager.class.getDeclaredField("scene");
        field.setAccessible(true);
        field.set(manager,scene);
        var group=SceneGroup.of(GROUP);
        group.suites=java.util.stream.IntStream.range(0,numberOfSuites)
                .mapToObj(i -> new SceneSuite()).toList();
        var instance=allocate(SceneGroupInstance.class);
        instance.setLuaGroup(group);
        instance.setActiveSuiteId(1);
        manager.instance=instance;
        manager.result=applied;
        return new Fixture(scene,manager);
    }

    private static int publishedSuite(RecordingScene scene) throws Exception {
        return GroupSuiteNotify.parseFrom(scene.last.getData()).getGroupMapMap().get(GROUP);
    }

    @Test void invalidPositiveSuiteMustNotAcknowledgeOrBroadcastZero() throws Exception {
        var f=fixture(1,0); // requested suite 2 remains absent after lower-level reload attempt
        assertFalse(f.manager.refreshGroupSuite(GROUP,2));
        assertEquals(1,f.manager.calls);
        assertEquals(2,f.manager.requested);
        assertEquals(0,f.scene.broadcasts);
    }

    @Test void existingDelayedPositiveSuiteKeepsAcknowledgementSemantics() throws Exception {
        var f=fixture(2,0); // legitimate suite exists; lower-level may deliberately defer
        f.manager.instance.setTargetSuiteId(2);
        assertTrue(f.manager.refreshGroupSuite(GROUP,2));
        assertEquals(1,f.scene.broadcasts);
        assertEquals(0,publishedSuite(f.scene));
    }

    @Test void resetZeroPublishesResolvedInitialSuite() throws Exception {
        var f=fixture(2,1);
        assertTrue(f.manager.refreshGroupSuite(GROUP,0));
        assertEquals(0,f.manager.requested);
        assertEquals(1,publishedSuite(f.scene));
    }

    @Test void successfulPositiveSuitePublishesAppliedSuite() throws Exception {
        var f=fixture(2,2);
        assertTrue(f.manager.refreshGroupSuite(GROUP,2));
        assertEquals(1,f.scene.broadcasts);
        assertEquals(2,publishedSuite(f.scene));
    }
}
