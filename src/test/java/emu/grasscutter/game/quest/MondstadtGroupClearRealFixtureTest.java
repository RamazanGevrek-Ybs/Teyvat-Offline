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
final class MondstadtGroupClearRealFixtureTest {
    @Test void actualSceneGroupAndLastDeath() throws Exception {
        String uri="mongodb://127.0.0.1:27034";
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
        int group=133001305;
        var unspawned=GroupClearServerFixtureProbe.observe(scene,group);
        assertFalse(unspawned.groupLoaded(),"precondition: group not already loaded");
        // Explicit target activation, NOT natural predecessor completion. Real execution after start.
        var quest=player.getQuestManager().addQuest(37303);
        assertNotNull(quest);
        player.getQuestManager().flushPendingEvents();
        assertEquals(QuestState.QUEST_STATE_UNFINISHED,quest.getState());
        assertNotNull(scripts.getGroupById(group),"authorized actual script indexed");
        for(int i=0;i<100;i++){
            if(!GroupClearServerFixtureProbe.observe(scene,group).livingMonsterEntities().isEmpty())break;
            Thread.sleep(100);
        }
        var before=GroupClearServerFixtureProbe.observe(scene,group);
        System.out.println("GROUP_BEFORE "+before);
        assertEquals(1,before.authoredMonsterConfigs().size(),"pinned local script has one authored monster");
        assertEquals(1,before.livingMonsterEntities().size(),"actual runtime group spawn");
        int entity=before.livingMonsterEntities().keySet().iterator().next();
        var wrong=GroupClearServerFixtureProbe.killOneInIsolatedFixture(scene,player,quest,group,Integer.MAX_VALUE,()->false);
        assertEquals(GroupClearProbePolicy.Outcome.REJECT_WRONG_GROUP_OR_TARGET,wrong.outcome());
        assertEquals(QuestState.QUEST_STATE_UNFINISHED,quest.getState());
        var outcome=GroupClearServerFixtureProbe.killOneInIsolatedFixture(scene,player,quest,group,entity,()->{
            // Independent fixture-script audit: one authored monster and no wave/death triggers.
            var after=GroupClearServerFixtureProbe.observe(scene,group);
            return after.recordedDeadConfigs().containsAll(before.authoredMonsterConfigs());
        });
        System.out.println("GROUP_DEATH_OUTCOME "+outcome.outcome()+" state="+quest.getState()+" after="+outcome.after());
        assertEquals(GroupClearProbePolicy.Outcome.PASS_SERVER_DEATH_TRANSITION,outcome.outcome());
    }
}
