package emu.grasscutter.game.quest;

import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.GameConstants;
import emu.grasscutter.Grasscutter;
import emu.grasscutter.config.Configuration;
import emu.grasscutter.data.ResourceLoader;
import emu.grasscutter.database.DatabaseManager;
import emu.grasscutter.game.avatar.Avatar;
import emu.grasscutter.game.entity.EntityGadget;
import emu.grasscutter.game.entity.gadget.GadgetWorktop;
import emu.grasscutter.game.world.World;
import emu.grasscutter.net.proto.SelectWorktopOptionReqOuterClass.SelectWorktopOptionReq;
import emu.grasscutter.server.game.GameServer;
import emu.grasscutter.server.packet.recv.HandlerSelectWorktopOptionReq;
import java.net.InetSocketAddress;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

/** Native script interaction diagnostic only; suite is seeded, no quest force or fake login. */
@EnabledIfEnvironmentVariable(named="TEYVAT_NODKRAI_WORKTOP_MONGO",matches="mongodb://127\\.0\\.0\\.1:27081")
final class NodKraiWorktopChainRealTest {
    @Test void twoDistinctWorktopActionsReportTheirActualProgress() throws Exception {
        Grasscutter.getConfig(); String uri="mongodb://127.0.0.1:27081";
        assertEquals(uri,Configuration.DATABASE.game.connectionUri);
        assertEquals(uri,Configuration.DATABASE.server.connectionUri);
        String db="grasscutter_storywalk_"+UUID.randomUUID().toString().replace("-","");
        Configuration.DATABASE.game.collection=db;
        Configuration.DATABASE.server.collection=db;
        Grasscutter.getConfig().server.game.enableScriptInBigWorld=true;
        Grasscutter.getConfig().server.game.gameOptions.questing.enabled=true;
        DatabaseManager.initialize(); ResourceLoader.loadAll();
        var server=new GameServer(new InetSocketAddress("127.0.0.1",0));
        var player=new StoryWalkTest.StoryPlayer(server,990000077);
        player.getSession().setPlayer(player); // attach only this socket-free fixture; no login flag modification
        var traveler=new Avatar(GameConstants.MAIN_CHARACTER_FEMALE);
        player.addAvatar(traveler,false);
        player.setMainCharacterId(traveler.getAvatarId());
        var team=player.getTeamManager().getCurrentSinglePlayerTeamInfo().getAvatars();
        team.clear(); team.add(traveler.getAvatarId());
        var world=new World(player); player.setSceneId(20276); world.addPlayer(player);
        var scene=player.getScene(); assertNotNull(scene); assertEquals(20276,scene.getId());
        var scripts=scene.getScriptManager();
        for(int i=0;i<200&&!scripts.isInitAttempted();i++)Thread.sleep(100);
        assertTrue(scripts.isInit());
        scene.spawnPlayer(player);
        assertTrue(scene.isInScene(player.getTeamManager().getCurrentAvatarEntity()));
        var first=player.getQuestManager().addQuest(600213);
        assertNotNull(first,"seed first quest only");
        var ids=new int[]{600213,600236};var groups=new int[]{220276006,220276006};var configs=new int[]{6050,6055};var options=new int[]{10032003,10032004};
        var anchors=new float[][]{{3230.882f,338.092f,9786.977f},{3260.954f,337.462f,9806.382f}};
        for(int n=0;n<2;n++){
            var quest=player.getQuestManager().getQuestById(ids[n]);
            assertNotNull(quest);
            for(int i=0;i<100&&quest.getState()!=emu.grasscutter.game.quest.enums.QuestState.QUEST_STATE_UNFINISHED;i++){player.getQuestManager().flushPendingEvents();Thread.sleep(50);}
            assertEquals(emu.grasscutter.game.quest.enums.QuestState.QUEST_STATE_UNFINISHED,quest.getState(),"actual successor activation, no skip");
            player.getPosition().set(anchors[n][0],anchors[n][1],anchors[n][2]);
            // Real nearby group loader; no manual suite or option injection.
            for(int i=0;i<100 && scene.getEntityByConfigId(configs[n],groups[n])==null;i++){scene.checkGroups();Thread.sleep(50);}
            var entity=assertInstanceOf(EntityGadget.class,scene.getEntityByConfigId(configs[n],groups[n]),"actual authored worktop available");
            var content=assertInstanceOf(GadgetWorktop.class,entity.getContent());
            assertTrue(content.getWorktopOptions().contains(options[n]),"native init option");
            var key=String.valueOf(ids[n]);
            assertTrue(player.getPlayerProgress().getCurrentProgress(key)<=0);
            var wrong=SelectWorktopOptionReq.newBuilder().setGadgetEntityId(entity.getId()).setOptionId(10032005).build();
            new HandlerSelectWorktopOptionReq().handle(player.getSession(),new byte[0],wrong.toByteArray());
            Thread.sleep(150);player.getQuestManager().flushPendingEvents();
            assertTrue(player.getPlayerProgress().getCurrentProgress(key)<=0,"unavailable option cannot advance");
            var req=SelectWorktopOptionReq.newBuilder().setGadgetEntityId(entity.getId()).setOptionId(options[n]).build();
            new HandlerSelectWorktopOptionReq().handle(player.getSession(),new byte[0],req.toByteArray());
            for(int i=0;i<100&&quest.getState()!=emu.grasscutter.game.quest.enums.QuestState.QUEST_STATE_FINISHED;i++){player.getQuestManager().flushPendingEvents();Thread.sleep(50);}
            System.out.println("NODKRAI_WORKTOP step="+ids[n]+" progress="+player.getPlayerProgress().getCurrentProgress(key)+" state="+quest.getState());
            assertEquals(1,player.getPlayerProgress().getCurrentProgress(key));
            assertEquals(emu.grasscutter.game.quest.enums.QuestState.QUEST_STATE_FINISHED,quest.getState());
        }
    }
}
