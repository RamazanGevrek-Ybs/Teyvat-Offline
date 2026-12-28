package emu.grasscutter.scripts;

import static emu.grasscutter.scripts.constants.EventType.EVENT_ENTER_REGION;
import static emu.grasscutter.scripts.constants.EventType.EVENT_LEAVE_REGION;
import static org.junit.jupiter.api.Assertions.*;

import emu.grasscutter.Grasscutter;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.game.entity.EntityRegion;
import emu.grasscutter.game.props.SceneType;
import emu.grasscutter.game.world.Position;
import emu.grasscutter.game.world.TestWorld;
import emu.grasscutter.game.world.TestWorld.TestPlayer;
import emu.grasscutter.game.world.TestWorld.TestScene;
import emu.grasscutter.scripts.data.*;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.HashMap;
import java.util.List;
import java.util.Set;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.lib.TwoArgFunction;

/** Region config IDs are local to a group; an event must not invoke another group's script. */
@ExtendWith(ServerResourceFixture.class)
final class RegionEventGroupIsolationTest {
    private static final int GROUP_A = 991746;
    private static final int GROUP_B = 991747;
    private static final int REGION = 101;
    private static boolean bigWorldScripts;
    private RecordingPlayer player;
    private TestScene scene;
    private final Map<Integer, AtomicInteger> counts = new HashMap<>();

    @BeforeAll
    static void loadScriptEngine() throws Exception {
        ScriptLoader.init();
        bigWorldScripts = Grasscutter.getConfig().server.game.enableScriptInBigWorld;
        Grasscutter.getConfig().server.game.enableScriptInBigWorld = false;
    }

    @AfterAll
    static void restoreConfig() {
        Grasscutter.getConfig().server.game.enableScriptInBigWorld = bigWorldScripts;
    }

    @BeforeEach
    void createScene() {
        player = new RecordingPlayer();
        var world = TestWorld.create(player);
        scene = new TestScene(world, 3, SceneType.SCENE_WORLD);
        scene.getPlayers().add(player);
    }

    @Test
    void enteringOneGroupDoesNotExecuteAnotherGroupsMatchingRegionTrigger() throws Exception {
        var a = group(GROUP_A);
        var b = group(GROUP_B);
        var manager = manager(trigger(a, EVENT_ENTER_REGION), trigger(b, EVENT_ENTER_REGION));
        var regionA = register(manager, a);
        var regionB = register(manager, b);

        manager.callEvent(event(regionB, EVENT_ENTER_REGION)).get(5, TimeUnit.SECONDS);
        assertEquals(0, count(a));
        assertEquals(1, count(b));
        assertEquals(List.of(GROUP_B), player.entered);

        manager.callEvent(event(regionA, EVENT_ENTER_REGION)).get(5, TimeUnit.SECONDS);
        assertEquals(1, count(a));
        assertEquals(1, count(b));
        assertEquals(List.of(GROUP_B, GROUP_A), player.entered);
    }

    @Test
    void leavingAnUnloadedRegionCannotNotifyAnotherGroupsRegion() throws Exception {
        var a = group(GROUP_A);
        var b = group(GROUP_B);
        var manager = manager(trigger(b, EVENT_LEAVE_REGION));
        register(manager, a);
        var removed = new EntityRegion(scene, meta(b)); // Event was queued before removal.

        manager.callEvent(event(removed, EVENT_LEAVE_REGION)).get(5, TimeUnit.SECONDS);
        assertEquals(1, count(b));
        assertTrue(player.left.isEmpty());
    }

    @Test
    void staleRegionEntityCannotNotifyReplacementWithSameGroupAndConfig() throws Exception {
        var a = group(GROUP_A);
        var manager = manager(trigger(a, EVENT_ENTER_REGION));
        var removed = new EntityRegion(scene, meta(a));
        var replacement = register(manager, a);
        assertNotEquals(removed.getId(), replacement.getId());

        manager.callEvent(event(removed, EVENT_ENTER_REGION)).get(5, TimeUnit.SECONDS);
        assertTrue(player.entered.isEmpty());

        manager.callEvent(event(replacement, EVENT_ENTER_REGION)).get(5, TimeUnit.SECONDS);
        assertEquals(List.of(GROUP_A), player.entered);
    }

    private SceneGroup group(int id) {
        var group = SceneGroup.of(id);
        var bindings = ScriptLoader.getEngine().createBindings();
        var counter = new AtomicInteger();
        counts.put(id, counter);
        // Explicit LuaJ closures capture a per-group counter, avoiding shared synthetic Lua globals
        // across the two test chunks. The real ScriptManager still calls the action as Lua.
        bindings.put("match", new TwoArgFunction() {
            @Override
            public LuaValue call(LuaValue context, LuaValue event) {
                return LuaValue.TRUE;
            }
        });
        bindings.put("act", new TwoArgFunction() {
            @Override
            public LuaValue call(LuaValue context, LuaValue event) {
                counter.incrementAndGet();
                return LuaValue.valueOf(0);
            }
        });
        group.setBindings(bindings);
        return group;
    }

    private int count(SceneGroup group) {
        return counts.get(group.id).get();
    }

    private static SceneTrigger trigger(SceneGroup group, int event) {
        var t = new SceneTrigger();
        t.currentGroup = group;
        t.setName((event == EVENT_ENTER_REGION ? "ENTER_REGION_" : "LEAVE_REGION_") + REGION);
        t.setEvent(event);
        t.setConfig_id(REGION);
        t.setCondition("match");
        t.setAction("act");
        t.setSource("");
        t.setTrigger_count(0);
        return t;
    }

    private SceneScriptManager manager(SceneTrigger... triggers) {
        var set = new HashSet<>(List.of(triggers));
        assertEquals(triggers.length, set.size());
        return new SceneScriptManager(scene) {
            @Override
            public Set<SceneTrigger> getTriggersByEvent(int eventId) {
                if (eventId == EVENT_ENTER_REGION || eventId == EVENT_LEAVE_REGION) return set;
                return Set.of();
            }
        };
    }

    private static SceneRegion meta(SceneGroup group) {
        var meta = new SceneRegion();
        meta.config_id = REGION;
        meta.group = group;
        meta.pos = new Position();
        return meta;
    }

    private EntityRegion register(SceneScriptManager manager, SceneGroup group) {
        var region = new EntityRegion(scene, meta(group));
        manager.registerRegion(region);
        return region;
    }

    private static ScriptArgs event(EntityRegion region, int type) {
        return new ScriptArgs(region.getGroupId(), type, region.getConfigId())
                .setSourceEntityId(region.getId())
                .setEventSource("1");
    }

    private static final class RecordingPlayer extends TestPlayer {
        final List<Integer> entered = new ArrayList<>();
        final List<Integer> left = new ArrayList<>();

        @Override
        public void onEnterRegion(SceneRegion region) {
            entered.add(region.getGroupId());
        }

        @Override
        public void onLeaveRegion(SceneRegion region) {
            left.add(region.getGroupId());
        }
    }
}
