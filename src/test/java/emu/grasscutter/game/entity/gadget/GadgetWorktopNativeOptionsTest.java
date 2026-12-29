package emu.grasscutter.game.entity.gadget;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.Gson;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.binout.config.ConfigGlobalCombat;
import emu.grasscutter.data.excels.GadgetData;
import emu.grasscutter.game.entity.EntityGadget;
import emu.grasscutter.game.props.SceneType;
import emu.grasscutter.game.world.Position;
import emu.grasscutter.game.world.TestWorld;
import emu.grasscutter.net.proto.SceneGadgetInfoOuterClass.SceneGadgetInfo;
import emu.grasscutter.scripts.data.SceneGadget;
import emu.grasscutter.scripts.serializer.LuaSerializer;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.luaj.vm2.LuaTable;
import org.luaj.vm2.LuaValue;

/** Actual LuaSerializer, EntityGadget.buildContent, native metadata and protocol option set. */
@ExtendWith(ServerResourceFixture.class)
final class GadgetWorktopNativeOptionsTest {
    private static final int WORKTOP = 991901;
    private static final int OTHER = 991902;
    private ConfigGlobalCombat oldCombat;
    private GadgetData oldWorktop;
    private GadgetData oldOther;
    private TestWorld.TestScene scene;

    @BeforeEach void prepare() {
        oldCombat = GameData.getConfigGlobalCombat();
        var world = TestWorld.create(new TestWorld.TestPlayer());
        scene = new TestWorld.TestScene(world, 991903, SceneType.SCENE_WORLD);
        var gson = new Gson();
        oldWorktop = GameData.getGadgetDataMap().put(WORKTOP,
                gson.fromJson("{\"id\":" + WORKTOP + ",\"type\":\"Worktop\"}", GadgetData.class));
        oldOther = GameData.getGadgetDataMap().put(OTHER,
                gson.fromJson("{\"id\":" + OTHER + ",\"type\":\"Gadget\"}", GadgetData.class));
    }

    @AfterEach void restore() {
        if (oldWorktop == null) GameData.getGadgetDataMap().remove(WORKTOP);
        else GameData.getGadgetDataMap().put(WORKTOP, oldWorktop);
        if (oldOther == null) GameData.getGadgetDataMap().remove(OTHER);
        else GameData.getGadgetDataMap().put(OTHER, oldOther);
        GameData.setConfigGlobalCombat(oldCombat);
    }

    private static LuaTable array(LuaValue... values) {
        var table = new LuaTable();
        for (int i = 0; i < values.length; i++) table.set(i + 1, values[i]);
        return table;
    }

    private static SceneGadget meta(LuaTable options) {
        var outer = new LuaTable();
        var config = new LuaTable();
        config.set("init_options", options);
        outer.set("worktop_config", config);
        return new LuaSerializer().toObject(SceneGadget.class, outer);
    }

    private EntityGadget build(int id, SceneGadget metadata) {
        var gadget = new EntityGadget(scene, id, new Position());
        gadget.setMetaGadget(metadata);
        gadget.buildContent();
        return gadget;
    }

    @Test void exactNativeOptionsAppearInLiveSetAndProtocol() {
        var metadata = meta(array(LuaValue.valueOf(1194), LuaValue.valueOf(1195), LuaValue.valueOf(1194)));
        assertEquals(List.of(1194, 1195, 1194), metadata.worktop_config.init_options);
        var gadget = build(WORKTOP, metadata);
        var worktop = assertInstanceOf(GadgetWorktop.class, gadget.getContent());
        assertEquals(Set.of(1194, 1195), worktop.getWorktopOptions());
        var proto = SceneGadgetInfo.newBuilder();
        worktop.onBuildProto(proto);
        assertEquals(Set.of(1194, 1195), Set.copyOf(proto.getWorktop().getOptionListList()));
    }

    @Test void malformedValuesDoNotCoerceOrPartiallyInstallOptions() {
        for (LuaValue invalid : List.of(LuaValue.valueOf("1194"), LuaValue.valueOf(1194.5),
                LuaValue.valueOf(0), LuaValue.valueOf(-1), LuaValue.TRUE, new LuaTable())) {
            var metadata = meta(array(LuaValue.valueOf(1194), invalid));
            assertEquals(List.of(), metadata.worktop_config.init_options);
            assertTrue(assertInstanceOf(GadgetWorktop.class, build(WORKTOP, metadata).getContent())
                    .getWorktopOptions().isEmpty());
        }
    }

    @Test void sparseOrNamedOptionTableIsRejectedRatherThanInventingAnArray() {
        var sparse = new LuaTable();
        sparse.set(2, LuaValue.valueOf(1194));
        assertEquals(List.of(), meta(sparse).worktop_config.init_options);
        var named = array(LuaValue.valueOf(1194));
        named.set("extra", LuaValue.valueOf(1195));
        assertEquals(List.of(), meta(named).worktop_config.init_options);
    }

    @Test void emptyAbsentAndNonWorktopMetadataDoNotInstallOptions() {
        assertTrue(assertInstanceOf(GadgetWorktop.class, build(WORKTOP, meta(new LuaTable())).getContent())
                .getWorktopOptions().isEmpty());
        assertTrue(assertInstanceOf(GadgetWorktop.class, build(WORKTOP, new SceneGadget()).getContent())
                .getWorktopOptions().isEmpty());
        var other = build(OTHER, meta(array(LuaValue.valueOf(1194))));
        assertFalse(other.getContent() instanceof GadgetWorktop);
        assertEquals(List.of(), other.takeInitialWorktopOptions());
    }

    @Test void removeAndRebuildNeverResurrectButNewSpawnGetsItsOwnInitialOptions() {
        var metadata = meta(array(LuaValue.valueOf(1194)));
        var gadget = build(WORKTOP, metadata);
        var old = assertInstanceOf(GadgetWorktop.class, gadget.getContent());
        old.removeWorktopOption(1194);
        gadget.buildContent();
        assertSame(old, gadget.getContent());
        assertTrue(old.getWorktopOptions().isEmpty());
        gadget.replaceContent(new GadgetWorktop(gadget));
        assertTrue(assertInstanceOf(GadgetWorktop.class, gadget.getContent()).getWorktopOptions().isEmpty());
        var fresh = assertInstanceOf(GadgetWorktop.class, build(WORKTOP, metadata).getContent());
        assertEquals(Set.of(1194), fresh.getWorktopOptions());
        fresh.removeWorktopOption(1194);
        assertEquals(List.of(1194), metadata.worktop_config.init_options, "live changes do not alter authored data");
    }
}
