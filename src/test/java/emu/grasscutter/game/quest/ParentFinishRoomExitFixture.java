package emu.grasscutter.game.quest;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.quest.enums.QuestState;
import emu.grasscutter.net.proto.PersonalSceneJumpReqOuterClass.PersonalSceneJumpReq;
import emu.grasscutter.net.proto.SceneInitFinishReqOuterClass.SceneInitFinishReq;
import emu.grasscutter.net.proto.EnterSceneDoneReqOuterClass.EnterSceneDoneReq;
import emu.grasscutter.net.proto.PostEnterSceneReqOuterClass.PostEnterSceneReq;
import emu.grasscutter.server.packet.recv.*;

/** Server-only seeded actual room exit boundary; never invent a dialogue completion. */
public final class ParentFinishRoomExitFixture {
 static void ack(Player p, StoryWalkPostAuthLoginProbe.RecordingSession s)throws Exception{
  var scene=p.getScene(); int t=p.getEnterSceneToken();
  new HandlerEnterSceneReadyReq().handle(s,new byte[0],new byte[0]);
  new HandlerSceneInitFinishReq().handle(s,new byte[0],SceneInitFinishReq.newBuilder().setEnterSceneToken(t).build().toByteArray());
  new HandlerEnterSceneDoneReq().handle(s,new byte[0],EnterSceneDoneReq.newBuilder().setEnterSceneToken(t).build().toByteArray());
  new HandlerPostEnterSceneReq().handle(s,new byte[0],PostEnterSceneReq.newBuilder().setEnterSceneToken(t).build().toByteArray());
  if(!p.hasAcknowledgedPostEntry(scene,t))throw new IllegalStateException("no real server post-entry acknowledgement");
 }
 static void jump(StoryWalkPostAuthLoginProbe.RecordingSession s,int point)throws Exception{
  new HandlerPersonalSceneJumpReq().handle(s,new byte[0],PersonalSceneJumpReq.newBuilder().setPointId(point).build().toByteArray());
 }
 static void scenario(Player p,StoryWalkPostAuthLoginProbe.RecordingSession s)throws Exception{
  if(p.getSceneId()!=3)throw new IllegalStateException("unexpected origin");
  p.getPosition().set(-2536.753f,275.883f,-4621.155f);
  jump(s,288); if(p.getSceneId()!=1061)throw new IllegalStateException("authored room entry rejected");
  ack(p,s);
  var qm=p.getQuestManager(); var q=qm.addQuest(1203510);
  if(q==null||q.getState()!=QuestState.QUEST_STATE_UNFINISHED||!q.getQuestData().isFinishParent())
   throw new IllegalStateException("missing authored finishParent seed");
  var main=q.getMainQuest();
  if(main.isFinished())throw new IllegalStateException("parent already finished");
  p.getPosition().set(-0.056f,0.2f,12.945f);
  jump(s,0); if(p.getSceneId()!=1061||main.isFinished())throw new IllegalStateException("invalid exit progressed");
  jump(s,1); if(p.getSceneId()!=3)throw new IllegalStateException("authored room exit rejected");
  ack(p,s);
  for(int i=0;i<100&&(q.getState()!=QuestState.QUEST_STATE_FINISHED||!main.isFinished());i++){qm.flushPendingEvents();Thread.sleep(50);}
  if(q.getState()!=QuestState.QUEST_STATE_FINISHED||!main.isFinished())throw new IllegalStateException("actual room exit did not finish parent");
  for(int i=0;i<30;i++){qm.flushPendingEvents();Thread.sleep(30);}
  var child=qm.getQuestById(1203511);
  var later=qm.getQuestById(1203512);
  if(child==null||later==null)throw new IllegalStateException("authored downstream child missing");
  System.out.println("PARENT_ROOM_EXIT mainFinished="+main.isFinished()+" lastRequired="+q.getState()+" child="+child.getState()+" retired="+child.isRetiredWithParent()+" later="+later.getState()+" activeParent="+qm.getActiveMainQuests().contains(main));
  if(qm.getActiveMainQuests().contains(main))throw new IllegalStateException("finished parent remained in active set");
  if(child.getState()==QuestState.QUEST_STATE_FINISHED)throw new IllegalStateException("dialogue was never reported");
  if(child.getState()==QuestState.QUEST_STATE_UNFINISHED&&!child.isRetiredWithParent())
   throw new IllegalStateException("unfinished child was not retired");
  System.out.println("PARENT_ROOM_EXIT_BOUNDARY_PASS");
 }
 public static void main(String[] args){int e=1;try{var b=StoryWalkRealPostAuthBatchFixture.bootFresh();b.runScenario("parent_room_exit_boundary",StoryWalkRealPostAuthBatchFixture.ScenarioScope.SEEDED_MECHANIC,ParentFinishRoomExitFixture::scenario);e=0;}catch(Throwable t){t.printStackTrace();}finally{System.exit(e);}}
}
