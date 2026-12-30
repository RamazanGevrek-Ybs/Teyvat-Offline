package emu.grasscutter.game.quest.exec;
import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.SceneType;
import emu.grasscutter.game.quest.*;
import emu.grasscutter.game.quest.enums.QuestExec;
import emu.grasscutter.game.systems.TestPlayers;
import emu.grasscutter.game.world.*;
import emu.grasscutter.scripts.data.SceneGroup;
import emu.grasscutter.utils.JsonUtils;
import java.util.*;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(ServerResourceFixture.class)
class UnregisterGroupReceiptTest {
    private static final int PARENT=991923, SUB=99192301, GROUP=133108003, OTHER=133108004;
    private static class RecordingParent extends GameMainQuest {
        int saves;
        List<QuestGroupSuite> saved=List.of();
        RecordingParent(Player player) { super(player,PARENT); }
        @Override public void save() { saves++; saved=List.copyOf(getQuestGroupSuites()); }
    }
    private static class RecordingScene extends TestWorld.TestScene {
        final List<Integer> removed=new ArrayList<>();
        RecordingScene(World world) { super(world,3,SceneType.SCENE_WORLD); }
        @Override public boolean unregisterDynamicGroup(int id) {
            removed.add(id);
            return getLoadedGroups().removeIf(g -> g.id==id);
        }
    }
    private static class Fixture {
        final Player player=new Player();
        final RecordingParent parent=new RecordingParent(player);
        final World world=new World(TestPlayers.server(), player);
        final RecordingScene scene=new RecordingScene(world);
        final GameQuest quest=new GameQuest(parent, JsonUtils.decode("{subId:"+SUB+",mainId:"+PARENT+",finishCond:[],failCond:[]}", QuestData.class));
        Fixture(boolean loaded) {
            player.setWorld(world);
            world.getScenes().put(3,scene);
            player.getQuestManager().getMainQuests().put(PARENT,parent);
            if(loaded) scene.getLoadedGroups().add(SceneGroup.of(GROUP));
            parent.getQuestGroupSuites().add(suite(GROUP));
            parent.getQuestGroupSuites().add(suite(OTHER));
            parent.save(); // saved state before queued action
        }
        void dispatch(String group) throws Exception {
            var action=JsonUtils.decode("{type:\"QUEST_EXEC_UNREGISTER_DYNAMIC_GROUP\",param:[\""+group+"\",\"0\"]}", QuestData.QuestExecParam.class);
            assertEquals(QuestExec.QUEST_EXEC_UNREGISTER_DYNAMIC_GROUP,action.getType());
            new QuestSystem(null).triggerExec(quest,action,action.getParam());
            QuestManager.eventExecutor.submit(()->{}).get(5,TimeUnit.SECONDS);
            QuestManager.eventExecutor.submit(()->{}).get(5,TimeUnit.SECONDS);
        }
        static QuestGroupSuite suite(int group) { return QuestGroupSuite.of().scene(3).group(group).suite(2).build(); }
        List<Integer> savedIds() { return parent.saved.stream().map(QuestGroupSuite::getGroup).toList(); }
    }
    @Test void loadedGroupRemovalHasMatchingPersistedReceipt() throws Exception {
        var f=new Fixture(true);
        f.dispatch(""+GROUP);
        assertEquals(List.of(GROUP),f.scene.removed);
        assertEquals(List.of(OTHER),f.parent.getQuestGroupSuites().stream().map(QuestGroupSuite::getGroup).toList());
        assertEquals(List.of(OTHER),f.savedIds());
        assertEquals(2,f.parent.saves);
    }
    @Test void unloadedGroupOverrideStillMustBeRemovedFromNextLogin() throws Exception {
        var f=new Fixture(false);
        f.dispatch(""+GROUP);
        assertTrue(f.scene.removed.isEmpty());
        assertEquals(List.of(OTHER),f.savedIds());
        var reloaded=new RecordingParent(f.player);
        reloaded.getQuestGroupSuites().addAll(f.parent.saved);
        f.player.getQuestManager().getMainQuests().put(PARENT,reloaded);
        assertEquals(List.of(OTHER),f.player.getQuestManager().getSceneGroupSuite(3).stream().map(QuestGroupSuite::getGroup).toList());
    }
    @Test void duplicateAndUnknownGroupDoNotCauseExtraWrites() throws Exception {
        var f=new Fixture(true);
        f.dispatch(""+GROUP);
        f.dispatch(""+GROUP);
        f.dispatch("133108005");
        assertEquals(2,f.parent.saves);
        assertEquals(List.of(GROUP),f.scene.removed);
    }
    @Test void malformedInputDoesNotMutateOrSave() throws Exception {
        var f=new Fixture(true);
        f.dispatch("bad");
        assertEquals(1,f.parent.saves);
        assertEquals(List.of(GROUP,OTHER),f.savedIds());
        assertTrue(f.scene.removed.isEmpty());
    }
    @Test void removedParentIsNotResurrectedByQueuedAction() throws Exception {
        var f=new Fixture(true);
        f.player.getQuestManager().getMainQuests().remove(PARENT);
        f.dispatch(""+GROUP);
        assertEquals(1,f.parent.saves);
        assertTrue(f.scene.removed.isEmpty());
        assertEquals(List.of(GROUP,OTHER),f.savedIds());
    }
    @Test void replacementParentIsNotOverwrittenOrItsGroupUnloaded() throws Exception {
        var f=new Fixture(true);
        var replacement=new RecordingParent(f.player);
        replacement.getQuestGroupSuites().add(Fixture.suite(GROUP));
        f.player.getQuestManager().getMainQuests().put(PARENT,replacement);
        f.dispatch(""+GROUP);
        assertEquals(1,f.parent.saves);
        assertEquals(0,replacement.saves);
        assertTrue(f.scene.removed.isEmpty());
    }
}
