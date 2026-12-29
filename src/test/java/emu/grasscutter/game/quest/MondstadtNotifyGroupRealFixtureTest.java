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
final class MondstadtNotifyGroupRealFixtureTest {
    @Test void actualSceneGroupAndLastDeath() throws Exception {
        String uri="mongodb://127.0.0.1:27037";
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
        int group=133003151;
        var unspawned=GroupClearServerFixtureProbe.observe(scene,group);
        assertFalse(unspawned.groupLoaded(),"precondition: group not already loaded");
        // Seed predecessor only. Simulate its documented plot event, not a client cutscene or forced finish.
        var predecessor=player.getQuestManager().addQuest(38001);
        assertNotNull(predecessor);
        var cond=predecessor.getQuestData().getFinishCond().get(0);
        assertEquals(emu.grasscutter.game.quest.enums.QuestContent.QUEST_CONTENT_FINISH_PLOT,cond.getType());
        assertEquals(38001,cond.getParam()[0]);
        player.getQuestManager().triggerEvent(emu.grasscutter.game.quest.enums.QuestContent.QUEST_CONTENT_FINISH_PLOT,cond.getParamStr(),cond.getParam());
        player.getQuestManager().flushPendingEvents();
        assertEquals(QuestState.QUEST_STATE_FINISHED,predecessor.getState(),"simulated plot event via actual quest handler");
        var quest=player.getQuestManager().getQuestById(38002);
        assertNotNull(quest);
        assertEquals(QuestState.QUEST_STATE_UNFINISHED,quest.getState(),"successor starts via server state transition, not direct start");
        var gated=GroupClearServerFixtureProbe.observe(scene,group);
        System.out.println("NOTIFY_BEFORE_SCENE_GATE "+gated);
        assertNotEquals(2,gated.activeSuiteId(),"notify does not run before scene load completion");
        scene.finishLoading(); // Explicit fixture completion of scene gate; no client handshake claim.
        for(int i=0;i<100;i++){
            if(GroupClearServerFixtureProbe.observe(scene,group).activeSuiteId()==2)break;
            Thread.sleep(100);
        }
        player.getQuestManager().flushPendingEvents();
        for(int i=0;i<100;i++){
            if(!GroupClearServerFixtureProbe.observe(scene,group).livingMonsterEntities().isEmpty())break;
            Thread.sleep(100);
        }
        var before=GroupClearServerFixtureProbe.observe(scene,group);
        System.out.println("GROUP_BEFORE "+before);
        assertEquals(2,before.activeSuiteId(),"exact configured begin suite");
        assertEquals(java.util.Set.of(620),before.activeSuiteMonsterConfigs(),"pinned suite2 authored configs");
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
                return after.activeSuiteId()==2 && after.recordedDeadConfigs().containsAll(before.activeSuiteMonsterConfigs());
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
    }
}
