package emu.grasscutter.game.quest;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.Gson;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.entity.EntityMonster;
import emu.grasscutter.game.entity.GameEntity;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.quest.enums.QuestContent;
import emu.grasscutter.game.quest.enums.QuestState;
import emu.grasscutter.game.world.Scene;
import emu.grasscutter.game.world.SceneGroupInstance;
import emu.grasscutter.scripts.SceneScriptManager;
import emu.grasscutter.scripts.data.SceneGroup;
import emu.grasscutter.scripts.data.SceneMonster;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import sun.misc.Unsafe;

/** Synthetic actual-predicate fixture; no scene loader, entity creation or death event is claimed. */
@ExtendWith(ServerResourceFixture.class)
class Native37303GroupClearPredicateContractTest {
    static final int GROUP=133001305, OTHER=133001306;
    // Synthetic config IDs; authored quest group ID is verified, actual resources not copied.
    static final int A=11,B=12;
    Player player;
    Scene scene;
    SceneScriptManager scripts;
    Map<Integer,GameEntity> entities = new HashMap<>();
    Map<Integer,SceneGroupInstance> groups = new HashMap<>();
    GameQuest quest;
    QuestData data;
    QuestSystem system;

    static <T>T allocate(Class<T> type)throws Exception{
        Field f=Unsafe.class.getDeclaredField("theUnsafe");f.setAccessible(true);
        return type.cast(((Unsafe)f.get(null)).allocateInstance(type));
    }
    static void set(Class<?> type,Object obj,String field,Object value)throws Exception{
        Field f=type.getDeclaredField(field);f.setAccessible(true);f.set(obj,value);
    }
    @BeforeEach void setup()throws Exception{
        player=new Player();
        scene=allocate(Scene.class);
        scripts=allocate(SceneScriptManager.class);
        set(Scene.class,scene,"entities",entities);
        set(Scene.class,scene,"scriptManager",scripts);
        set(SceneScriptManager.class,scripts,"scene",scene);
        set(SceneScriptManager.class,scripts,"sceneGroupsInstances",groups);
        player.setScene(scene);
        data=new Gson().fromJson("""
          {"subId":37303,"mainId":373,"acceptCond":[
            {"type":"QUEST_COND_STATE_EQUAL","param":[37302,3]}],
            "finishCond":[{"type":"QUEST_CONTENT_CLEAR_GROUP_MONSTER","param":[133001305,0]}],
            "failCond":[]}
          """,QuestData.class);
        quest=new GameQuest(null,data){
            @Override public Player getOwner(){return player;}
        };
        quest.setState(QuestState.QUEST_STATE_UNFINISHED);
        system=new QuestSystem(null);
    }
    void load(int... configs){
        SceneGroup g=SceneGroup.of(GROUP);
        g.monsters=new HashMap<>();
        for(int config:configs){
            SceneMonster m=new SceneMonster();m.config_id=config;m.group=g;g.monsters.put(config,m);
        }
        // Actual instance container with synthetic authored monster rows. No loader invocation.
        groups.put(GROUP,new SceneGroupInstance(g,player));
    }
    EntityMonster monster(int id,int config,int group,boolean dead)throws Exception{
        EntityMonster m=allocate(EntityMonster.class);
        set(GameEntity.class,m,"id",id);
        set(GameEntity.class,m,"configId",config);
        set(GameEntity.class,m,"groupId",group);
        set(GameEntity.class,m,"isDead",dead);
        entities.put(id,m);return m;
    }
    boolean condition(int... groups){
        return system.triggerContent(quest,data.getFinishCond().getFirst(),"",groups);
    }
    @Test void unloadedGroupRejectsMatchingEvent(){
        assertFalse(scripts.isClearedGroupMonsters(GROUP));
        assertFalse(condition(GROUP));
    }
    @Test void livingAndPartialPopulationBlockClear()throws Exception{
        load(A,B);
        var first=monster(1,A,GROUP,false);
        monster(2,B,GROUP,false);
        assertFalse(scripts.isClearedGroupMonsters(GROUP));
        assertFalse(condition(GROUP));
        set(GameEntity.class,first,"isDead",true); // synthetic post-death flag, no actual kill
        assertFalse(condition(GROUP));
        entities.remove(2); // synthetic removed state only
        assertTrue(scripts.isClearedGroupMonsters(GROUP));
        assertTrue(condition(GROUP));
    }
    @Test void correctGroupEventIsRequiredEvenAfterPopulationIsCleared()throws Exception{
        load(A);
        monster(1,A,OTHER,false);
        assertTrue(scripts.isClearedGroupMonsters(GROUP)); // unrelated group ignored
        assertFalse(condition(OTHER));
        assertFalse(condition());
        assertTrue(condition(GROUP));
    }
    @Test void loadedButNeverSpawnedIsRawPredicateTrueNotNativeCompletionEvidence(){
        load(A,B);
        assertTrue(scripts.isClearedGroupMonsters(GROUP));
        assertTrue(condition(GROUP));
        // This is a known raw predicate limitation. No real matching event was observed here.
    }
    @Test void actualQuestProgressRequiresMatchingEventAndNoLivingMonster()throws Exception{
        load(A);
        monster(1,A,GROUP,false);
        assertTrue(GameMainQuest.shouldHandleFinishEvent(quest,QuestContent.QUEST_CONTENT_CLEAR_GROUP_MONSTER));
        assertFalse(GameMainQuest.updateContentProgress(system,quest,data.getFinishCond(),
             quest.getFinishProgressList(),QuestContent.QUEST_CONTENT_CLEAR_GROUP_MONSTER,"",GROUP));
        entities.remove(1); // controlled synthetic post-removal, not a native death
        assertFalse(GameMainQuest.updateContentProgress(system,quest,data.getFinishCond(),
             quest.getFinishProgressList(),QuestContent.QUEST_CONTENT_CLEAR_GROUP_MONSTER,"",OTHER));
        assertTrue(GameMainQuest.updateContentProgress(system,quest,data.getFinishCond(),
             quest.getFinishProgressList(),QuestContent.QUEST_CONTENT_CLEAR_GROUP_MONSTER,"",GROUP));
        assertArrayEquals(new int[]{1},quest.getFinishProgressList());
        assertFalse(GameMainQuest.updateContentProgress(system,quest,data.getFinishCond(),
             quest.getFinishProgressList(),QuestContent.QUEST_CONTENT_CLEAR_GROUP_MONSTER,"",GROUP));
        quest.setState(QuestState.QUEST_STATE_FINISHED);
        assertFalse(GameMainQuest.shouldHandleFinishEvent(quest,QuestContent.QUEST_CONTENT_CLEAR_GROUP_MONSTER));
    }
}
