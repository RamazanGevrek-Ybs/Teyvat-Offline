package emu.grasscutter.scripts;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.Gson;
import emu.grasscutter.Grasscutter;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.config.Configuration;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.binout.routes.*;
import emu.grasscutter.data.excels.dungeon.DungeonChallengeConfigData;
import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.dungeons.challenge.WorldChallenge;
import emu.grasscutter.game.entity.EntityGadget;
import emu.grasscutter.game.props.SceneType;
import emu.grasscutter.game.quest.*;
import emu.grasscutter.game.quest.enums.QuestState;
import emu.grasscutter.game.world.*;
import emu.grasscutter.scripts.constants.EventType;
import emu.grasscutter.scripts.data.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Future;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

/** Synthetic save-state and exact production restore path; no actual DB, game assets or client. */
@ExtendWith(ServerResourceFixture.class)
final class EscortColdRetryContractTest {
    static final int GROUP=133209024, WORKTOP=24005, CONTROLLER=24004, QUEST=201309, READY=201308;
    static final Set<String> VARS=Set.of("isObstacle0Available","isObstacle1Available","gadget1","gadget2","monster3");
    static boolean oldScripts,oldQuesting;
    static QuestData oldQ,oldP;
    static DungeonChallengeConfigData oldChallenge;
    @BeforeAll static void init()throws Exception{
        ScriptLoader.init();oldScripts=Grasscutter.getConfig().server.game.enableScriptInBigWorld;
        oldQuesting=Configuration.GAME_OPTIONS.questing.enabled;
    }
    @AfterAll static void close(){
        Grasscutter.getConfig().server.game.enableScriptInBigWorld=oldScripts;
        Configuration.GAME_OPTIONS.questing.enabled=oldQuesting;
    }
    @BeforeEach void data(){
        Grasscutter.getConfig().server.game.enableScriptInBigWorld=false;
        Configuration.GAME_OPTIONS.questing.enabled=true;
        Gson g=new Gson();
        // Exact quest IDs and relevant authored condition types from prior metadata; other data synthetic.
        var q=g.fromJson("""
        {"subId":201309,"mainId":2013,"isRewind":true,"acceptCond":[{"type":"QUEST_COND_STATE_EQUAL","param":[201308,3]}],
         "finishCond":[{"type":"QUEST_CONTENT_LUA_NOTIFY","param_str":"133209024"}],
         "failCond":[{"type":"QUEST_CONTENT_NOT_FINISH_PLOT"},{"type":"QUEST_CONTENT_LUA_NOTIFY","param_str":"13320902401"},{"type":"QUEST_CONTENT_TEAM_DEAD"}]}
        """,QuestData.class);
        var prior=g.fromJson("{\"subId\":201308,\"mainId\":2013,\"finishCond\":[],\"failCond\":[]}",QuestData.class);
        oldQ=GameData.getQuestDataMap().put(QUEST,q);oldP=GameData.getQuestDataMap().put(READY,prior);
        // Synthetic supported row; actual row15 type was NOT observed and is not claimed.
        oldChallenge=GameData.getDungeonChallengeConfigDataMap().put(15,g.fromJson(
            "{\"id\":15,\"challengeType\":\"CHALLENGE_TRIGGER_IN_TIME\"}",DungeonChallengeConfigData.class));
    }
    @AfterEach void restore(){
        Grasscutter.getConfig().server.game.enableScriptInBigWorld=false;
        if(oldQ==null)GameData.getQuestDataMap().remove(QUEST);else GameData.getQuestDataMap().put(QUEST,oldQ);
        if(oldP==null)GameData.getQuestDataMap().remove(READY);else GameData.getQuestDataMap().put(READY,oldP);
        if(oldChallenge==null)GameData.getDungeonChallengeConfigDataMap().remove(15);else GameData.getDungeonChallengeConfigDataMap().put(15,oldChallenge);
    }
    static SceneGadget gadget(int cfg,int id){var g=new SceneGadget();g.config_id=cfg;g.gadget_id=id;return g;}
    static SceneMonster monster(int cfg){var m=new SceneMonster();m.config_id=cfg;return m;}
    static SceneTrigger trigger(String name,int event,SceneGroup group){var t=new SceneTrigger();t.setName(name);t.setEvent(event);t.currentGroup=group;return t;}
    static class Fixture {
        final TestWorld.TestPlayer player=player();
        static TestWorld.TestPlayer player(){var p=new TestWorld.TestPlayer();p.setUid(4242);return p;}
        final TestWorld world=TestWorld.create(player);
        Route route=new Route();
        final TestWorld.TestScene scene=new TestWorld.TestScene(world,3,SceneType.SCENE_WORLD){
            @Override public Route getSceneRouteById(int id){return id==320900002?route:null;}
        };
        final SceneGroup group=SceneGroup.of(GROUP);
        final SceneGroupInstance inst=new SceneGroupInstance(group,player);
        final List<Integer> creates=new ArrayList<>();
        final List<ScriptArgs> events=new ArrayList<>();
        int saves;
        final SceneScriptManager scripts=new SceneScriptManager(scene){
            @Override public SceneGroupInstance getGroupInstanceById(int id){return id==GROUP?inst:null;}
            @Override public EntityGadget createGadget(int g,int b,SceneGadget data,int state){creates.add(data.config_id);return null;}
            @Override public Future<?> callEvent(ScriptArgs args){events.add(args);return CompletableFuture.completedFuture(null);}
            @Override void persistRecoveredEscortAttempt(SceneGroupInstance instance){assertSame(inst,instance);saves++;}
        };
        final GameMainQuest main=new GameMainQuest(player,2013);
        final GameQuest quest=new GameQuest(main,GameData.getQuestDataMap().get(QUEST));
        final GameQuest prior=new GameQuest(main,GameData.getQuestDataMap().get(READY));
        Fixture() {
            // Synthetic route points only; verified endpoint24 must be able to report arrival.
            RoutePoint[] points=new RoutePoint[25];for(int i=0;i<25;i++){points[i]=new RoutePoint();points[i].setPos(new Position(i,0,0));points[i].setTargetVelocity(1);}
            points[24].setHasReachEvent(true);route.setPoints(points);
            main.getChildQuests().put(QUEST,quest);main.getChildQuests().put(READY,prior);
            player.getQuestManager().getMainQuests().put(2013,main);
            quest.setState(QuestState.QUEST_STATE_UNFINISHED);prior.setState(QuestState.QUEST_STATE_FINISHED);
            var starter=gadget(WORKTOP,70360001);var controller=gadget(CONTROLLER,70710438);
            controller.route_id=320900002;controller.persistent=true;controller.start_route=false;
            var f1=gadget(24007,70710408);var f2=gadget(24031,70710408);
            // IDs 24039..43 known, their unrelated gadget IDs are deliberate synthetic placeholders.
            var extras=List.of(gadget(24039,1),gadget(24040,1),gadget(24041,1),gadget(24042,1),gadget(24043,1));
            var all=new ArrayList<>(List.of(starter,controller,f1,f2));all.addAll(extras);
            group.gadgets=new HashMap<>();for(var x:all)group.gadgets.put(x.config_id,x);
            var wave3=List.of(monster(24002),monster(24020),monster(24021),monster(24022));
            var wave4=List.of(monster(24016),monster(24023),monster(24024),monster(24025),monster(24026));
            group.monsters=new HashMap<>();for(var x:wave3)group.monsters.put(x.config_id,x);for(var x:wave4)group.monsters.put(x.config_id,x);
            group.variables=new ArrayList<>();for(String n:VARS){var v=new SceneVar();v.name=n;v.value=1;group.variables.add(v);inst.getCachedVariables().put(n,1);}
            var create=trigger("GADGET_CREATE_24009",EventType.EVENT_GADGET_CREATE,group);
            var select=trigger("SELECT_OPTION_24010",EventType.EVENT_SELECT_OPTION,group);
            group.triggers=Map.of(create.getName(),create,select.getName(),select);
            var s1=new SceneSuite();s1.sceneGadgets=all;s1.sceneTriggers=List.of(create,select);
            var s2=new SceneSuite();var s3=new SceneSuite();s3.sceneMonsters=wave3;var s4=new SceneSuite();s4.sceneMonsters=wave4;
            group.suites=List.of(s1,s2,s3,s4);inst.setActiveSuiteId(1);
            inst.markScriptGadgetDestroyed(WORKTOP);inst.markScriptGadgetDestroyed(99999);
            inst.getCachedVariables().put("gadget1",0);inst.getCachedVariables().put("isObstacle0Available",0);
            inst.getDeadEntities().addAll(Set.of(WORKTOP,24007,24002,24025,99999));
            inst.getCachedGadgetStates().put(99999,7);inst.getCachedGadgetStates().put(CONTROLLER,controller.state);
            Grasscutter.getConfig().server.game.enableScriptInBigWorld=true;
        }
        void markCold(){
            try{
                // Baseline lacks the marker hook. Candidate invokes exactly the same hook that the
                // production getCachedGroupInstanceById path calls after actual DB retrieval.
                var m=SceneScriptManager.class.getDeclaredMethod("rememberColdEscortRestore",SceneGroupInstance.class);
                m.setAccessible(true);m.invoke(scripts,inst);
            }catch(NoSuchMethodException baseline){}catch(ReflectiveOperationException e){throw new AssertionError(e);}
        }
        void run(){assertEquals(1,scripts.restoreGroup(inst,0));}
        void assertBlocked(){
            assertFalse(creates.contains(WORKTOP));assertTrue(inst.isScriptGadgetDestroyed(WORKTOP));
            assertEquals(0,saves);assertNull(scene.getChallenge());
        }
    }
    @Test void coldPriorAttemptCreatesStarterAndRestartsOnlyKnownEncounterState(){
        var f=new Fixture();f.markCold();f.run();
        assertTrue(f.creates.contains(WORKTOP),"actual restore spawn boundary must request missing starter");
        assertFalse(f.inst.isScriptGadgetDestroyed(WORKTOP));assertTrue(f.inst.isScriptGadgetDestroyed(99999));
        assertEquals(Set.of(99999),f.inst.getDeadEntities());
        assertEquals(7,f.inst.getCachedGadgetStates().get(99999));assertEquals(0,f.inst.getCachedGadgetStates().get(CONTROLLER));
        assertTrue(f.inst.getCachedVariables().values().stream().allMatch(v->v==1));
        assertEquals(1,f.saves);assertEquals(1,f.events.size());
        assertEquals(EventType.EVENT_GROUP_REFRESH,f.events.get(0).type);
        assertEquals(QuestState.QUEST_STATE_UNFINISHED,f.quest.getState());assertNull(f.scene.getChallenge());
        assertArrayEquals(new int[]{0},f.quest.getFinishProgressList());
    }
    @Test void warmRangeReloadNeverResets(){var f=new Fixture();f.run();f.assertBlocked();}
    @Test void existingChallengeEvenInactiveNeverResets(){
        var f=new Fixture();f.scene.setChallenge(new WorldChallenge(f.scene,f.group,15,666,List.of(),300,1,List.of()));
        f.markCold();f.run();assertFalse(f.creates.contains(WORKTOP));assertEquals(0,f.saves);assertNotNull(f.scene.getChallenge());
    }
    @Test void wrongQuestOrPredecessorNeverResets(){
        var f=new Fixture();f.prior.setState(QuestState.QUEST_STATE_UNFINISHED);f.markCold();f.run();f.assertBlocked();
    }
    @Test void queuedCompletionProgressNeverResets(){
        var f=new Fixture();f.player.getPlayerProgress().addToCurrentProgress("133209024",1);f.markCold();f.run();f.assertBlocked();
    }
    @Test void unknownRuntimeVariableNeverResets(){
        var f=new Fixture();f.inst.getCachedVariables().put("unknown",7);f.markCold();f.run();f.assertBlocked();assertEquals(7,f.inst.getCachedVariables().get("unknown"));
    }
    @Test void unsupportedAuthoredResetShapeNeverResets(){
        var f=new Fixture();f.group.variables.getFirst().no_refresh=true;f.markCold();f.run();f.assertBlocked();
    }
    @Test void otherGroupGadgetDestructionNeverResets(){
        var f=new Fixture();f.inst.markScriptGadgetDestroyed(24039);f.markCold();f.run();f.assertBlocked();assertTrue(f.inst.isScriptGadgetDestroyed(24039));
    }
    @Test void unknownInGroupDeadStateNeverResets(){
        var f=new Fixture();f.inst.getDeadEntities().add(24039);f.markCold();f.run();f.assertBlocked();assertTrue(f.inst.getDeadEntities().contains(24039));
    }
    @Test void absentRouteOrChallengeMetadataNeverResets(){
        var f=new Fixture();f.route=null;f.markCold();f.run();f.assertBlocked();
    }
    @Test void missingChallengeDataNeverResets(){
        var f=new Fixture();GameData.getDungeonChallengeConfigDataMap().remove(15);f.markCold();f.run();f.assertBlocked();
    }
    @Test void changedPersistentStateNeverResets(){
        var f=new Fixture();f.inst.getCachedGadgetStates().put(CONTROLLER,999);f.markCold();f.run();f.assertBlocked();assertEquals(999,f.inst.getCachedGadgetStates().get(CONTROLLER));
    }
    @Test void consumedColdMarkerCannotResetAgain(){
        var f=new Fixture();f.markCold();f.run();assertTrue(f.creates.contains(WORKTOP));assertEquals(1,f.saves);
        f.creates.clear();f.inst.markScriptGadgetDestroyed(WORKTOP);f.run();
        assertFalse(f.creates.contains(WORKTOP));assertEquals(1,f.saves);
    }

