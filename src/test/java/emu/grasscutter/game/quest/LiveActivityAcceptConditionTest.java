package emu.grasscutter.game.quest;
import static org.junit.jupiter.api.Assertions.*;
import static emu.grasscutter.game.quest.enums.QuestCond.*;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.activity.ActivityManager;
import emu.grasscutter.game.quest.conditions.ConditionActivityCond;
import emu.grasscutter.game.quest.enums.QuestCond;
import emu.grasscutter.utils.JsonUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import sun.misc.Unsafe;
@ExtendWith(ServerResourceFixture.class)
class LiveActivityAcceptConditionTest {
    static final class A extends ActivityManager {
        boolean met;
        A(){super(null);}
        @Override public boolean meetsCondition(int id){return id==50350101&&met;}
    }
    static class P extends Player {
        A activities;
        @Override public ActivityManager getActivityManager(){return activities;}
        void attach() throws Exception {
            var f=Unsafe.class.getDeclaredField("theUnsafe");f.setAccessible(true);
            activities=(A)((Unsafe)f.get(null)).allocateInstance(A.class);
        }
    }
    static QuestData authored(){return JsonUtils.decode("""
        {"subId":7265101,"mainId":72651,"acceptCondComb":"LOGIC_AND","acceptCond":[
          {"type":"QUEST_COND_ACTIVITY_COND","param":[50350101,1]},
          {"type":"QUEST_COND_HISTORY_GOT_ANY_ITEM","param":[220013,0]}]}
        """,QuestData.class);}
    static boolean check(P p,QuestData q,int[] prog,QuestCond type,int id){
        return QuestManager.meetsAcceptConditions(new QuestSystem(null),p,q,prog,type,"",id);
    }
    @Test void exactAuthoredActivityGateCannotStayLatchedAfterItBecomesFalse() throws Exception{
        var p=new P();p.attach();var q=authored();var state=new int[2];p.activities.met=true;
        assertFalse(check(p,q,state,QUEST_COND_ACTIVITY_COND,50350101));
        p.activities.met=false;p.getPlayerProgress().addToItemHistory(220013,1);
        assertFalse(check(p,q,state,QUEST_COND_HISTORY_GOT_ANY_ITEM,220013));
        p.activities.met=true;
        assertTrue(check(p,q,state,QUEST_COND_ACTIVITY_COND,50350101));
    }
    @Test void beforeActivityManagerExistsTheAuthoredConditionIsNotSatisfied() {
        var p=new P();var q=authored();
        assertFalse(new ConditionActivityCond().execute(p,q,q.getAcceptCond().getFirst(),"",50350101));
    }
    @Test void exactActivityAndHistoricalItemStillAllowNaturalAcceptance() throws Exception{
        var p=new P();p.attach();p.activities.met=true;p.getPlayerProgress().addToItemHistory(220013,1);
        assertTrue(check(p,authored(),new int[2],QUEST_COND_ACTIVITY_COND,50350101));
    }
}
