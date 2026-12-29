package emu.grasscutter.game.quest;

import static emu.grasscutter.game.quest.enums.QuestState.*;
import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.Gson;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.quest.enums.*;
import emu.grasscutter.game.quest.exec.ExecRollbackQuest;
import emu.grasscutter.net.packet.BasePacket;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * Numeric-only synthetic contract for observed 37602 failure -> 37603 plot -> 37601 rollback.
 * No resource pack, real client, DB, server socket, or production change.
 * The target's start boundary is recorded rather than executing world-dependent actions.
 */
@ExtendWith(ServerResourceFixture.class)
class NativeFailurePlotRollbackContractTest {
    static final Gson GSON = new Gson();
    static final int MAIN=376, FIRST=37601, FAIL=37602, RECOVER=37603;
    Player player;
    GameMainQuest parent;
    GameQuest first, failed, recovery;
    QuestData firstData, failData, recoveryData;
    Map<Integer, QuestData> old = new HashMap<>();
    int startCalls;

    @BeforeEach void setup() throws Exception {
        player = new Player() {
            @Override public void sendPacket(BasePacket packet) {}
        };
        parent = new GameMainQuest() {
            @Override public void save() {} // isolated synthetic fixture, no database
        };
        set(parent,"ownerUid",player.getUid());
        set(parent,"parentQuestId",MAIN);
        set(parent,"childQuests",new HashMap<Integer,GameQuest>());
        set(parent,"talks",new HashMap<>());
        set(parent,"state",ParentQuestState.PARENT_QUEST_STATE_NONE);
        parent.setOwner(player);
        player.getQuestManager().getMainQuests().put(MAIN,parent);
        firstData=GSON.fromJson("""
            {"subId":37601,"mainId":376,"order":1,"acceptCond":[],"finishCond":[],"failCond":[]}
            """,QuestData.class);
        failData=GSON.fromJson("""
            {"subId":37602,"mainId":376,"order":2,"acceptCond":[
               {"type":"QUEST_COND_STATE_EQUAL","param":[37601,3]}],
              "finishCond":[{"type":"QUEST_CONTENT_TRIGGER_FIRE","param":[1070,0]}],
              "failCond":[
                {"type":"QUEST_CONTENT_NOT_FINISH_PLOT","param":[37602,0],"param_str":""},
                {"type":"QUEST_CONTENT_TEAM_DEAD","param":[0,0]}]}
            """,QuestData.class);
        recoveryData=GSON.fromJson("""
            {"subId":37603,"mainId":376,"order":3,"acceptCond":[
               {"type":"QUEST_COND_STATE_EQUAL","param":[37602,4,0]}],
              "finishCond":[{"type":"QUEST_CONTENT_FINISH_PLOT","param":[0,0],"param_str":""}],
              "failCond":[],"finishExec":[
              {"type":"QUEST_EXEC_ROLLBACK_QUEST","param":["37601"]}]}
            """,QuestData.class);
        for(var d: new QuestData[]{firstData,failData,recoveryData})
            old.put(d.getSubId(),GameData.getQuestDataMap().put(d.getSubId(),d));
        first=new GameQuest(parent,firstData){
            @Override public void start() {
                // Check the actual rewind has reset the target before reaching the start hook.
                assertEquals(QUEST_STATE_UNSTARTED,getState());
                startCalls++;
            }
        };
        failed=new GameQuest(parent,failData);
        recovery=new GameQuest(parent,recoveryData);
        parent.getChildQuests().put(FIRST,first);
        parent.getChildQuests().put(FAIL,failed);
        parent.getChildQuests().put(RECOVER,recovery);
        first.setState(QUEST_STATE_FINISHED);
        failed.setState(QUEST_STATE_UNFINISHED);
        recovery.setState(QUEST_STATE_UNSTARTED);
    }
    @AfterEach void restore(){
        for(var e:old.entrySet()) {
            if(e.getValue()==null) GameData.getQuestDataMap().remove(e.getKey().intValue());
            else GameData.getQuestDataMap().put(e.getKey().intValue(),e.getValue());
        }
    }
    static void set(Object obj,String name,Object v)throws Exception{
        var f=GameMainQuest.class.getDeclaredField(name);f.setAccessible(true);f.set(obj,v);
    }
    @Test void actualFailurePredicateRejectsWrongReportAndAcceptsAuthoredReport(){
        var system=new QuestSystem(null);
        assertFalse(GameMainQuest.updateContentProgress(system,failed,failData.getFailCond(),
            failed.getFailProgressList(),true,QuestContent.QUEST_CONTENT_NOT_FINISH_PLOT,"",37601));
        assertArrayEquals(new int[]{0,0},failed.getFailProgressList());
        assertTrue(GameMainQuest.updateContentProgress(system,failed,failData.getFailCond(),
            failed.getFailProgressList(),true,QuestContent.QUEST_CONTENT_NOT_FINISH_PLOT,"",37602));
        assertArrayEquals(new int[]{1,0},failed.getFailProgressList());
    }
    @Test void teamDeadIsAnIndependentFailurePredicate(){
        var system=new QuestSystem(null);
        assertFalse(GameMainQuest.updateContentProgress(system,failed,failData.getFailCond(),
            failed.getFailProgressList(),true,QuestContent.QUEST_CONTENT_TEAM_DEAD,"",0));
        assertTrue(GameMainQuest.updateContentProgress(system,failed,failData.getFailCond(),
            failed.getFailProgressList(),true,QuestContent.QUEST_CONTENT_TEAM_DEAD,"",1));
        assertArrayEquals(new int[]{0,1},failed.getFailProgressList());
        // This proves its predicate only, not which cause the human session used.
    }
    @Test void actualSuccessorAcceptanceWaitsForFailedPredecessor(){
        var system=new QuestSystem(null);
        int[] progress={0};
        assertFalse(QuestManager.meetsAcceptConditions(system,player,recoveryData,progress,
            QuestCond.QUEST_COND_STATE_EQUAL,"",FAIL,2));
        failed.setState(QUEST_STATE_FINISHED); // controlled fixture state, not a completion
        assertFalse(QuestManager.meetsAcceptConditions(system,player,recoveryData,progress,
            QuestCond.QUEST_COND_STATE_EQUAL,"",FAIL,3));
        failed.setState(QUEST_STATE_FAILED); // fixture state for the verified failure gate
        assertTrue(QuestManager.meetsAcceptConditions(system,player,recoveryData,progress,
            QuestCond.QUEST_COND_STATE_EQUAL,"",FAIL,4));
    }
    @Test void actualPlotPredicateNeedsActiveRecoveryAndTheAuthoredZeroReport(){
        var system=new QuestSystem(null);
        assertFalse(GameMainQuest.shouldHandleFinishEvent(recovery,QuestContent.QUEST_CONTENT_FINISH_PLOT));
        recovery.setState(QUEST_STATE_UNFINISHED); // controlled fixture state, not forced finish
        assertTrue(GameMainQuest.shouldHandleFinishEvent(recovery,QuestContent.QUEST_CONTENT_FINISH_PLOT));
        assertFalse(GameMainQuest.updateContentProgress(system,recovery,recoveryData.getFinishCond(),
            recovery.getFinishProgressList(),QuestContent.QUEST_CONTENT_FINISH_PLOT,"",RECOVER));
        assertTrue(GameMainQuest.updateContentProgress(system,recovery,recoveryData.getFinishCond(),
            recovery.getFinishProgressList(),QuestContent.QUEST_CONTENT_FINISH_PLOT,"",0));
        assertArrayEquals(new int[]{1},recovery.getFinishProgressList());
        assertFalse(GameMainQuest.updateContentProgress(system,recovery,recoveryData.getFinishCond(),
            recovery.getFinishProgressList(),QuestContent.QUEST_CONTENT_FINISH_PLOT,"",0));
    }
    @Test void nativeQueuedRollbackExecReachesTheSameLogicalResetBoundary(){
        failed.setState(QUEST_STATE_FAILED);
        recovery.setState(QUEST_STATE_FINISHED); // controlled post-condition fixture state
        var action=recoveryData.getFinishExec().getFirst();
        new QuestSystem(null).triggerExec(recovery,action,action.getParam());
        player.getQuestManager().flushPendingEvents();
        assertEquals(1,startCalls);
        assertEquals(QUEST_STATE_UNSTARTED,first.getState());
        assertEquals(QUEST_STATE_UNSTARTED,failed.getState());
        assertEquals(QUEST_STATE_UNSTARTED,recovery.getState());
    }
    @Test void observedTalk30303MatchesOnlyItsAuthoredTalkId(){
        var data=GSON.fromJson("""
            {"subId":30303,"mainId":303,"finishCond":[
              {"type":"QUEST_CONTENT_COMPLETE_TALK","param":[30303,0]}],"failCond":[]}
            """,QuestData.class);
        var quest=new GameQuest(null,data);
        quest.setState(QUEST_STATE_UNFINISHED);
        var system=new QuestSystem(null);
        assertFalse(GameMainQuest.updateContentProgress(system,quest,data.getFinishCond(),
            quest.getFinishProgressList(),QuestContent.QUEST_CONTENT_COMPLETE_TALK,"",30302));
        assertTrue(GameMainQuest.updateContentProgress(system,quest,data.getFinishCond(),
            quest.getFinishProgressList(),QuestContent.QUEST_CONTENT_COMPLETE_TALK,"",30303));
        assertArrayEquals(new int[]{1},quest.getFinishProgressList());
    }
    @Test void originalRollbackExecClearsLaterStateAndInvokesTargetStartBoundaryWithoutAnchor(){
        failed.setState(QUEST_STATE_FAILED); // observed phase fixture
        recovery.setState(QUEST_STATE_FINISHED); // fixture after successful condition, not real completion
        recovery.setFinishProgress(0,1);
        // The synthetic resource fixture has no rewind position. The native action may return
        // false after the logical rollback; this is not a gameplay defect.
        assertFalse(new ExecRollbackQuest().execute(recovery,recoveryData.getFinishExec().getFirst(),
            recoveryData.getFinishExec().getFirst().getParam()));
        assertEquals(1,startCalls);
        assertEquals(QUEST_STATE_UNSTARTED,first.getState());
        assertEquals(QUEST_STATE_UNSTARTED,failed.getState());
        assertEquals(QUEST_STATE_UNSTARTED,recovery.getState());
        assertArrayEquals(new int[]{0},recovery.getFinishProgressList());
    }
}
