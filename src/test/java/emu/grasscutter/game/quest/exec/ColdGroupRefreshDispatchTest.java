package emu.grasscutter.game.quest.exec;

import static org.junit.jupiter.api.Assertions.*;

import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.game.entity.GameEntity;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.quest.GameQuest;
import emu.grasscutter.game.world.Scene;
import emu.grasscutter.game.world.SceneGroupInstance;
import emu.grasscutter.scripts.SceneScriptManager;
import emu.grasscutter.scripts.data.SceneGroup;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import sun.misc.Unsafe;

/** Real quest exec and refresh dispatch with a resource-free, explicitly synthetic group loader.
 * The empty authored monster map proves ordering only, never combat or completed quest.
 */
@ExtendWith(ServerResourceFixture.class)
final class ColdGroupRefreshDispatchTest {
    private static final int GROUP=990440;
    private static <T> T allocate(Class<T> type) throws Exception {
        var f=Unsafe.class.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        return type.cast(((Unsafe) f.get(null)).allocateInstance(type));
    }
    private static final class FixtureScene extends Scene {
        FixtureScripts scripts;
        FixtureScene() { super(null,null); }
        @Override public int getId() { return 990441; }
        @Override public SceneScriptManager getScriptManager() { return scripts; }
    }
    private static final class FixtureScripts extends SceneScriptManager {
        FixtureScene fixture;
        Player owner;
        SceneGroup metadata;
        SceneGroupInstance instance;
        boolean initialized, materializes;
        List<String> calls;
        FixtureScripts() { super(null); }
        @Override public Scene getScene() { return fixture; }
        @Override public boolean isInit() { return initialized; }
        @Override public SceneGroupInstance getGroupInstanceById(int id) {
            return id==GROUP ? instance : null;
        }
        @Override public SceneGroup getGroupById(int id) {
            calls.add("lookup:"+id);
            if (id!=GROUP || metadata==null) return null;
            if (materializes && instance==null) instance=new SceneGroupInstance(metadata,owner);
            return metadata;
        }
        @Override public boolean refreshGroupMonster(int id) {
            calls.add("refresh:"+id);
            return super.refreshGroupMonster(id);
        }
        @Override public void addEntities(List<? extends GameEntity> entities) {
            assertTrue(entities.isEmpty(),"synthetic metadata is deliberately monster-free");
            calls.add("empty-add");
        }
    }
    private record Fixture(Player player, FixtureScene scene, FixtureScripts scripts, GameQuest quest) {}
    private Fixture fixture(boolean warm, boolean ready, boolean authored, boolean materializes) throws Exception {
        var player=new Player();
        var scene=allocate(FixtureScene.class);
        var scripts=allocate(FixtureScripts.class);
        scripts.fixture=scene; scripts.owner=player; scripts.initialized=ready;
        scripts.materializes=materializes; scripts.calls=new ArrayList<>();
        if(authored) {
            scripts.metadata=new SceneGroup();
            scripts.metadata.id=GROUP; scripts.metadata.monsters=Map.of();
            if(warm) scripts.instance=new SceneGroupInstance(scripts.metadata,player);
        }
        scene.scripts=scripts; player.setScene(scene);
        var quest=new GameQuest() {
            @Override public Player getOwner(){ return player; }
        };
        return new Fixture(player,scene,scripts,quest);
    }
    private boolean invoke(Fixture f, String... args) {
        return new ExecRefreshGroupMonster().execute(f.quest,null,args);
    }
    @Test void coldAuthoredGroupUsesLoaderBeforeRealRefresh() throws Exception {
        var f=fixture(false,true,true,true);
        assertTrue(invoke(f,Integer.toString(GROUP)));
        assertEquals(List.of("lookup:"+GROUP,"refresh:"+GROUP,"empty-add"), f.scripts.calls);
    }
    @Test void warmGroupKeepsExistingRefreshPath() throws Exception {
        var f=fixture(true,true,true,true);
        assertTrue(invoke(f,Integer.toString(GROUP)));
        assertEquals(List.of("refresh:"+GROUP,"empty-add"), f.scripts.calls);
    }
    @Test void missingAuthoredGroupDoesNotAttemptRefresh() throws Exception {
        var f=fixture(false,true,false,false);
        assertFalse(invoke(f,Integer.toString(GROUP)));
        assertEquals(List.of("lookup:"+GROUP),f.scripts.calls);
    }
    @Test void uninitializedColdGroupDoesNotAttemptLoadOrRefresh() throws Exception {
        var f=fixture(false,false,true,true);
        assertFalse(invoke(f,Integer.toString(GROUP)));
        assertTrue(f.scripts.calls.isEmpty());
    }
    @Test void metadataWithoutActualInstanceDoesNotRefresh() throws Exception {
        var f=fixture(false,true,true,false);
        assertFalse(invoke(f,Integer.toString(GROUP)));
        assertEquals(List.of("lookup:"+GROUP),f.scripts.calls);
    }
    @Test void invalidArgumentsFailClosedWithoutDispatch() throws Exception {
        var f=fixture(true,true,true,true);
        assertFalse(invoke(f,"-1"));
        assertFalse(invoke(f,"bad"));
        assertFalse(invoke(f));
        assertFalse(invoke(f,(String[])null));
        assertFalse(new ExecRefreshGroupMonster().execute(null,null,Integer.toString(GROUP)));
        assertTrue(f.scripts.calls.isEmpty());
    }
    @Test void repeatWarmRefreshDoesNotReloadExistingGroup() throws Exception {
        var f=fixture(true,true,true,true);
        assertTrue(invoke(f,Integer.toString(GROUP)));
        assertTrue(invoke(f,Integer.toString(GROUP)));
        assertEquals(List.of("refresh:"+GROUP,"empty-add","refresh:"+GROUP,"empty-add"),f.scripts.calls);
    }
}
