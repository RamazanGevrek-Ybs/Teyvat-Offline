package emu.grasscutter.game.quest;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.quest.enums.QuestState;
import emu.grasscutter.net.proto.PersonalSceneJumpReqOuterClass.PersonalSceneJumpReq;
import emu.grasscutter.net.proto.SceneInitFinishReqOuterClass.SceneInitFinishReq;
import emu.grasscutter.net.proto.EnterSceneDoneReqOuterClass.EnterSceneDoneReq;
import emu.grasscutter.net.proto.PostEnterSceneReqOuterClass.PostEnterSceneReq;
import emu.grasscutter.server.packet.recv.*;

/** Actual scene-presence boundary; stale token is previous real scene token in owned test server. */
public final class PersonalScenePresenceFixture {
 static void scenario(Player p, StoryWalkPostAuthLoginProbe.RecordingSession s,int id,boolean stale)throws Exception {
  var q=p.getQuestManager().addQuest(id);
  if(q==null||q.getState()!=QuestState.QUEST_STATE_UNFINISHED||p.getSceneId()!=3)
   throw new IllegalStateException("fixture seed failed");
  int old=p.getEnterSceneToken();
  p.getPosition().set(-367.978f,368.995f,2897.383f);
  new HandlerPersonalSceneJumpReq().handle(s,new byte[0],PersonalSceneJumpReq.newBuilder().setPointId(579).build().toByteArray());
  var dest=p.getScene();int now=p.getEnterSceneToken();
  if(dest.getId()!=1075||now==old)throw new IllegalStateException("authored personal scene failed");
  p.getQuestManager().flushPendingEvents();
  if(q.getState()!=QuestState.QUEST_STATE_UNFINISHED){
    System.out.println("PRESENCE_PRE_POST_ALREADY_PROGRESS id="+id+" state="+q.getState());
    throw new IllegalStateException("presence changed before post-entry");
  }
  if(stale){
   new HandlerPostEnterSceneReq().handle(s,new byte[0],PostEnterSceneReq.newBuilder().setEnterSceneToken(old).build().toByteArray());
   for(int i=0;i<15;i++){p.getQuestManager().flushPendingEvents();Thread.sleep(50);}
   System.out.println("PRESENCE_STALE_CONTROL id="+id+" state="+q.getState()+" postAck="+p.hasAcknowledgedPostEntry(dest,now));
   if(q.getState()!=QuestState.QUEST_STATE_UNFINISHED||p.hasAcknowledgedPostEntry(dest,now))
    throw new IllegalStateException("stale post-entry advanced presence");
  }
  new HandlerEnterSceneReadyReq().handle(s,new byte[0],new byte[0]);
  new HandlerSceneInitFinishReq().handle(s,new byte[0],SceneInitFinishReq.newBuilder().setEnterSceneToken(now).build().toByteArray());
  new HandlerEnterSceneDoneReq().handle(s,new byte[0],EnterSceneDoneReq.newBuilder().setEnterSceneToken(now).build().toByteArray());
  new HandlerPostEnterSceneReq().handle(s,new byte[0],PostEnterSceneReq.newBuilder().setEnterSceneToken(now).build().toByteArray());
  if(!p.hasAcknowledgedPostEntry(dest,now))throw new IllegalStateException("current post-entry not acknowledged");
  for(int i=0;i<100&&q.getState()!=QuestState.QUEST_STATE_FINISHED;i++){p.getQuestManager().flushPendingEvents();Thread.sleep(50);}
  if(q.getState()!=QuestState.QUEST_STATE_FINISHED)throw new IllegalStateException("valid scene presence failed");
  System.out.println("PRESENCE_ACTUAL_PASS id="+id+" staleControl="+stale);
 }
 public static void main(String[] args){
  int e=1;try{var b=StoryWalkRealPostAuthBatchFixture.bootFresh();
   b.runScenario("scene_presence_valid_302903",StoryWalkRealPostAuthBatchFixture.ScenarioScope.SEEDED_MECHANIC,(p,s)->scenario(p,s,302903,false));
   b.runScenario("scene_presence_stale_303103",StoryWalkRealPostAuthBatchFixture.ScenarioScope.SEEDED_MECHANIC,(p,s)->scenario(p,s,303103,true));
   e=0;
  }catch(Throwable t){t.printStackTrace();}finally{System.exit(e);}
 }
}