    @Test void wrongOwnerNeverResets(){
        var f=new Fixture();f.player.setUid(4243);f.markCold();f.run();f.assertBlocked();
    }
    @Test void alreadyFinishedQuestNeverResets(){
        var f=new Fixture();f.quest.setState(QuestState.QUEST_STATE_FINISHED);f.markCold();f.run();f.assertBlocked();
    }
    @Test void unsupportedChallengeTypeNeverResets(){
        var f=new Fixture();GameData.getDungeonChallengeConfigDataMap().put(15,new Gson().fromJson(
            "{\"id\":15,\"challengeType\":\"CHALLENGE_NONE\"}",DungeonChallengeConfigData.class));f.markCold();f.run();f.assertBlocked();
    }
    @Test void wrongEndpointEvidenceNeverResets(){
        var f=new Fixture();f.route.getPoints()[24].setHasReachEvent(false);f.markCold();f.run();f.assertBlocked();
    }
    @Test void coldMarkerForAnotherInstanceDoesNotAuthorizeThisOne(){
        var f=new Fixture();
        try{var method=SceneScriptManager.class.getDeclaredMethod("rememberColdEscortRestore",SceneGroupInstance.class);
            method.setAccessible(true);method.invoke(f.scripts,new SceneGroupInstance(f.group,f.player));}
        catch(NoSuchMethodException baseline){}catch(ReflectiveOperationException e){throw new AssertionError(e);}
        f.run();f.assertBlocked();
    }

