package emu.grasscutter.game.quest;

import emu.grasscutter.game.entity.EntityGadget;
import emu.grasscutter.game.entity.gadget.GadgetWorktop;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.quest.enums.QuestState;
import emu.grasscutter.net.proto.PersonalSceneJumpReqOuterClass.PersonalSceneJumpReq;
import emu.grasscutter.net.proto.PlayerEnterDungeonReqOuterClass.PlayerEnterDungeonReq;
import emu.grasscutter.net.proto.SceneInitFinishReqOuterClass.SceneInitFinishReq;
import emu.grasscutter.net.proto.EnterSceneDoneReqOuterClass.EnterSceneDoneReq;
import emu.grasscutter.net.proto.PostEnterSceneReqOuterClass.PostEnterSceneReq;
import emu.grasscutter.net.proto.SelectWorktopOptionReqOuterClass.SelectWorktopOptionReq;
import emu.grasscutter.server.packet.recv.*;

/** Prepared server-only seeded fixture. Never supplies client plot completion or forces quest state. */
public final class SnezhnayaRepeatedWorktopChain {
    private static void acknowledge(Player p, StoryWalkPostAuthLoginProbe.RecordingSession s) throws Exception {
        var scene = p.getScene();
        int t = p.getEnterSceneToken();
        new HandlerEnterSceneReadyReq().handle(s, new byte[0], new byte[0]);
        new HandlerSceneInitFinishReq().handle(s, new byte[0],
                SceneInitFinishReq.newBuilder().setEnterSceneToken(t).build().toByteArray());
        new HandlerEnterSceneDoneReq().handle(s, new byte[0],
                EnterSceneDoneReq.newBuilder().setEnterSceneToken(t).build().toByteArray());
        new HandlerPostEnterSceneReq().handle(s, new byte[0],
                PostEnterSceneReq.newBuilder().setEnterSceneToken(t).build().toByteArray());
        if (!p.hasAcknowledgedPostEntry(scene, t)) throw new IllegalStateException("no post entry authority");
    }
    private static GameQuest quest(Player p, int id) {
        return p.getQuestManager().getQuestById(id);
    }
    private static boolean state(Player p, int id, QuestState expected) {
        var q = quest(p, id);
        return q != null && q.getState() == expected;
    }
    private static void finished(Player p, int id, String key) throws Exception {
        for (int i=0; i<100 && !state(p,id,QuestState.QUEST_STATE_FINISHED); i++) {
            p.getQuestManager().flushPendingEvents(); Thread.sleep(50);
        }
        if (!state(p,id,QuestState.QUEST_STATE_FINISHED))
            throw new IllegalStateException("native event did not complete "+id);
        if (key!=null && p.getPlayerProgress().getCurrentProgress(key)!=1)
            throw new IllegalStateException("unexpected progress for "+id);
    }
    private static EntityGadget worktop(Player p, int config, int option, float x,float y,float z) throws Exception {
        var scene=p.getScene();
        p.getPosition().set(x,y,z); // test fixture position, not proof of actual movement
        var e=scene.getEntityByConfigId(config,220373008);
        for (int k=0;k<100 && e==null;k++) {
            scene.checkGroups(); Thread.sleep(50);
            e=scene.getEntityByConfigId(config,220373008);
        }
        if (!(e instanceof EntityGadget g) || !(g.getContent() instanceof GadgetWorktop w)
                || !w.getWorktopOptions().contains(option))
            throw new IllegalStateException("native source worktop unavailable "+config);
        return g;
    }
    private static void select(StoryWalkPostAuthLoginProbe.RecordingSession s,EntityGadget g,int option)throws Exception{
        new HandlerSelectWorktopOptionReq().handle(s,new byte[0],
                SelectWorktopOptionReq.newBuilder().setGadgetEntityId(g.getId()).setOptionId(option).build().toByteArray());
    }
    private static void scenario(Player p,StoryWalkPostAuthLoginProbe.RecordingSession s)throws Exception{
        var original=p.getScene(); int token=p.getEnterSceneToken();
        // Negative control then actual authored personal scene point.
        new HandlerPersonalSceneJumpReq().handle(s,new byte[0],
                PersonalSceneJumpReq.newBuilder().setPointId(0).build().toByteArray());
        if(p.getScene()!=original||p.getEnterSceneToken()!=token)throw new IllegalStateException("invalid jump moved player");
        p.getPosition().set(9594.56f,397.568f,6550.878f);
        new HandlerPersonalSceneJumpReq().handle(s,new byte[0],
                PersonalSceneJumpReq.newBuilder().setPointId(2207).build().toByteArray());
        if(p.getScene().getId()!=1163)throw new IllegalStateException("personal scene jump rejected");
        acknowledge(p,s);
        p.getPosition().set(414.520f,2.867f,-363.613f);
        new HandlerPlayerEnterDungeonReq().handle(s,new byte[0],
                PlayerEnterDungeonReq.newBuilder().setPointId(3).setDungeonId(1341).build().toByteArray());
        if(p.getScene().getId()!=20373||p.getScene().getDungeonManager()==null||
           p.getScene().getDungeonManager().getDungeonData().getId()!=1341)
            throw new IllegalStateException("authored chained dungeon entry rejected");
        acknowledge(p,s);
        System.out.println("PERSONAL_JUMP_DUNGEON_ENTER_PASS");

        // Begin with one explicitly seeded step; no artificial successor admission.
        var q=p.getQuestManager().addQuest(701730);
        if(q==null || q.getState()!=QuestState.QUEST_STATE_UNFINISHED)
            throw new IllegalStateException("seed failure");
        var g=worktop(p,8081,10113004,433.759f,198.863f,763.192f);
        select(s,g,10113003); p.getQuestManager().flushPendingEvents();
        if(!state(p,701730,QuestState.QUEST_STATE_UNFINISHED))
            throw new IllegalStateException("unavailable option progressed");
        select(s,g,10113004); finished(p,701730,"Q701730");
        for(int k=0;k<80&&!state(p,701727,QuestState.QUEST_STATE_UNFINISHED);k++){
            if(state(p,701727,QuestState.QUEST_STATE_FINISHED))
                throw new IllegalStateException("one action incorrectly finished successor");
            p.getQuestManager().flushPendingEvents(); Thread.sleep(50);
        }
        if(!state(p,701727,QuestState.QUEST_STATE_UNFINISHED) ||
            p.getPlayerProgress().getCurrentProgress("Q701727")>0)
            throw new IllegalStateException("successor failed fresh admission/early progress");
        g=worktop(p,8081,10113004,433.759f,198.863f,763.192f);
        select(s,g,10113004); finished(p,701727,"Q701727");
        for(int k=0;k<80&&!state(p,701735,QuestState.QUEST_STATE_UNFINISHED);k++){
            if(state(p,701735,QuestState.QUEST_STATE_FINISHED))
                throw new IllegalStateException("second action incorrectly finished distinct successor");
            p.getQuestManager().flushPendingEvents(); Thread.sleep(50);
        }
        if(!state(p,701735,QuestState.QUEST_STATE_UNFINISHED))
            throw new IllegalStateException("third step not naturally admitted");
        var second=worktop(p,8125,10113005,445.918f,198.272f,782.788f);
        select(s,second,10113004);p.getQuestManager().flushPendingEvents();
        if(!state(p,701735,QuestState.QUEST_STATE_UNFINISHED))
            throw new IllegalStateException("wrong option progressed third");
        select(s,second,10113005);finished(p,701735,"Q701735");
        if(((GadgetWorktop)second.getContent()).getWorktopOptions().contains(10113005))
            throw new IllegalStateException("authored option deletion not observed");
        System.out.println("REPEATED_WORKTOP_CHAIN_PASS 701730 701727 701735");
    }
    public static void main(String[] args){
        int code=1;
        try{
            var b=StoryWalkRealPostAuthBatchFixture.bootFresh();
            b.runScenario("snez_repeated_worktop",StoryWalkRealPostAuthBatchFixture.ScenarioScope.SEEDED_MECHANIC,
                    SnezhnayaRepeatedWorktopChain::scenario);
            code=0;
        }catch(Throwable t){t.printStackTrace();}
        finally{System.exit(code);}
    }
}
