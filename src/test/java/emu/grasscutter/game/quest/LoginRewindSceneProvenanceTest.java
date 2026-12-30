package emu.grasscutter.game.quest;

import static emu.grasscutter.game.quest.enums.QuestState.*;
import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.Gson;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.binout.ScriptSceneData;
import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.quest.enums.ParentQuestState;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.game.world.Position;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

/** Actual login rewind path with authored-scene provenance; no native client, DB or game assets. */
@ExtendWith(ServerResourceFixture.class)
public class LoginRewindSceneProvenanceTest {
    private static final Gson JSON=new Gson();
    private static final int PARENT=987654, PREV=98765401, TARGET=98765402;
    private static final String GLOBAL="flat.luas.scenes.full_globals.lua.json";
    Player player; GameMainQuest parent; int starts;
    QuestData oldPrev,oldTarget; RewindData oldRewindPrev,oldRewindTarget; ScriptSceneData oldGlobal;
    @BeforeEach void setup()throws Exception {
        player=new Player(){@Override public void sendPacket(BasePacket p){}};
        player.setSceneId(3);player.getPosition().set(new Position(10,20,30));player.getRotation().set(new Position(0,0,0));
        parent=new GameMainQuest(){@Override public void save(){}};
        field(parent,"ownerUid",player.getUid());field(parent,"parentQuestId",PARENT);field(parent,"childQuests",new HashMap<Integer,GameQuest>());field(parent,"talks",new HashMap<>());field(parent,"state",ParentQuestState.PARENT_QUEST_STATE_NONE);parent.setOwner(player);
        player.getQuestManager().getMainQuests().put(PARENT,parent);
        oldPrev=GameData.getQuestDataMap().remove(PREV);oldTarget=GameData.getQuestDataMap().remove(TARGET);
        oldRewindPrev=GameData.getRewindDataMap().remove(PREV);oldRewindTarget=GameData.getRewindDataMap().remove(TARGET);
        oldGlobal=GameData.getScriptSceneDataMap().remove(GLOBAL);
        var scene=new ScriptSceneData();scene.setScriptObjectList(new HashMap<>());GameData.getScriptSceneDataMap().put(GLOBAL,scene);
    }
    @AfterEach void restore(){
        restoreMap(GameData.getQuestDataMap(),PREV,oldPrev);restoreMap(GameData.getQuestDataMap(),TARGET,oldTarget);
        restoreMap(GameData.getRewindDataMap(),PREV,oldRewindPrev);restoreMap(GameData.getRewindDataMap(),TARGET,oldRewindTarget);
        restoreMap(GameData.getScriptSceneDataMap(),GLOBAL,oldGlobal);
    }
    static <K,V>void restoreMap(Map<K,V> map,K key,V value){if(value==null)map.remove(key);else map.put(key,value);}
    static void field(GameMainQuest p,String n,Object v)throws Exception{var f=GameMainQuest.class.getDeclaredField(n);f.setAccessible(true);f.set(p,v);}
    GameQuest add(int id,int order,int scene,boolean previous,boolean point,float x) {
        var data=JSON.fromJson("{\"subId\":"+id+",\"mainId\":"+PARENT+",\"order\":"+order+",\"isRewind\":true,\"guide\":{\"guideScene\":"+scene+"},\"acceptCond\":[],\"finishCond\":[],\"failCond\":[]}",QuestData.class);
        GameData.getQuestDataMap().put(id,data);
        var quest=new GameQuest(parent,data){
            @Override public void start(){assertEquals(QUEST_STATE_UNSTARTED,getState());starts++;setState(QUEST_STATE_UNFINISHED);}
        };
        quest.setState(previous?QUEST_STATE_FINISHED:QUEST_STATE_UNFINISHED);parent.getChildQuests().put(id,quest);
        if(point){
            GameData.getRewindDataMap().put(id,JSON.fromJson("{\"avatar\":{\"pos\":\"fixture"+id+"\"}}",RewindData.class));
            var globals=GameData.getScriptSceneDataMap().get(GLOBAL).getScriptObjectList();
            var obj=globals.computeIfAbsent(scene+"/scene"+scene+"_dummy_points.lua",ignored->{var s=new ScriptSceneData.ScriptObject();s.setDummyPoints(new HashMap<>());return s;});
            obj.getDummyPoints().put("fixture"+id+".pos",List.of(x,20f,30f));obj.getDummyPoints().put("fixture"+id+".rot",List.of(0f,45f,0f));
        }
        return quest;
    }
    @Test void sameSceneNearKeepsAuthoredLoginPoint(){
        add(TARGET,2,3,false,true,11);
        var p=parent.resumeOnLogin();assertNotNull(p);assertEquals(11f,p.get(0).getX());assertEquals(45f,p.get(1).getY());assertEquals(1,starts);
    }
    @Test void wrongSceneNearCannotMoveOwnerDuringLoginButRewindsOnce(){
        add(TARGET,2,20121,false,true,11);
        assertNull(parent.resumeOnLogin());assertEquals(1,starts);assertEquals(3,player.getSceneId());assertEquals(10f,player.getPosition().getX());
    }
    @Test void sameSceneFarStillRejectsPointButRewindsOnce(){
        add(TARGET,2,3,false,true,100);
        assertNull(parent.resumeOnLogin());assertEquals(1,starts);
    }
    @Test void fallbackWrongSceneNearCannotMoveOwner(){
        add(PREV,1,20121,true,true,11);
        add(TARGET,2,3,false,false,0);
        assertNull(parent.resumeOnLogin());assertEquals(1,starts);
    }
    @Test void fallbackSameSceneNearRemainsUsable(){
        add(PREV,1,3,true,true,11);
        add(TARGET,2,20121,false,false,0);
        var p=parent.resumeOnLogin();assertNotNull(p);assertEquals(11f,p.get(0).getX());assertEquals(1,starts);
    }
    @Test void selectedWrongScenePointDoesNotChooseEarlierSameScenePoint(){
        add(PREV,1,3,true,true,12);
        add(TARGET,2,20121,false,true,11);
        assertNull(parent.resumeOnLogin());assertEquals(1,starts);
    }
    @Test void unknownSavedSceneCannotMoveOwner(){
        player.setSceneId(0);add(TARGET,2,0,false,true,11);
        assertNull(parent.resumeOnLogin());assertEquals(1,starts);
    }
    @Test void noAuthoredPointStillRewinds(){
        add(TARGET,2,3,false,false,0);
        assertNull(parent.resumeOnLogin());assertEquals(1,starts);
    }
    @Test void explicitRollbackSelectionUnchangedByLoginOnlyGuard(){
        var q=add(TARGET,2,20121,false,true,11);
        var p=parent.rewindTo(q,true);assertNotNull(p);assertEquals(11f,p.get(0).getX());assertEquals(1,starts);
    }
}
