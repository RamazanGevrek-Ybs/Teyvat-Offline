package emu.grasscutter.game.quest;
import static org.junit.jupiter.api.Assertions.*;
import static emu.grasscutter.game.quest.enums.QuestCond.*;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.PlayerProperty;
import emu.grasscutter.game.quest.enums.QuestCond;
import emu.grasscutter.utils.JsonUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import java.util.List;
@ExtendWith(ServerResourceFixture.class)
class HistoricalItemAcceptConditionTest {
    static QuestData quest(int id){
        return JsonUtils.decode("""
          {"subId":%d,"mainId":%d,"acceptCondComb":"LOGIC_AND","acceptCond":[
          {"type":"QUEST_COND_HISTORY_GOT_ANY_ITEM","param":[220013,0]},
          {"type":"QUEST_COND_PLAYER_LEVEL_EQUAL_GREATER","param":[20,0]}]}
          """.formatted(id,id/100),QuestData.class);
    }
    @Test void acquiredBeforeRelogHistoryIsARealGateWhenOtherPrerequisiteArrives(){
        var p=new Player();p.getProperties().put(PlayerProperty.PROP_PLAYER_LEVEL.getId(),20);
        var q=quest(7265101);
        assertFalse(QuestManager.meetsAcceptConditions(new QuestSystem(null),p,q,new int[2],QUEST_COND_PLAYER_LEVEL_EQUAL_GREATER,"",20));
        p.getPlayerProgress().addToItemHistory(220013,1);
        assertTrue(QuestManager.meetsAcceptConditions(new QuestSystem(null),p,q,new int[2],QUEST_COND_PLAYER_LEVEL_EQUAL_GREATER,"",20));
    }
    @Test void unrelatedHistoricalItemDoesNotSatisfyExactAuthoredItemGate(){
        var p=new Player();p.getProperties().put(PlayerProperty.PROP_PLAYER_LEVEL.getId(),20);
        p.getPlayerProgress().addToItemHistory(220037,5);
        assertFalse(QuestManager.meetsAcceptConditions(new QuestSystem(null),p,quest(7265101),new int[2],QUEST_COND_PLAYER_LEVEL_EQUAL_GREATER,"",20));
    }
    @Test void activitiesReadyReplaysPersistedIndexedHistoryButDoesNotBypassOtherGate() throws Exception{
        var p=new InventoryQuestAcceptanceEventTest.P();
        p.count=0;p.getProperties().put(PlayerProperty.PROP_PLAYER_LEVEL.getId(),1);
        p.getPlayerProgress().addToItemHistory(220013,1);
        var q=quest(991774);String key=QuestData.questConditionKey(QUEST_COND_HISTORY_GOT_ANY_ITEM,220013,"");
        var map=GameData.getBeginCondQuestMap();var old=map.put(key,List.of(q));
        try {
            p.manager.onActivitiesReady();
            QuestManager.eventExecutor.submit(()->{}).get(5,java.util.concurrent.TimeUnit.SECONDS);
            assertArrayEquals(new int[]{1,0},p.manager.getAcceptProgressLists().get(991774));
            assertFalse(p.manager.hasStarted(991774));
        }finally{if(old==null)map.remove(key);else map.put(key,old);}
    }
}
