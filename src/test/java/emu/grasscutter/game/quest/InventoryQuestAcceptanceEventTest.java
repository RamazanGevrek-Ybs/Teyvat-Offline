package emu.grasscutter.game.quest;
import static org.junit.jupiter.api.Assertions.*;
import static emu.grasscutter.game.quest.enums.QuestCond.*;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.inventory.Inventory;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.PlayerProperty;
import emu.grasscutter.game.quest.enums.QuestCond;
import emu.grasscutter.game.quest.enums.QuestContent;
import emu.grasscutter.utils.JsonUtils;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
@ExtendWith(ServerResourceFixture.class)
class InventoryQuestAcceptanceEventTest {

    static class P extends Player {
        int count;
        final emu.grasscutter.server.game.GameServer server;
        final QuestManager manager=new QuestManager(this);
        final Inventory inv=new Inventory(this) {
            @Override public int getItemCountById(int id){return id==220019||id==100966||id==220027?count:0;}
        };
        P() throws Exception {
            server=emu.grasscutter.game.systems.TestPlayers.server();
            var f=emu.grasscutter.server.game.GameServer.class.getDeclaredField("questSystem");
            f.setAccessible(true);f.set(server,new QuestSystem(server));
        }
        @Override public emu.grasscutter.server.game.GameServer getServer(){return server;}
        @Override public QuestManager getQuestManager(){return manager;}
        @Override public Inventory getInventory(){return inv;}
    }
    static QuestData authoredSingle(){return JsonUtils.decode("""
        {"subId":7218301,"mainId":72183,"acceptCondComb":"LOGIC_NONE","acceptCond":[
        {"type":"QUEST_COND_PACK_HAVE_ITEM","param":[100966,1]}]}
        """,QuestData.class);}
    static boolean evaluate(P p,QuestData q,int[] progress,QuestCond event,int... args){
        return QuestManager.meetsAcceptConditions(new QuestSystem(null),p,q,progress,event,"",args);
    }
    @Test void actualItemMutationPublicationReachesIndexedAcceptConditions() throws Exception {
        var p=new P();p.count=1;p.getProperties().put(PlayerProperty.PROP_PLAYER_LEVEL.getId(),1);
        var have=JsonUtils.decode("""
          {"subId":991771,"mainId":9917,"acceptCondComb":"LOGIC_AND","acceptCond":[
          {"type":"QUEST_COND_PACK_HAVE_ITEM","param":[100966,1]},
          {"type":"QUEST_COND_PLAYER_LEVEL_EQUAL_GREATER","param":[20,0]}]}
          """,QuestData.class);
        var less=JsonUtils.decode("""
          {"subId":991772,"mainId":9917,"acceptCondComb":"LOGIC_AND","acceptCond":[
          {"type":"QUEST_COND_ITEM_NUM_LESS_THAN","param":[100966,2]},
          {"type":"QUEST_COND_PLAYER_LEVEL_EQUAL_GREATER","param":[20,0]}]}
          """,QuestData.class);
        var map=GameData.getBeginCondQuestMap();
        String k1=QuestData.questConditionKey(QUEST_COND_PACK_HAVE_ITEM,100966,"");
        String k2=QuestData.questConditionKey(QUEST_COND_ITEM_NUM_LESS_THAN,100966,"");
        var prev1=map.put(k1,List.of(have));var prev2=map.put(k2,List.of(less));
        try {
            var method=Inventory.class.getDeclaredMethod("triggerItemCountEvents",int.class);method.setAccessible(true);
            method.invoke(p.inv,100966);
            QuestManager.eventExecutor.submit(()->{}).get(5,java.util.concurrent.TimeUnit.SECONDS);
            assertArrayEquals(new int[]{1,0},p.manager.getAcceptProgressLists().get(991771));
            assertArrayEquals(new int[]{1,0},p.manager.getAcceptProgressLists().get(991772));
            assertFalse(p.manager.hasStarted(991771));assertFalse(p.manager.hasStarted(991772));
        } finally {
            if(prev1==null)map.remove(k1);else map.put(k1,prev1);
            if(prev2==null)map.remove(k2);else map.put(k2,prev2);
        }
    }
    @Test void exactSingleItemConditionStillUsesActualCurrentCount() throws Exception {
        var p=new P();var q=authoredSingle();var progress=new int[1];
        assertFalse(evaluate(p,q,progress,QUEST_COND_PACK_HAVE_ITEM,100966));
        p.count=1;assertTrue(evaluate(p,q,progress,QUEST_COND_PACK_HAVE_ITEM,100966));
        p.count=0;assertFalse(evaluate(p,q,progress,QUEST_COND_PACK_HAVE_ITEM,100966));
    }
    @Test void packHaveGateCannotRemainLatchedAfterItemRemovedBeforeOtherPrerequisite() throws Exception {
        var p=new P(); var q=JsonUtils.decode("""
        {"subId":4140201,"mainId":41402,"acceptCondComb":"LOGIC_AND","acceptCond":[
        {"type":"QUEST_COND_PLAYER_LEVEL_EQUAL_GREATER","param":[20,0]},
        {"type":"QUEST_COND_PACK_HAVE_ITEM","param":[220019,1]}]}
        """,QuestData.class);
        var progress=new int[2];p.count=1;p.getProperties().put(PlayerProperty.PROP_PLAYER_LEVEL.getId(),19);
        assertFalse(evaluate(p,q,progress,QUEST_COND_PACK_HAVE_ITEM,220019));
        p.count=0;p.getProperties().put(PlayerProperty.PROP_PLAYER_LEVEL.getId(),20);
        assertFalse(evaluate(p,q,progress,QUEST_COND_PLAYER_LEVEL_EQUAL_GREATER,20));
        p.count=1;
        assertTrue(evaluate(p,q,progress,QUEST_COND_PLAYER_LEVEL_EQUAL_GREATER,20));
    }
    @Test void lessThanGateMustRemainCurrentWhenAnotherConditionFires() throws Exception {
        var p=new P(); var q=JsonUtils.decode("""
        {"subId":7900801,"mainId":79008,"acceptCondComb":"LOGIC_AND","acceptCond":[
        {"type":"QUEST_COND_PLAYER_LEVEL_EQUAL_GREATER","param":[20,0]},
        {"type":"QUEST_COND_ITEM_NUM_LESS_THAN","param":[220027,1]}]}
        """,QuestData.class);
        var progress=new int[2];p.count=0;p.getProperties().put(PlayerProperty.PROP_PLAYER_LEVEL.getId(),19);
        assertFalse(evaluate(p,q,progress,QUEST_COND_ITEM_NUM_LESS_THAN,220027));
        p.count=1;p.getProperties().put(PlayerProperty.PROP_PLAYER_LEVEL.getId(),20);
        assertFalse(evaluate(p,q,progress,QUEST_COND_PLAYER_LEVEL_EQUAL_GREATER,20));
    }
    @Test void authoredItemConditionIsRescannedAfterActivitiesReadyWithoutFabricatingProgress() throws Exception {
        var p=new P();p.count=1;p.getProperties().put(PlayerProperty.PROP_PLAYER_LEVEL.getId(),1);
        var have=JsonUtils.decode("""
          {"subId":991773,"mainId":9917,"acceptCondComb":"LOGIC_AND","acceptCond":[
          {"type":"QUEST_COND_PACK_HAVE_ITEM","param":[100966,1]},
          {"type":"QUEST_COND_PLAYER_LEVEL_EQUAL_GREATER","param":[20,0]}]}
          """,QuestData.class);
        var map=GameData.getBeginCondQuestMap();
        String key=QuestData.questConditionKey(QUEST_COND_PACK_HAVE_ITEM,100966,"");
        var prev=map.put(key,List.of(have,have));
        try {
            p.manager.onActivitiesReady();
            QuestManager.eventExecutor.submit(()->{}).get(5,java.util.concurrent.TimeUnit.SECONDS);
            assertArrayEquals(new int[]{1,0},p.manager.getAcceptProgressLists().get(991773));
            assertFalse(p.manager.hasStarted(991773));
        } finally {if(prev==null)map.remove(key);else map.put(key,prev);}
    }
}
