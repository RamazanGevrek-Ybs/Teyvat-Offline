package emu.grasscutter.game.quest;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.quest.enums.QuestState;
import emu.grasscutter.net.proto.PersonalSceneJumpReqOuterClass.PersonalSceneJumpReq;
import emu.grasscutter.net.proto.SceneInitFinishReqOuterClass.SceneInitFinishReq;
import emu.grasscutter.net.proto.EnterSceneDoneReqOuterClass.EnterSceneDoneReq;
import emu.grasscutter.net.proto.PostEnterSceneReqOuterClass.PostEnterSceneReq;
import emu.grasscutter.server.packet.recv.*;

public final class Stage5hPackedControls {
 static void presence(Player p,StoryWalkPostAuthLoginProbe.RecordingSession s)throws Exception{
  var q=p.getQuestManager().addQuest(701413);if(q==null||q.getState()!=QuestState.QUEST_STATE_UNFINISHED||p.getSceneId()!=3)throw new IllegalStateException("seed failed");
  int old=p.getEnterSceneToken();p.getPosition().set(9342.3916f,378.482f,6498.5f);
  new HandlerPersonalSceneJumpReq().handle(s,new byte[0],PersonalSceneJumpReq.newBuilder().setPointId(2056).build().toByteArray());
  var dest=p.getScene();int now=p.getEnterSceneToken();if(dest.getId()!=1159||now==old)throw new IllegalStateException("authored entry failed");
  p.getQuestManager().flushPendingEvents();if(q.getState()!=QuestState.QUEST_STATE_UNFINISHED)throw new IllegalStateException("presence early");
  new HandlerEnterSceneReadyReq().handle(s,new byte[0],new byte[0]);
  new HandlerSceneInitFinishReq().handle(s,new byte[0],SceneInitFinishReq.newBuilder().setEnterSceneToken(now).build().toByteArray());
  new HandlerEnterSceneDoneReq().handle(s,new byte[0],EnterSceneDoneReq.newBuilder().setEnterSceneToken(now).build().toByteArray());
  new HandlerPostEnterSceneReq().handle(s,new byte[0],PostEnterSceneReq.newBuilder().setEnterSceneToken(old).build().toByteArray());
  for(int i=0;i<10;i++){p.getQuestManager().flushPendingEvents();Thread.sleep(50);}
  if(q.getState()!=QuestState.QUEST_STATE_UNFINISHED||p.hasAcknowledgedPostEntry(dest,now))throw new IllegalStateException("stale post progressed");
  new HandlerPostEnterSceneReq().handle(s,new byte[0],PostEnterSceneReq.newBuilder().setEnterSceneToken(now).build().toByteArray());
  for(int i=0;i<100&&q.getState()!=QuestState.QUEST_STATE_FINISHED;i++){p.getQuestManager().flushPendingEvents();Thread.sleep(50);}
  if(q.getState()!=QuestState.QUEST_STATE_FINISHED||!p.hasAcknowledgedPostEntry(dest,now))throw new IllegalStateException("valid presence failed");
  System.out.println("PACKED_701413_PRESENCE_PASS");
 }
 public static void main(String[] args){int e=1;try{
 var b=StoryWalkRealPostAuthBatchFixture.bootFresh();
 b.runScenario("snez_point_2029",StoryWalkRealPostAuthBatchFixture.ScenarioScope.SEEDED_MECHANIC,(p,s)->SnezhnayaDungeonBatch.entry(p,s,2029,9446.801f,372.916f,6606.814f,700501,700903));
 b.runScenario("personal_scene_701413",StoryWalkRealPostAuthBatchFixture.ScenarioScope.SEEDED_MECHANIC,Stage5hPackedControls::presence);
 e=0;
 }catch(Throwable t){t.printStackTrace();}finally{System.exit(e);}}
}
