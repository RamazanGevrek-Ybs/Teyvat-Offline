package emu.grasscutter.scripts;

import static org.junit.jupiter.api.Assertions.*;

import emu.grasscutter.Grasscutter;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.game.entity.GameEntity;
import emu.grasscutter.game.props.SceneType;
import emu.grasscutter.game.world.*;
import emu.grasscutter.scripts.data.*;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Collectors;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.luaj.vm2.*;

/** Flow groups keep their suites in suite_disk; before, they loaded without any content. */
@ExtendWith(ServerResourceFixture.class)
class FlowGroupTest {
    private boolean scriptsEnabled;
    private SceneGroup group;
    private SceneGroupInstance instance;
    private TestWorld world;
    private final List<SceneSuite> added = new ArrayList<>();
    private final List<SceneSuite> removed = new ArrayList<>();
    private boolean live = true;

    private static LuaTable entity(int configId, int state) {
        var entry = new LuaTable();
        entry.set("config_id", configId);
        entry.set("state", state);
        return entry;
    }

    private static LuaTable list(LuaValue... values) {
        return LuaValue.listOf(values);
    }

    private static LuaTable suite(LuaTable gadgets, int solved, String... triggers) {
        var variable = new LuaTable();
        variable.set("name", "solved");
        variable.set("value", solved);
        variable.set("no_refresh", LuaValue.TRUE);
        var names = new LuaTable();
        for (var trigger : triggers) names.set(names.length() + 1, trigger);
        var suite = new LuaTable();
        suite.set("gadgets", gadgets);
        suite.set("monsters", new LuaTable());
        suite.set("triggers", names);
        suite.set("variables", list(variable));
        return suite;
    }

    @BeforeEach
    void setup() {
        scriptsEnabled = Grasscutter.getConfig().server.game.enableScriptInBigWorld;
        Grasscutter.getConfig().server.game.enableScriptInBigWorld = false;
        var player = new TestWorld.TestPlayer();
        world = TestWorld.create(player);
        group = SceneGroup.of(133210279);
        group.init_config = new SceneInitConfig();
        group.init_config.suite = 1;
        group.init_config.io_type = 1;
        group.suites =
                FlowSuites.read(
                        list(
                                suite(list(entity(1, 0), entity(2, 0)), 0, "SOLVE"),
                                suite(list(entity(1, 201), entity(3, 0)), 1)));
        group.gadgets = new HashMap<>();
        for (int id : new int[] {1, 2, 3}) {
            var gadget = new SceneGadget();
            gadget.config_id = id;
            gadget.persistent = id == 1;
            group.gadgets.put(id, gadget);
        }
        group.variables = group.suites.getFirst().flowVariables;
        group.suites.forEach(s -> s.init(group));
        instance = new SceneGroupInstance(group, player);
        instance.setActiveSuiteId(1);
    }

    @AfterEach
    void restoreConfig() {
        Grasscutter.getConfig().server.game.enableScriptInBigWorld = scriptsEnabled;
    }

    private SceneScriptManager manager() {
        return new SceneScriptManager(new TestWorld.TestScene(world, 3, SceneType.SCENE_WORLD)) {
            @Override
            public SceneGroup getGroupById(int id) {
                return group;
            }

            @Override
            public SceneGroupInstance getGroupInstanceById(int id) {
                return live ? instance : null;
            }

            @Override
            public SceneGroupInstance getCachedGroupInstanceById(int id) {
                return instance;
            }

            @Override
            public void removeGroupSuite(SceneGroup ignored, SceneSuite suite) {
                removed.add(suite);
            }

            @Override
            public List<emu.grasscutter.game.entity.EntityGadget> getGadgetsInGroupSuite(
                    SceneGroupInstance state, SceneSuite suite) {
                added.add(suite);
                return List.of();
            }

            @Override
            public void addEntities(List<? extends GameEntity> entities) {}
        };
    }

