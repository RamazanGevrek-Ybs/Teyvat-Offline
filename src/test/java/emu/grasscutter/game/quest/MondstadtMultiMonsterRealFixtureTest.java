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
final class MondstadtMultiMonsterRealFixtureTest {
    @Test void actualSceneGroupAndLastDeath() throws Exception {
        String uri="mongodb://127.0.0.1:27035";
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
        int group=133004015;
        var unspawned=GroupClearServerFixtureProbe.observe(scene,group);
        assertFalse(unspawned.groupLoaded(),"precondition: group not already loaded");
        // Explicit target activation, NOT natural predecessor completion. Real execution after start.
        var predecessor=player.getQuestManager().addQuest(38801);
        assertNotNull(predecessor);
        var action=predecessor.getQuestData().getFinishExec().stream().filter(x->x.getType()==emu.grasscutter.game.quest.enums.QuestExec.QUEST_EXEC_REFRESH_GROUP_MONSTER).findFirst().orElseThrow();
        assertEquals("133004015",action.getParam()[0]);
        // Directly run the real configured predecessor action in the fixture. This is not natural plot completion.
        boolean cold=new emu.grasscutter.game.quest.exec.ExecRefreshGroupMonster().execute(predecessor,action,action.getParam());
        System.out.println("COLD_REFRESH_RETURN="+cold+" snapshot="+GroupClearServerFixtureProbe.observe(scene,group));
        if (!cold) {
            assertNotNull(scripts.getGroupById(group));
            assertTrue(new emu.grasscutter.game.quest.exec.ExecRefreshGroupMonster().execute(predecessor,action,action.getParam()),"loaded group control");
        }
        var original=GroupClearServerFixtureProbe.observe(scene,group);
        var refresh=new emu.grasscutter.game.quest.exec.ExecRefreshGroupMonster();
        assertTrue(refresh.execute(predecessor,action,action.getParam()),"loaded repeat control");
        assertEquals(original.livingMonsterEntities(),GroupClearServerFixtureProbe.observe(scene,group).livingMonsterEntities(),"repeat does not duplicate monsters");
        assertFalse(refresh.execute(predecessor,action,"-1"));
        assertFalse(refresh.execute(predecessor,action,"invalid"));
        assertFalse(refresh.execute(predecessor,action));
        assertFalse(refresh.execute(null,action,action.getParam()));
        assertEquals(original.livingMonsterEntities(),GroupClearServerFixtureProbe.observe(scene,group).livingMonsterEntities(),"invalid actions unchanged");
        System.out.println("REFRESH_CONTROLS repeat_unchanged invalid_unchanged");
        var quest=player.getQuestManager().addQuest(38802);
        assertNotNull(quest);
        player.getQuestManager().flushPendingEvents();
        assertEquals(QuestState.QUEST_STATE_UNFINISHED,quest.getState());
        assertNotNull(scripts.getGroupInstanceById(group),"actual predecessor action loaded group");
        for(int i=0;i<100;i++){
            if(!GroupClearServerFixtureProbe.observe(scene,group).livingMonsterEntities().isEmpty())break;
            Thread.sleep(100);
        }
        var before=GroupClearServerFixtureProbe.observe(scene,group);
        System.out.println("GROUP_BEFORE "+before);
        assertEquals(3,before.authoredMonsterConfigs().size(),"pinned local script has three authored monsters");
        assertEquals(3,before.livingMonsterEntities().size(),"actual runtime group spawn");
        int entity=before.livingMonsterEntities().keySet().iterator().next();
        var wrong=GroupClearServerFixtureProbe.killOneInIsolatedFixture(scene,player,quest,group,Integer.MAX_VALUE,()->false);
        assertEquals(GroupClearProbePolicy.Outcome.REJECT_WRONG_GROUP_OR_TARGET,wrong.outcome());
        assertEquals(QuestState.QUEST_STATE_UNFINISHED,quest.getState());
        var ids=new java.util.ArrayList<>(before.livingMonsterEntities().keySet());
        for (int n=0;n<ids.size();n++) {
            int id=ids.get(n);
            var result=GroupClearServerFixtureProbe.killOneInIsolatedFixture(scene,player,quest,group,id,()->{
                var after=GroupClearServerFixtureProbe.observe(scene,group);
                return after.recordedDeadConfigs().containsAll(before.authoredMonsterConfigs());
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
        assertTrue(cold,"unloaded quest refresh action must load its own authorized group");
    }
}
