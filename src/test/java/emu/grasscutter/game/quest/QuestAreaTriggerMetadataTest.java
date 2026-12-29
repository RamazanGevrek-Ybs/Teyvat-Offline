package emu.grasscutter.game.quest;

import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.TriggerExcelConfigData;
import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.world.Position;
import emu.grasscutter.scripts.data.SceneGroup;
import emu.grasscutter.utils.JsonUtils;
import java.util.Set;
import org.junit.jupiter.api.*;

final class QuestAreaTriggerMetadataTest {
    private static final int ID=990541, SCENE=3, GROUP=133990541;
    private TriggerExcelConfigData previous;
    @BeforeEach void setup(){
        previous=GameData.getTriggerExcelConfigDataMap().put(ID,JsonUtils.decode(
                "{id:"+ID+",sceneId:"+SCENE+",groupId:"+GROUP+"}",TriggerExcelConfigData.class));
    }
    @AfterEach void cleanup(){
        if(previous==null)GameData.getTriggerExcelConfigDataMap().remove(ID);
        else GameData.getTriggerExcelConfigDataMap().put(ID,previous);
    }
    private QuestData data(String conditions){
        return JsonUtils.decode("{subId:990542,finishCond:["+conditions+"]}",QuestData.class);
    }
    private String trigger(int id){return "{type:'QUEST_CONTENT_TRIGGER_FIRE',param:["+id+"]}";}
    @Test void malformedTriggerDoesNotLoseLaterValidGroupForActualFilter(){
        var data=data("{type:'QUEST_CONTENT_TRIGGER_FIRE',param:[]},"+trigger(ID));
        var ids=QuestAreaMonsterFilter.groupIds(data,SCENE);
        assertEquals(Set.of(GROUP),ids);
        var target=SceneGroup.of(GROUP);target.pos=new Position(100,0,100);
        var ordinary=SceneGroup.of(GROUP+1);ordinary.pos=new Position(101,5,100);
        var f=QuestAreaMonsterFilter.of(ids,i->i==GROUP?target:null,100);
        assertTrue(f.blocks(ordinary,ordinary.pos));
        assertFalse(f.blocks(target,target.pos));
    }
    @Test void malformedOnlyIsNoEvidence(){
        assertTrue(QuestAreaMonsterFilter.groupIds(data("{type:'QUEST_CONTENT_TRIGGER_FIRE',param:[]}"),SCENE).isEmpty());
    }
    @Test void knownTriggerOnlyMatchesItsActualScene(){
        var data=data(trigger(ID));assertEquals(Set.of(GROUP),QuestAreaMonsterFilter.groupIds(data,SCENE));
        assertTrue(QuestAreaMonsterFilter.groupIds(data,SCENE+1).isEmpty());
    }
    @Test void missingTriggerDoesNotInventAGroup(){
        assertFalse(GameData.getTriggerExcelConfigDataMap().containsKey(ID+1));
        assertTrue(QuestAreaMonsterFilter.groupIds(data(trigger(ID+1)),SCENE).isEmpty());
    }
    @Test void nullParamIsStillIgnoredAndOtherGroupRetained(){
        var d=data("{type:'QUEST_CONTENT_TRIGGER_FIRE',param:null},"+trigger(ID));
        assertEquals(Set.of(GROUP),QuestAreaMonsterFilter.groupIds(d,SCENE));
    }
}
