package emu.grasscutter.game.quest;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.quest.enums.QuestState;
import emu.grasscutter.game.quest.enums.QuestContent;
import emu.grasscutter.net.proto.PersonalSceneJumpReqOuterClass.PersonalSceneJumpReq;
import emu.grasscutter.net.proto.SceneInitFinishReqOuterClass.SceneInitFinishReq;
import emu.grasscutter.net.proto.EnterSceneDoneReqOuterClass.EnterSceneDoneReq;
import emu.grasscutter.net.proto.PostEnterSceneReqOuterClass.PostEnterSceneReq;
import emu.grasscutter.net.proto.AddQuestContentProgressReqOuterClass.AddQuestContentProgressReq;
import emu.grasscutter.net.proto.AddQuestContentProgressBatchReq._AddQuestContentProgressBatchReq;
import emu.grasscutter.net.proto.QuestProgressInfo._QuestProgressInfo;
import emu.grasscutter.server.packet.recv.*;

/** Local isolated handler test; no native client or quest state mutation beyond fixture seeding. */
public final class ReportedScenePresenceFixture {
 static boolean singleRejected,batchRejected;
 static void report(StoryWalkPostAuthLoginProbe.RecordingSession s,int scene,boolean batch)throws Exception{
  int type=QuestContent.QUEST_CONTENT_PRESENT_AT_SPECIFIC_SCENE.getValue();
  if(batch)new HandlerAddQuestContentProgressBatchReq().handle(s,new byte[0],_AddQuestContentProgressBatchReq.newBuilder().addProgressInfoList(_QuestProgressInfo.newBuilder().setContentType(type).setParam(scene)).build().toByteArray());
  else new HandlerAddQuestContentProgressReq().handle(s,new byte[0],AddQuestContentProgressReq.newBuilder().setContentType(type).setParam(scene).build().toByteArray());
 }
 static void scenario(Player p,StoryWalkPostAuthLoginProbe.RecordingSession s,int id,boolean batch)throws Exception{
  var qm=p.getQuestManager();var q=qm.addQuest(id);
  if(q==null||q.getState()!=QuestState.QUEST_STATE_UNFINISHED||p.getSceneId()!=3)throw new IllegalStateException("fixture seed failed");
  int old=p.getEnterSceneToken();p.getPosition().set(-367.978f,368.995f,2897.383f);
  new HandlerPersonalSceneJumpReq().handle(s,new byte[0],PersonalSceneJumpReq.newBuilder().setPointId(579).build().toByteArray());
  var dest=p.getScene();int now=p.getEnterSceneToken();if(dest.getId()!=1075||now==old)throw new IllegalStateException("authored transition failed");
  qm.flushPendingEvents();if(q.getState()!=QuestState.QUEST_STATE_UNFINISHED)throw new IllegalStateException("already finished");
  report(s,3,batch);
  for(int i=0;i<10;i++){qm.flushPendingEvents();Thread.sleep(50);}
  if(q.getState()!=QuestState.QUEST_STATE_UNFINISHED)throw new IllegalStateException("wrong scene advanced");
  report(s,1075,batch);
  for(int i=0;i<10;i++){qm.flushPendingEvents();Thread.sleep(50);}
  boolean rejected=q.getState()==QuestState.QUEST_STATE_UNFINISHED&&!p.hasAcknowledgedPostEntry(dest,now);
  if(batch)batchRejected=rejected;else singleRejected=rejected;
  System.out.println("REPORTED_EARLY_PRESENCE batch="+batch+" state="+q.getState()+" ack="+p.hasAcknowledgedPostEntry(dest,now)+" rejected="+rejected);
  new HandlerEnterSceneReadyReq().handle(s,new byte[0],new byte[0]);
  new HandlerSceneInitFinishReq().handle(s,new byte[0],SceneInitFinishReq.newBuilder().setEnterSceneToken(now).build().toByteArray());
  new HandlerEnterSceneDoneReq().handle(s,new byte[0],EnterSceneDoneReq.newBuilder().setEnterSceneToken(now).build().toByteArray());
  new HandlerPostEnterSceneReq().handle(s,new byte[0],PostEnterSceneReq.newBuilder().setEnterSceneToken(now).build().toByteArray());
  for(int i=0;i<100&&q.getState()!=QuestState.QUEST_STATE_FINISHED;i++){qm.flushPendingEvents();Thread.sleep(50);}
  if(q.getState()!=QuestState.QUEST_STATE_FINISHED||!p.hasAcknowledgedPostEntry(dest,now))throw new IllegalStateException("valid scene post failed");
  System.out.println("REPORTED_VALID_POST batch="+batch+" state="+q.getState());
 }
 public static void main(String[] args){int e=1;try{var b=StoryWalkRealPostAuthBatchFixture.bootFresh();
 b.runScenario("single_report_303103",StoryWalkRealPostAuthBatchFixture.ScenarioScope.SEEDED_MECHANIC,(p,s)->scenario(p,s,303103,false));
 b.runScenario("batch_report_302903",StoryWalkRealPostAuthBatchFixture.ScenarioScope.SEEDED_MECHANIC,(p,s)->scenario(p,s,302903,true));
 if(singleRejected&&batchRejected)e=0;else System.out.println("REPORTED_PRESENCE_NEGATIVE_CONTROLS_FAILED");
 }catch(Throwable t){t.printStackTrace();}finally{System.exit(e);}}
}
