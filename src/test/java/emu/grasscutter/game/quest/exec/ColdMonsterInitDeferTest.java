package emu.grasscutter.game.quest.exec;

import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.entity.GameEntity;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.quest.*;
import emu.grasscutter.game.quest.enums.QuestState;
import emu.grasscutter.game.world.*;
import emu.grasscutter.scripts.SceneScriptManager;
import emu.grasscutter.scripts.data.SceneGroup;
import emu.grasscutter.server.scheduler.ServerTaskScheduler;
import emu.grasscutter.utils.JsonUtils;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.util.*;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import sun.misc.Unsafe;

/** Exact historic 38801 group target; synthetic loader only, no game data, no combat claim. */
@ExtendWith(ServerResourceFixture.class)
class ColdMonsterInitDeferTest {
    static final int GROUP=133004015, SCENE=3, PARENT=991959, CHILD=99195901;
    private static <T> T allocate(Class<T> type) throws Exception {
        var f=Unsafe.class.getDeclaredField("theUnsafe"); f.setAccessible(true);
        return type.cast(((Unsafe)f.get(null)).allocateInstance(type));
    }
    static class FixtureScene extends Scene {
        FixtureScripts scripts;
        ServerTaskScheduler scheduler;
        FixtureScene() { super(null,null); }
        @Override public int getId() { return SCENE; }
        @Override public SceneScriptManager getScriptManager() { return scripts; }
        @Override public ServerTaskScheduler getScheduler() { return scheduler; }
    }
    static class FixtureScripts extends SceneScriptManager {
        FixtureScene fixture;
        Player owner;
        SceneGroup metadata;
        SceneGroupInstance instance;
        boolean ready,destroyed;
        List<String> calls;
        List<Consumer<Boolean>> waiting;
        FixtureScripts() { super(null); }
        @Override public Scene getScene() { return fixture; }
        @Override public boolean isInit() { return ready; }
        @Override public boolean isDestroyed() { return destroyed; }
        @Override public void whenInitialized(Consumer<Boolean> cb) { waiting.add(cb); }
        @Override public SceneGroupInstance getGroupInstanceById(int id) { return id==GROUP?instance:null; }
        @Override public SceneGroup getGroupById(int id) {
            calls.add("lookup:"+id);
            if(!ready || id!=GROUP || metadata==null) return null;
            if(instance==null) instance=new SceneGroupInstance(metadata,owner);
            return metadata;
        }
        @Override public boolean refreshGroupMonster(int id) {
            calls.add("refresh:"+id);
            return super.refreshGroupMonster(id);
        }
        @Override public void addEntities(List<? extends GameEntity> entities) {
            assertTrue(entities.isEmpty(),"resource-free fixture deliberately contains no monsters");
            calls.add("empty-add");
        }
        void resolve(boolean success) {
            ready=success;
            for(var cb:List.copyOf(waiting)) cb.accept(success);
            waiting.clear();
        }
    }
    static class Fixture {
        final Player player=new Player();
        final TestWorld world=TestWorld.create(player);
        final FixtureScene scene=allocate(FixtureScene.class);
        final FixtureScripts scripts=allocate(FixtureScripts.class);
        final GameMainQuest parent=new GameMainQuest(player,PARENT);
        final GameQuest quest=new GameQuest(parent,JsonUtils.decode("{subId:"+CHILD+",mainId:"+PARENT+",finishCond:[],failCond:[]}",QuestData.class));
        Fixture(boolean ready,boolean authored) throws Exception {
            scene.scripts=scripts; scene.scheduler=new ServerTaskScheduler();
            scripts.fixture=scene;scripts.owner=player;scripts.ready=ready;
            scripts.calls=new ArrayList<>();scripts.waiting=new ArrayList<>();
            if(authored) {
                scripts.metadata=new SceneGroup();
                scripts.metadata.id=GROUP;scripts.metadata.monsters=Map.of();
            }
            var field=World.class.getDeclaredField("scenes");field.setAccessible(true);
            var scenes=new Int2ObjectOpenHashMap<Scene>();scenes.put(SCENE,scene);field.set(world,scenes);
            player.setScene(scene);
            player.getQuestManager().getMainQuests().put(PARENT,parent);
            quest.setState(QuestState.QUEST_STATE_FINISHED); // historic action is a finishExec, not synthetic completion
        }
        boolean invoke() { return new ExecRefreshGroupMonster().execute(quest,null,""+GROUP); }
        void ticks() { scene.scheduler.runTasks();scene.scheduler.runTasks(); }
    }
    @Test void initializedGroupLoadsAndRefreshesSynchronously() throws Exception {
        var f=new Fixture(true,true);
        assertTrue(f.invoke());
        assertEquals(List.of("lookup:"+GROUP,"refresh:"+GROUP,"empty-add"),f.scripts.calls);
    }
    @Test void exactColdTargetWaitsForReadyAndSceneTick() throws Exception {
        var f=new Fixture(false,true);
        assertTrue(f.invoke());
        assertEquals(1,f.scripts.waiting.size());assertTrue(f.scripts.calls.isEmpty());
        f.scripts.resolve(true);
        assertTrue(f.scripts.calls.isEmpty());
        f.ticks();
        assertEquals(List.of("lookup:"+GROUP,"refresh:"+GROUP,"empty-add"),f.scripts.calls);
    }
    @Test void failedInitializationAndDestroyedSceneDoNotRefresh() throws Exception {
        var f=new Fixture(false,true);
        assertTrue(f.invoke());f.scripts.resolve(false);f.ticks();assertTrue(f.scripts.calls.isEmpty());
        var g=new Fixture(false,true);
        assertTrue(g.invoke());g.scripts.resolve(true);g.scripts.destroyed=true;g.ticks();
        assertTrue(g.scripts.calls.isEmpty());
    }
    @Test void changedQuestStateOrReplacementParentDoNotRefresh() throws Exception {
        var f=new Fixture(false,true);
        assertTrue(f.invoke());f.scripts.resolve(true);f.quest.setState(QuestState.QUEST_STATE_UNSTARTED);
        f.ticks();assertTrue(f.scripts.calls.isEmpty());
        var g=new Fixture(false,true);
        assertTrue(g.invoke());g.scripts.resolve(true);
        g.player.getQuestManager().getMainQuests().put(PARENT,new GameMainQuest(g.player,PARENT));
        g.ticks();assertTrue(g.scripts.calls.isEmpty());
    }
    @Test void sceneDepartureOrWorldReplacementDoNotRefresh() throws Exception {
        var f=new Fixture(false,true);
        assertTrue(f.invoke());f.scripts.resolve(true);f.player.setScene(null);f.ticks();
        assertTrue(f.scripts.calls.isEmpty());
        var g=new Fixture(false,true);
        assertTrue(g.invoke());g.scripts.resolve(true);TestWorld.create(g.player);g.ticks();
        assertTrue(g.scripts.calls.isEmpty());
    }
    @Test void unknownGroupAfterInitializationNeverRefreshes() throws Exception {
        var f=new Fixture(false,false);
        assertTrue(f.invoke());f.scripts.resolve(true);f.ticks();
        assertEquals(List.of("lookup:"+GROUP),f.scripts.calls);
    }
    @Test void missingSceneOwnershipNeverSchedules() throws Exception {
        var f=new Fixture(false,true);
        f.world.getScenes().remove(SCENE);
        assertFalse(f.invoke());
        assertTrue(f.scripts.waiting.isEmpty());
        assertTrue(f.scripts.calls.isEmpty());
    }
}