    @Test void liveGroupEntityNeverResets() throws Exception {
        var f=new Fixture();var field=sun.misc.Unsafe.class.getDeclaredField("theUnsafe");field.setAccessible(true);
        var live=(EntityGadget)((sun.misc.Unsafe)field.get(null)).allocateInstance(EntityGadget.class);
        live.setGroupId(GROUP);f.scene.getEntities().put(999,live);
        f.markCold();f.run();f.assertBlocked();
    }
    @Test void existingScriptCreatedProgressNeverResets(){
        var f=new Fixture();f.inst.markScriptGadgetCreated(24039);f.markCold();f.run();f.assertBlocked();
        assertEquals(Set.of(24039),f.inst.getScriptCreatedGadgets());
    }
    @Test void existingCommissionSnapshotNeverResets(){
        var f=new Fixture();f.inst.setDailyTaskSnapshot("synthetic");f.markCold();f.run();f.assertBlocked();
        assertEquals("synthetic",f.inst.getDailyTaskSnapshot());
    }
    @Test void alreadyQueuedFailConditionNeverResets(){
        var f=new Fixture();f.quest.getFailProgressList()[0]=1;f.markCold();f.run();f.assertBlocked();
    }

    @Test void malformedQuestConditionNeverBecomesRecoveryAuthority(){
        var f=new Fixture();f.quest.getQuestData().getFinishCond().set(0,null);
        f.markCold();f.run();f.assertBlocked();
    }
    @Test void unexpectedImmutablePersistedCollectionNeverPartiallyResets()throws Exception{
        var f=new Fixture();var marker=SceneGroupInstance.class.getDeclaredField("scriptDestroyedGadgets");
        marker.setAccessible(true);marker.set(f.inst,Set.of(WORKTOP,99999));
        f.markCold();f.run();f.assertBlocked();assertTrue(f.inst.isScriptGadgetDestroyed(99999));
        assertEquals(0,f.inst.getCachedVariables().get("gadget1"));
    }
    @Test void nullLegacyDeadMarkerNeverResets(){
        var f=new Fixture();f.inst.getDeadEntities().add(null);f.markCold();f.run();f.assertBlocked();
    }
}
