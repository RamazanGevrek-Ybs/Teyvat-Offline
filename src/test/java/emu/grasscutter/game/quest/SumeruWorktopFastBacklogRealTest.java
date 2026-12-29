package emu.grasscutter.game.quest;

import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.GameConstants;
import emu.grasscutter.game.quest.enums.QuestState;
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
@EnabledIfEnvironmentVariable(named="TEYVAT_WORKTOP_FIXTURE_MONGO",matches="mongodb://127\\.0\\.0\\.1:27066")
final class SumeruWorktopFastBacklogRealTest {
    @Test void twoDistinctWorktopActionsReportTheirActualProgress() throws Exception {
        Grasscutter.getConfig(); String uri="mongodb://127.0.0.1:27066";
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
        var world=new World(player); player.setSceneId(20162); world.addPlayer(player);
        var scene=player.getScene(); assertNotNull(scene); assertEquals(20162,scene.getId());
        var scripts=scene.getScriptManager();
        for(int i=0;i<200&&!scripts.isInitAttempted();i++)Thread.sleep(100);
        assertTrue(scripts.isInit());
        scene.spawnPlayer(player);
        assertTrue(scene.isInScene(player.getTeamManager().getCurrentAvatarEntity()));
        var first=player.getQuestManager().addQuest(302232);
        assertNotNull(first,"seed first quest only");
        assertEquals(QuestState.QUEST_STATE_UNFINISHED,first.getState());
        var second=player.getQuestManager().getQuestById(302249);
        assertNotNull(second,"same quest chain");
        assertNotEquals(QuestState.QUEST_STATE_FINISHED,second.getState(),"never forced");
        int group=220162002; assertNotNull(scripts.getGroupById(group));
        // Explicit seeded puzzle suite: actual table contains both worktops and their trigger IDs.
        // Natural activation of this suite is a separate unanswered question.
        assertTrue(scripts.refreshGroupSuite(group,2));
        var instance=scripts.getGroupInstanceById(group);
        assertEquals(2,instance.getActiveSuiteId());
        for(int i=0;i<100;i++){
            var a=scene.getEntityByConfigId(2017,group); var b=scene.getEntityByConfigId(2018,group);
            if(a instanceof EntityGadget ga && b instanceof EntityGadget gb
                && ga.getContent() instanceof GadgetWorktop wa && gb.getContent() instanceof GadgetWorktop wb
                && wa.getWorktopOptions().contains(64) && wb.getWorktopOptions().contains(64)) break;
            Thread.sleep(100);
        }
        boolean reverse="1".equals(System.getenv("TEYVAT_WORKTOP_REVERSE"));
        // Only test scheduler is controlled: native worktop callbacks and quest queue remain real.
        player.getQuestManager().flushPendingEvents();
        var field=QuestManager.class.getDeclaredField("eventExecutor");field.setAccessible(true);
        var executor=(java.util.concurrent.ExecutorService)field.get(player.getQuestManager());
        var started=new java.util.concurrent.CountDownLatch(1);var release=new java.util.concurrent.CountDownLatch(1);
        executor.submit(()->{started.countDown();try{release.await(30,java.util.concurrent.TimeUnit.SECONDS);}catch(InterruptedException e){Thread.currentThread().interrupt();}});
        assertTrue(started.await(5,java.util.concurrent.TimeUnit.SECONDS));
        try {
        int step=0;
        for(int config : reverse?new int[]{2018,2017}:new int[]{2017,2018}) {
            step++;
            int region=config==2017?2033:2035;
            int extra=config==2017?2025:2026;
            assertTrue(scripts.hasRegion(group,region));
            var authoredRegion=instance.getLuaGroup().regions.get(region);
            assertNotNull(authoredRegion);
            // Fixture movement to authored trigger center; actual server region tick, no fake event.
            player.getPosition().set(authoredRegion.pos);
            scripts.checkRegions();
            for(int i=0;i<100 && scene.getEntityByConfigId(extra,group)==null;i++)Thread.sleep(50);
            assertNotNull(scene.getEntityByConfigId(extra,group),"native region triggered extra gadget");
            System.out.println("NATIVE_REGION_EXTRA region="+region+" extra="+extra);
            var entity=scene.getEntityByConfigId(config,group);
            assertInstanceOf(EntityGadget.class,entity,"actual worktop exists");
            var worktop=assertInstanceOf(GadgetWorktop.class,((EntityGadget)entity).getContent());
            assertTrue(worktop.getWorktopOptions().contains(64),"actual option available, not injected");
            var req=SelectWorktopOptionReq.newBuilder().setGadgetEntityId(entity.getId()).setOptionId(64).build();
            new HandlerSelectWorktopOptionReq().handle(player.getSession(),new byte[0],req.toByteArray());
            String variable=config==2017?"Var_3":"Var_4";
            for(int i=0;i<100 && instance.getCachedVariables().getOrDefault(variable,0)!=1;i++)Thread.sleep(50);
            assertEquals(1,instance.getCachedVariables().getOrDefault(variable,0));
            int expected=step;
            for(int i=0;i<100 && player.getPlayerProgress().getCurrentProgress("2201620021")<expected;i++)Thread.sleep(50);
            // Same actual client request after consumption may not increase either counter.
            int priorOld=player.getPlayerProgress().getCurrentProgress("2201620021");
            int priorNew=player.getPlayerProgress().getCurrentProgress("2201620022");
            new HandlerSelectWorktopOptionReq().handle(player.getSession(),new byte[0],req.toByteArray());
            Thread.sleep(250);
            assertEquals(priorOld,player.getPlayerProgress().getCurrentProgress("2201620021"),"duplicate action old counter");
            assertEquals(priorNew,player.getPlayerProgress().getCurrentProgress("2201620022"),"duplicate action new counter");
            System.out.println("WORKTOP_NATIVE config="+config+" var="+instance.getCachedVariables().getOrDefault(variable,0)
                +" progress1="+player.getPlayerProgress().getCurrentProgress("2201620021")
                +" progress2="+player.getPlayerProgress().getCurrentProgress("2201620022"));
        }
        assertEquals(QuestState.QUEST_STATE_UNFINISHED,first.getState(),"queue delay before first acceptance");
        assertNotEquals(QuestState.QUEST_STATE_UNFINISHED,second.getState(),"second not active when callback ran");
        System.out.println("FAST_NATIVE_CALLBACKS old="+player.getPlayerProgress().getCurrentProgress("2201620021")+" new="+player.getPlayerProgress().getCurrentProgress("2201620022")+" second="+second.getState());
        } finally { release.countDown(); }
        player.getQuestManager().flushPendingEvents();
        assertEquals(2,player.getPlayerProgress().getCurrentProgress("2201620021"),"two actual native distinct actions");
        for(int i=0;i<100 && second.getState()!=QuestState.QUEST_STATE_FINISHED;i++){player.getQuestManager().flushPendingEvents();Thread.sleep(50);}
        System.out.println("FAST_AFTER_DRAIN second="+second.getState()+" new="+player.getPlayerProgress().getCurrentProgress("2201620022"));
        assertEquals(1,player.getPlayerProgress().getCurrentProgress("2201620022"),"exact native second action remapped");
        assertEquals(QuestState.QUEST_STATE_FINISHED,second.getState(),"actual quest condition completion");
    }
}
