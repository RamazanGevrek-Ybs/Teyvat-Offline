package emu.grasscutter.game.quest.exec;

import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.quest.GameMainQuest;
import emu.grasscutter.game.quest.GameQuest;
import emu.grasscutter.game.quest.enums.QuestState;
import emu.grasscutter.game.world.*;
import emu.grasscutter.net.packet.BasePacket;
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

/** Real random exec, refreshGroupSuite persistence and scheduler; controllable metadata/load boundary. */
@ExtendWith(ServerResourceFixture.class)
class QuestRandomSuiteDispatchTest {
    static final int GROUP=133308068;
    static final String AUTHORED="133308068,2,3,4"; // 2304103
    static <T> T allocate(Class<T> type) throws Exception {
        var field=Unsafe.class.getDeclaredField("theUnsafe");
        field.setAccessible(true);
        return type.cast(((Unsafe)field.get(null)).allocateInstance(type));
    }
    static final class FixtureScene extends Scene {
        FixtureScripts scripts;
        int notices;
        ServerTaskScheduler ticks;
        FixtureScene(){super(null,null);}
        @Override public int getId(){return 3;}
        @Override public SceneScriptManager getScriptManager(){return scripts;}
        @Override public ServerTaskScheduler getScheduler(){return ticks;}
        @Override public void broadcastPacket(BasePacket packet){notices++;}
    }
    static final class FixtureScripts extends SceneScriptManager {
        FixtureScene fixture;
        Player owner;
        SceneGroup authored;
        SceneGroupInstance instance;
        boolean ready,destroyed;
        List<Integer> suiteCalls;
        List<Consumer<Boolean>> waiting;
        int lookups;
        FixtureScripts(){super(null);}
        @Override public boolean isInit(){return ready;}
        @Override public boolean isDestroyed(){return destroyed;}
        @Override public void whenInitialized(Consumer<Boolean> cb){waiting.add(cb);}
        @Override public SceneGroupInstance getGroupInstanceById(int id){return id==GROUP?instance:null;}
        @Override public SceneGroup getGroupById(int id){
            lookups++;
            if(!ready || id!=GROUP)return null;
            instance=new SceneGroupInstance(authored,owner);
            return authored;
        }
        @Override public int refreshGroup(SceneGroupInstance group,int suite,boolean excludePrev){
            assertTrue(ready);
            suiteCalls.add(suite);
            group.setActiveSuiteId(suite);
            return suite;
        }
        void resolve(boolean ok){
            ready=ok;
            for(var cb:List.copyOf(waiting))cb.accept(ok);
            waiting.clear();
        }
    }
    static final class Fixture {
        final Player player=new Player();
        final TestWorld world=TestWorld.create(player);
        final FixtureScene scene=allocate(FixtureScene.class);
        final FixtureScripts scripts=allocate(FixtureScripts.class);
        final List<Integer> saves=new ArrayList<>();
        final GameMainQuest parent=new GameMainQuest(player,23041){
            @Override public void save(){saves.add(getQuestGroupSuites().getFirst().getSuite());}
        };
        final GameQuest quest=new GameQuest(parent,JsonUtils.decode(
            "{subId:2304103,mainId:23041,finishCond:[],failCond:[]}",QuestData.class));
        Fixture(boolean ready) throws Exception {
            scene.scripts=scripts;scene.ticks=new ServerTaskScheduler();
            scripts.fixture=scene;scripts.owner=player;scripts.ready=ready;
            scripts.authored=new SceneGroup();scripts.authored.id=GROUP;
            scripts.suiteCalls=new ArrayList<>();scripts.waiting=new ArrayList<>();
            var source=SceneScriptManager.class.getDeclaredField("scene");source.setAccessible(true);source.set(scripts,scene);
            var field=World.class.getDeclaredField("scenes");field.setAccessible(true);
            var scenes=new Int2ObjectOpenHashMap<Scene>();scenes.put(3,scene);field.set(world,scenes);
            player.setScene(scene);
            quest.setState(QuestState.QUEST_STATE_UNFINISHED);
        }
        boolean invoke(String args){return new ExecRefreshGroupSuiteRandom().execute(quest,null,"3",args);}
        void verifyOnce(){
            assertEquals(1,scripts.suiteCalls.size());
            int selected=scripts.suiteCalls.getFirst();
            assertTrue(Set.of(2,3,4).contains(selected));
            assertEquals(List.of(selected),saves);
            assertEquals(selected,parent.getQuestGroupSuites().getFirst().getSuite());
            assertEquals(1,scene.notices);
        }
    }
    @Test void exactAuthoredColdSceneDefersUntilInitializationAndTick() throws Exception {
        var f=new Fixture(false);
        assertTrue(f.invoke(AUTHORED));
        assertEquals(0,f.scripts.lookups);
        assertTrue(f.scripts.suiteCalls.isEmpty());
        f.scripts.resolve(true);
        assertTrue(f.scripts.suiteCalls.isEmpty()); // loader thread has not mutated scene
        f.scene.ticks.runTasks();
        f.scene.ticks.runTasks(); // cannot re-run one-off action
        f.verifyOnce();
    }
    @Test void readySceneKeepsOriginalRandomSuiteBehavior() throws Exception {
        var f=new Fixture(true);
        assertTrue(f.invoke(AUTHORED));
        f.verifyOnce();
    }
    @Test void abandonedOrFailedSceneNeverAppliesDeferredRefresh() throws Exception {
        var f=new Fixture(false);
        assertTrue(f.invoke(AUTHORED));
        f.quest.setState(QuestState.QUEST_STATE_FAILED);
        f.scripts.resolve(true);
        f.scene.ticks.runTasks();
        assertTrue(f.scripts.suiteCalls.isEmpty());
        var g=new Fixture(false);
        assertTrue(g.invoke(AUTHORED));
        g.scripts.resolve(false);
        g.scene.ticks.runTasks();
        assertTrue(g.scripts.suiteCalls.isEmpty());
    }
    @Test void destroyedSceneOrReplacementWorldCannotReceiveDeferredAction() throws Exception {
        var f=new Fixture(false);
        assertTrue(f.invoke(AUTHORED));
        f.scripts.resolve(true);f.scripts.destroyed=true;
        f.scene.ticks.runTasks();
        assertTrue(f.scripts.suiteCalls.isEmpty());
        var g=new Fixture(false);
        assertTrue(g.invoke(AUTHORED));
        g.scripts.resolve(true);TestWorld.create(g.player);
        g.scene.ticks.runTasks();
        assertTrue(g.scripts.suiteCalls.isEmpty());
    }
    @Test void unknownAuthoredGroupDoesNotPersistEvenWhenReady() throws Exception {
        var f=new Fixture(true);
        assertFalse(f.invoke("133308069,2"));
        assertTrue(f.scripts.suiteCalls.isEmpty());
        assertTrue(f.saves.isEmpty());
        assertEquals(0,f.scene.notices);
    }
    @Test void singleSuiteChoiceRemainsExact() throws Exception {
        var f=new Fixture(true);
        assertTrue(f.invoke(GROUP+",2"));
        f.verifyOnce();
        assertEquals(List.of(2),f.scripts.suiteCalls);
    }
    @Test void malformedEntryRejectedBeforeAnyRefreshOrScheduling() throws Exception {
        var f=new Fixture(true);
        for(String invalid:List.of("133308068,2;bad,3","133308068,2,","133308068","133308068,-1",""))
            assertFalse(f.invoke(invalid),invalid);
        assertTrue(f.scripts.suiteCalls.isEmpty());
        assertEquals(0,f.scripts.lookups);
    }
}