    private static Set<Integer> ids(SceneSuite suite) {
        return suite.sceneGadgets.stream().map(g -> g.config_id).collect(Collectors.toSet());
    }

    @Test
    void readsEntitiesStatesTriggersAndVariablesOfEverySuite() {
        assertEquals(2, group.suites.size());
        var solved = group.suites.get(1);
        assertEquals(List.of(1, 3), solved.gadgets);
        assertEquals(201, solved.stateOf(group.gadgets.get(1)));
        assertEquals(1, solved.flowVariables.getFirst().value);
        assertEquals(List.of("SOLVE"), group.suites.getFirst().triggers);
        assertTrue(FlowSuites.read(null).isEmpty());
    }

    @Test
    void goingToASuiteRemovesTheRestAndTakesItsValues() {
        assertTrue(manager().goToFlowSuite(group.id, 2));
        assertEquals(Set.of(2), ids(removed.getFirst()));
        assertEquals(Set.of(1, 3), ids(added.getFirst()));
        assertEquals(2, instance.getActiveSuiteId());
        assertEquals(1, instance.getCachedVariables().get("solved"));
        assertEquals(201, instance.getCachedGadgetState(group.gadgets.get(1)));
    }

    @Test
    void aGroupThatIsNotLoadedOnlyMovesItsProgress() {
        live = false;
        assertTrue(manager().goToFlowSuite(group.id, 2));
        assertEquals(2, instance.getActiveSuiteId());
        assertTrue(added.isEmpty() && removed.isEmpty());
        assertFalse(manager().goToFlowSuite(group.id, 9));
    }

    @Test
    void refreshRemovesWhatStandsThereEvenAfterTheProgressMovedOn() {
        instance.setActiveSuiteId(2);
        manager().refreshGroup(instance, 1, false);
        assertEquals(Set.of(1, 2, 3), ids(removed.getFirst()));
        assertEquals(1, instance.getActiveSuiteId());
    }

    @Test
    void scriptsFindTheirConstantsAndContextFields() throws Exception {
        ScriptLoader.init();
        var bindings = ScriptLoader.getEngine().createBindings();
        var engine = ScriptLoader.getEngine();
        var script =
                (javax.script.CompiledScript)
                        engine.compile(
                                "policy = FlowSuiteOperatePolicy.COMPLETE\n"
                                        + "function read(context) return context.owner_uid, context.unknown end\n"
                                        + "function mark(context) return ScriptLib.MarkGroupLuaAction(context, 'a', '', {}) end\n"
                                        + "function action(context) return ScriptLib.UnheardOfAction(context, 1) end\n"
                                        + "function question(context) return ScriptLib.IsUnheardOf(context, 1) end");
        ScriptLoader.eval(script, bindings);
        assertEquals(1, ((Number) bindings.get("policy")).intValue());
        var lib = ScriptLoader.getScriptLibLua();
        var fields = ((LuaValue) bindings.get("read")).invoke(lib);
        assertEquals(0, fields.arg1().toint());
        assertTrue(fields.arg(2).isnil());
        assertEquals(0, ((LuaValue) bindings.get("mark")).call(lib).toint());
        assertEquals(0, ((LuaValue) bindings.get("action")).call(lib).toint());
        assertThrows(LuaError.class, () -> ((LuaValue) bindings.get("question")).call(lib));
    }

    @Test
    void everyGroupOfAWitheringZoneFindsItsCore(@TempDir Path folder) throws Exception {
        var file = folder.resolve("zones.json");
        Files.writeString(file, "[{\"core\": 133302246, \"groups\": [133302001, 133302002]}]");
        var zones = WitheringZones.load(file);
        var cores = zones.cores();
        assertEquals(133302246, cores.get(133302002));
        assertEquals(133302246, cores.get(133302246));
        assertNull(cores.get(133301001));
        assertEquals(3, zones.groups().get(133302246).size());
    }
}
