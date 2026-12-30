package emu.grasscutter.game.world;

import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.Grasscutter;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.binout.SceneNpcBornData;
import emu.grasscutter.data.binout.SceneNpcBornEntry;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.SceneType;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.proto.GroupSuiteNotifyOuterClass.GroupSuiteNotify;
import emu.grasscutter.scripts.SceneIndexManager;
import emu.grasscutter.scripts.SceneScriptManager;
import emu.grasscutter.scripts.data.SceneGroup;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

/** Actual scene entry load + real RTree + packet serializer; synthetic authored NPC candidates. */
@ExtendWith(ServerResourceFixture.class)
final class NpcActiveSuiteNotifyTest {
    static final int SCENE=3, A=991811,B=991812,C=991813;
    Player player;
    CaptureScene scene;
    SceneNpcBornData oldData;
    boolean oldScripts;
    static class CaptureScene extends Scene {
        List<BasePacket> packets=new ArrayList<>();
        CaptureScene(World world){super(world,TestWorld.sceneData(SCENE,SceneType.SCENE_WORLD));}
        @Override public void broadcastPacket(BasePacket p){packets.add(p);}
    }
    @BeforeEach void setup(){
        oldData=GameData.getSceneNpcBornData().get(SCENE);
        oldScripts=Grasscutter.getConfig().server.game.enableScriptInBigWorld;
        Grasscutter.getConfig().server.game.enableScriptInBigWorld=false;
        player=new Player();player.setUid(991821);
        player.getPosition().set(10,0,10);
        scene=new CaptureScene(TestWorld.create(player));
    }
    @AfterEach void restore(){
        Grasscutter.getConfig().server.game.enableScriptInBigWorld=oldScripts;
        if(oldData==null)GameData.getSceneNpcBornData().remove(SCENE);else GameData.getSceneNpcBornData().put(SCENE,oldData);
    }
    @SuppressWarnings("unchecked")
    void active(int group,int suite)throws Exception {
        var g=SceneGroup.of(group);var i=new SceneGroupInstance(g,player);i.setActiveSuiteId(suite);
        var field=SceneScriptManager.class.getDeclaredField("sceneGroupsInstances");field.setAccessible(true);
        ((Map<Integer,SceneGroupInstance>)field.get(scene.getScriptManager())).put(group,i);
    }
    SceneNpcBornEntry entry(int id,int group,int x,List<Integer> suites){
        var e=new SceneNpcBornEntry();e.setId(id);e.setConfigId(id);e.setGroupId(group);e.setPos(new Position(x,0,10));e.setRot(new Position());e.setSuiteIdList(suites);return e;
    }
    void born(SceneNpcBornEntry... entries){
        var d=new SceneNpcBornData();d.setSceneId(SCENE);d.setBornPosList(List.of(entries));
        d.setIndex(SceneIndexManager.buildIndex(3,d.getBornPosList(),e->e.getPos().toPoint()));
        GameData.getSceneNpcBornData().put(SCENE,d);
    }
    Map<Integer,Integer> load()throws Exception {
        scene.loadNpcForPlayerEnter(player);
        if(scene.packets.isEmpty())return Map.of();
        assertEquals(1,scene.packets.size());
        return GroupSuiteNotify.parseFrom(scene.packets.get(0).getData()).getGroupMapMap();
    }
    @Test void firstOfSeveralAuthoredSuitesIsTheActuallyActiveOne()throws Exception{
        active(A,2);born(entry(1,A,10,List.of(2,3)));assertEquals(Map.of(A,2),load());
    }
    @Test void middleActiveSuiteIsNotOverwrittenByLastCandidate()throws Exception{
        active(A,4);born(entry(1,A,10,List.of(1,4,7)));assertEquals(Map.of(A,4),load());
    }
    @Test void multipleNearbyEntriesAndGroupsKeepTheirOwnActiveSuite()throws Exception{
        active(A,2);active(B,3);born(entry(1,A,10,List.of(2,9)),entry(2,A,12,List.of(2,5)),entry(3,B,13,List.of(3,6)));
        assertEquals(Map.of(A,2,B,3),load());
    }
    @Test void candidateWithoutCurrentSuiteNotAnnounced()throws Exception{
        active(A,2);born(entry(1,A,10,List.of(3,4)));assertTrue(load().isEmpty());
    }
    @Test void missingLuaGroupRetainsExistingAuthoredFallback()throws Exception{
        active(A,2);born(entry(1,A,10,List.of(2,3)),entry(2,B,11,List.of(4,5)),entry(3,C,12,List.of()));
        assertEquals(5,load().get(B));assertFalse(load().containsKey(C));
    }
    @Test void normalSingleSuiteAndRangeFilterRemain()throws Exception{
        active(A,2);active(B,3);born(entry(1,A,10,List.of(2)),entry(2,B,100000,List.of(3)));
        assertEquals(Map.of(A,2),load());
    }
    @Test void repeatedEnterRoutineDoesNotRebroadcastPreviouslyMarkedCandidate()throws Exception{
        active(A,2);born(entry(1,A,10,List.of(2)));
        assertEquals(Map.of(A,2),load());scene.packets.clear();assertTrue(load().isEmpty());
    }
}
