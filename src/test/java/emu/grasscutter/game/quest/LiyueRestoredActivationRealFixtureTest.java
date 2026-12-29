package emu.grasscutter.game.quest;

import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.GameConstants;
import emu.grasscutter.Grasscutter;
import emu.grasscutter.config.Configuration;
import emu.grasscutter.data.ResourceLoader;
import emu.grasscutter.database.DatabaseManager;
import emu.grasscutter.game.avatar.Avatar;
import emu.grasscutter.game.quest.enums.QuestState;
import emu.grasscutter.game.world.World;
import emu.grasscutter.server.game.GameServer;
import java.net.InetSocketAddress;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

/** Seeded focused mechanic fixture; never a natural quest-start or combat simulation claim. */
@EnabledIfEnvironmentVariable(named="GRASSCUTTER_GROUP_DEATH_PROBE", matches="1")
final class LiyueRestoredActivationRealFixtureTest {
    @Test void actualSceneGroupAndLastDeath() throws Exception {
        String uri="mongodb://127.0.0.1:27042";
        assertEquals(uri, System.getenv("TEYVAT_GROUP_FIXTURE_MONGO"));
        assertEquals(uri, Configuration.DATABASE.game.connectionUri);
        assertEquals(uri, Configuration.DATABASE.server.connectionUri);
        String db="grasscutter_storywalk_"+ UUID.randomUUID().toString().replace("-","");
        Configuration.DATABASE.game.collection=db;
        Configuration.DATABASE.server.collection=db;
        Grasscutter.getConfig().server.game.enableScriptInBigWorld=true;
        Grasscutter.getConfig().server.game.gameOptions.questing.enabled=true;
        DatabaseManager.initialize();
        ResourceLoader.loadAll();
        // Constructor builds real systems, does not bind a listener until start(); we never call start().
        GameServer server=new GameServer(new InetSocketAddress("127.0.0.1",0));
        var player=new StoryWalkTest.StoryPlayer(server,990000077);
        var traveler=new Avatar(GameConstants.MAIN_CHARACTER_FEMALE);
        player.addAvatar(traveler,false);
        player.setMainCharacterId(traveler.getAvatarId());
        var team=player.getTeamManager().getCurrentSinglePlayerTeamInfo().getAvatars();
        team.clear(); team.add(traveler.getAvatarId());
        var world=new World(player);
        player.setSceneId(3);
        world.addPlayer(player);
        var scene=player.getScene();
        assertNotNull(scene);
        assertNotNull(player.getTeamManager().getEntity());
        var scripts=scene.getScriptManager();
        for(int i=0;i<200&&!scripts.isInitAttempted();i++) Thread.sleep(100);
        assertTrue(scripts.isInit(),"scene scripts initialized");
        int group=133104424;
        var unspawned=GroupClearServerFixtureProbe.observe(scene,group);
        assertFalse(unspawned.groupLoaded(),"precondition: group not already loaded");
        // Explicit target activation, NOT natural predecessor completion. Real execution after start.
        var quest=player.getQuestManager().addQuest(100314);
        assertNotNull(quest);
        assertTrue(quest.getQuestData().getBeginExec().stream().anyMatch(a -> a.getType()==emu.grasscutter.game.quest.enums.QuestExec.QUEST_EXEC_REFRESH_GROUP_SUITE && java.util.Arrays.equals(a.getParam(),new String[]{"3","133104424,2"})),"actual runtime restored beginExec is present");
        player.getQuestManager().flushPendingEvents();
        assertEquals(QuestState.QUEST_STATE_UNFINISHED,quest.getState());
        // Actual configured beginExec must load suite 2; no manual group load or suite switch.
        for(int i=0;i<100;i++){
            if(!GroupClearServerFixtureProbe.observe(scene,group).livingMonsterEntities().isEmpty())break;
            Thread.sleep(100);
        }
        var before=GroupClearServerFixtureProbe.observe(scene,group);
        System.out.println("GROUP_BEFORE "+before);
        assertEquals(2,before.activeSuiteId(),"exact configured begin suite");
        assertEquals(java.util.Set.of(424001),before.activeSuiteMonsterConfigs(),"pinned suite2 authored config");
        assertEquals(1,before.livingMonsterEntities().size(),"actual runtime group spawn");
        int entity=before.livingMonsterEntities().keySet().iterator().next();
        var wrong=GroupClearServerFixtureProbe.killOneInIsolatedFixture(scene,player,quest,group,Integer.MAX_VALUE,()->false);
        assertEquals(GroupClearProbePolicy.Outcome.REJECT_WRONG_GROUP_OR_TARGET,wrong.outcome());
        assertEquals(QuestState.QUEST_STATE_UNFINISHED,quest.getState());
        var ids=new java.util.ArrayList<>(before.livingMonsterEntities().keySet());
        for (int n=0;n<ids.size();n++) {
            int id=ids.get(n);
            var result=GroupClearServerFixtureProbe.killOneInIsolatedFixture(scene,player,quest,group,id,()->{
                var after=GroupClearServerFixtureProbe.observe(scene,group);
                return (after.activeSuiteId()==3 || after.activeSuiteId()==2) && after.recordedDeadConfigs().containsAll(before.activeSuiteMonsterConfigs());
            });
            System.out.println("GROUP_DEATH_OUTCOME "+(n+1)+" "+result.outcome()+" state="+quest.getState()+" after="+result.after());
            if(n<ids.size()-1) {
                assertEquals(GroupClearProbePolicy.Outcome.PARTIAL_WAVE_OBSERVED,result.outcome());
                assertEquals(QuestState.QUEST_STATE_UNFINISHED,quest.getState());
                assertFalse(result.after().clearPredicate());
                assertEquals(ids.size()-n-1,result.after().livingMonsterEntities().size());
            } else {
                assertEquals(GroupClearProbePolicy.Outcome.PASS_SERVER_DEATH_TRANSITION,result.outcome());
                assertEquals(QuestState.QUEST_STATE_FINISHED,quest.getState());
            }
        }
        var instance=scripts.getGroupInstanceById(group);
        var finish=GroupClearServerFixtureProbe.observe(scene,group);
        System.out.println("FINISH_FIRST active="+finish.activeSuiteId()+" pending="+instance.getTargetSuiteId());
        assertEquals(2,finish.activeSuiteId(),"first ban_refresh transition intentionally deferred");
        assertEquals(3,instance.getTargetSuiteId(),"exact requested suite is pending");
        assertTrue(finish.livingMonsterEntities().isEmpty());
        // Simulate a second invocation of the same documented finish action. Do not claim
        // native client repeats it or change the intended one-request deferral.
        var action=quest.getQuestData().getFinishExec().stream()
                .filter(a->a.getType()==emu.grasscutter.game.quest.enums.QuestExec.QUEST_EXEC_REFRESH_GROUP_SUITE && java.util.Arrays.equals(a.getParam(),new String[]{"3","133104424,3"})).findFirst().orElseThrow();
        assertTrue(new emu.grasscutter.game.quest.exec.ExecRefreshGroupSuite().execute(quest,action,action.getParam()));
        player.getQuestManager().flushPendingEvents();
        finish=GroupClearServerFixtureProbe.observe(scene,group);
        System.out.println("FINISH_SECOND active="+finish.activeSuiteId()+" pending="+instance.getTargetSuiteId());
        assertEquals(3,finish.activeSuiteId(),"second identical authored refresh should apply pending suite");
        assertEquals(0,instance.getTargetSuiteId(),"pending target cleared");
        assertTrue(finish.livingMonsterEntities().isEmpty());
    }
}
