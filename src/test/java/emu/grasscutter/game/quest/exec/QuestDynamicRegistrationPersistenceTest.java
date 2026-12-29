package emu.grasscutter.game.quest.exec;

import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.props.SceneType;
import emu.grasscutter.game.quest.GameMainQuest;
import emu.grasscutter.game.quest.GameQuest;
import emu.grasscutter.game.quest.QuestGroupSuite;
import emu.grasscutter.game.world.Scene;
import emu.grasscutter.game.world.TestWorld;
import emu.grasscutter.game.world.World;
import emu.grasscutter.utils.JsonUtils;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/** Real handler and main quest persistence-list semantics; loader/save are fixture boundaries. */
@ExtendWith(ServerResourceFixture.class)
class QuestDynamicRegistrationPersistenceTest {
    // Same action IDs in repository restored_execs_6_5.json, 300301 and 300306.
    static final int GROUP=133302057, SCENE=3;
    static final class Fixture {
        final TestWorld.TestPlayer player=new TestWorld.TestPlayer();
        final TestWorld world=TestWorld.create(player);
        final List<Integer> calls=new ArrayList<>();
        final List<List<Integer>> saves=new ArrayList<>();
        final GameMainQuest parent=new GameMainQuest(player,3003) {
            @Override public void save() {
                saves.add(getQuestGroupSuites().stream().map(QuestGroupSuite::getSuite).toList());
            }
        };
        final Scene scene=new TestWorld.TestScene(world,SCENE,SceneType.SCENE_WORLD) {
            @Override public int loadDynamicGroup(int id) {
                calls.add(id);
                return id==GROUP ? 1 : -1;
            }
        };
        Fixture() throws Exception {
            var field=World.class.getDeclaredField("scenes");
            field.setAccessible(true);
            var scenes=new Int2ObjectOpenHashMap<Scene>();
            scenes.put(SCENE,scene);
            field.set(world,scenes);
            player.setScene(scene);
        }
        GameQuest quest(int id) {
            return new GameQuest(parent,JsonUtils.decode(
                "{subId:"+id+",mainId:3003,finishCond:[],failCond:[]}",QuestData.class));
        }
        boolean invoke(int id,String... params) {
            return new ExecRegisterDynamicGroup().execute(quest(id),null,params);
        }
        boolean invoke(int id) {return invoke(id,"3",Integer.toString(GROUP));}
    }
    @Test void firstSuccessfulRegistrationPersistsTheActualSuite() throws Exception {
        var f=new Fixture();
        assertTrue(f.invoke(300301));
        assertEquals(List.of(GROUP),f.calls);
        assertEquals(1,f.parent.getQuestGroupSuites().size());
        assertEquals(1,f.parent.getQuestGroupSuites().getFirst().getSuite());
        assertEquals(List.of(List.of(1)),f.saves);
    }
    @Test void subsequentAuthoredRegistrationPreservesExplicitOverrideWithoutDuplicate() throws Exception {
        var f=new Fixture();
        f.parent.getQuestGroupSuites().add(QuestGroupSuite.of().scene(SCENE).group(GROUP).suite(2).build());
        assertTrue(f.invoke(300306));
        assertEquals(List.of(GROUP),f.calls);
        assertEquals(1,f.parent.getQuestGroupSuites().size());
        assertEquals(2,f.parent.getQuestGroupSuites().getFirst().getSuite());
        assertTrue(f.saves.isEmpty());
    }
    @Test void repeatedRegistrationDoesNotDuplicateOrResave() throws Exception {
        var f=new Fixture();
        assertTrue(f.invoke(300301));
        assertTrue(f.invoke(300306));
        assertEquals(List.of(GROUP,GROUP),f.calls);
        assertEquals(1,f.parent.getQuestGroupSuites().size());
        assertEquals(List.of(List.of(1)),f.saves);
    }
    @Test void missingGroupCannotClaimRegistrationOrPersist() throws Exception {
        var f=new Fixture();
        assertFalse(f.invoke(300301,"3","133302058"));
        assertEquals(List.of(133302058),f.calls);
        assertTrue(f.parent.getQuestGroupSuites().isEmpty());
        assertTrue(f.saves.isEmpty());
    }
    @Test void mixedResultStillPersistsOnlyActuallyLoadedGroup() throws Exception {
        var f=new Fixture();
        assertFalse(f.invoke(300301,"3",GROUP+",133302058"));
        assertEquals(List.of(GROUP,133302058),f.calls);
        assertEquals(1,f.parent.getQuestGroupSuites().size());
        assertEquals(List.of(List.of(1)),f.saves);
    }
}
