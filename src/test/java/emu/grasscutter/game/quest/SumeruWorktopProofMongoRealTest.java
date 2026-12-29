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
@EnabledIfEnvironmentVariable(named="TEYVAT_WORKTOP_FIXTURE_MONGO",matches="mongodb://127\\.0\\.0\\.1:27069")
final class SumeruWorktopProofMongoRealTest {
    @Test void twoDistinctWorktopActionsReportTheirActualProgress() throws Exception {
        Grasscutter.getConfig(); String uri="mongodb://127.0.0.1:27069";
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
            player.getQuestManager().flushPendingEvents();
            if(step==1){
                for(int i=0;i<100 && second.getState()!=QuestState.QUEST_STATE_UNFINISHED;i++){player.getQuestManager().flushPendingEvents();Thread.sleep(50);}
                assertEquals(QuestState.QUEST_STATE_FINISHED,first.getState(),"native first completion");
                assertEquals(QuestState.QUEST_STATE_UNFINISHED,second.getState(),"native successor acceptance, not auto-finished");
                assertTrue(player.getPlayerProgress().getCurrentProgress("2201620022")<=0,"first action cannot finish second");
            }
            // Same actual client request after consumption may not increase either counter.
            int priorOld=player.getPlayerProgress().getCurrentProgress("2201620021");
            int priorNew=player.getPlayerProgress().getCurrentProgress("2201620022");
            new HandlerSelectWorktopOptionReq().handle(player.getSession(),new byte[0],req.toByteArray());
            Thread.sleep(250); player.getQuestManager().flushPendingEvents();
            assertEquals(priorOld,player.getPlayerProgress().getCurrentProgress("2201620021"),"duplicate action old counter");
            assertEquals(priorNew,player.getPlayerProgress().getCurrentProgress("2201620022"),"duplicate action new counter");
            System.out.println("WORKTOP_NATIVE config="+config+" var="+instance.getCachedVariables().getOrDefault(variable,0)
                +" progress1="+player.getPlayerProgress().getCurrentProgress("2201620021")
                +" progress2="+player.getPlayerProgress().getCurrentProgress("2201620022"));
        }
        assertEquals(2,player.getPlayerProgress().getCurrentProgress("2201620021"),"two actual native distinct actions");
        for(int i=0;i<100 && second.getState()!=QuestState.QUEST_STATE_FINISHED;i++){player.getQuestManager().flushPendingEvents();Thread.sleep(50);}
        assertEquals(1,player.getPlayerProgress().getCurrentProgress("2201620022"),"exact native second action remapped");
        assertEquals(QuestState.QUEST_STATE_FINISHED,second.getState(),"actual quest condition completion");
        var main=first.getMainQuest();long attempt=main.sumeruWorktopAttempt();
        assertEquals(3,main.sumeruWorktopProofMask());
        assertTrue(waitForStored(player,3,attempt),"proof read from actual Morphia datastore");
        System.out.println("MONGO_PROOF_READBACK mask=3 attempt="+attempt);
        // Explicit invocation of normal rollback code in isolated fixture, not actual client relog.
        assertTrue(first.rewind(false));player.getQuestManager().flushPendingEvents();
        assertEquals(0,main.sumeruWorktopProofMask());
        assertTrue(main.sumeruWorktopAttempt()>attempt);
        assertFalse(main.recordSumeruWorktopProof(attempt,2),"stale admission generation rejected");
        assertTrue(player.getPlayerProgress().getCurrentProgress("2201620022")<=0,"rewind clears mapped progress");
        assertEquals(QuestState.QUEST_STATE_UNFINISHED,first.getState());
        assertNotEquals(QuestState.QUEST_STATE_FINISHED,second.getState());
        assertTrue(waitForStored(player,0,main.sumeruWorktopAttempt()),"cleared proof read from Mongo");
        System.out.println("MONGO_REWIND_READBACK mask=0 attempt="+main.sumeruWorktopAttempt());
    }
    private static boolean waitForStored(emu.grasscutter.game.player.Player player,int mask,long attempt)throws Exception{
        for(int n=0;n<100;n++){
            var stored=emu.grasscutter.database.DatabaseHelper.getAllQuests(player).stream().filter(x->x.getParentQuestId()==3022).findFirst().orElse(null);
            if(stored!=null&&stored.sumeruWorktopProofMask()==mask&&stored.sumeruWorktopAttempt()==attempt)return true;
            Thread.sleep(50);
        }return false;
    }
}
