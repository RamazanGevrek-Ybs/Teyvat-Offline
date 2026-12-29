package emu.grasscutter.game.quest;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.quest.enums.QuestState;
import emu.grasscutter.net.proto.PersonalSceneJumpReqOuterClass.PersonalSceneJumpReq;
import emu.grasscutter.net.proto.SceneInitFinishReqOuterClass.SceneInitFinishReq;
import emu.grasscutter.net.proto.EnterSceneDoneReqOuterClass.EnterSceneDoneReq;
import emu.grasscutter.net.proto.PostEnterSceneReqOuterClass.PostEnterSceneReq;
import emu.grasscutter.server.packet.recv.*;

/** Actual scene-presence boundary; stale token is previous real scene token in owned test server. */
public final class SceneHandshakeAuthorityFixture {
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
  var initial=p.getSceneLoadState();
  new HandlerEnterSceneReadyReq().handle(s,new byte[0],new byte[0]);
  new HandlerSceneInitFinishReq().handle(s,new byte[0],SceneInitFinishReq.newBuilder().setEnterSceneToken(old).build().toByteArray());
  boolean staleInit=p.getSceneLoadState()==initial;
  System.out.println("HANDSHAKE_STALE_INIT state="+p.getSceneLoadState()+" rejected="+staleInit);
  new HandlerSceneInitFinishReq().handle(s,new byte[0],SceneInitFinishReq.newBuilder().setEnterSceneToken(now).build().toByteArray());
  if(p.getSceneLoadState()!=Player.SceneLoadState.INIT)throw new IllegalStateException("valid init failed");
  new HandlerEnterSceneDoneReq().handle(s,new byte[0],EnterSceneDoneReq.newBuilder().setEnterSceneToken(old).build().toByteArray());
  boolean staleDone=p.getSceneLoadState()==Player.SceneLoadState.INIT;
  System.out.println("HANDSHAKE_STALE_DONE state="+p.getSceneLoadState()+" rejected="+staleDone);
  new HandlerEnterSceneDoneReq().handle(s,new byte[0],EnterSceneDoneReq.newBuilder().setEnterSceneToken(now).build().toByteArray());
  if(p.getSceneLoadState()!=Player.SceneLoadState.LOADED)throw new IllegalStateException("valid done failed");
  new HandlerSceneInitFinishReq().handle(s,new byte[0],SceneInitFinishReq.newBuilder().setEnterSceneToken(old).build().toByteArray());
  boolean staleRewind=p.getSceneLoadState()==Player.SceneLoadState.LOADED;
  System.out.println("HANDSHAKE_STALE_REWIND state="+p.getSceneLoadState()+" rejected="+staleRewind);
  if(!staleRewind){new HandlerSceneInitFinishReq().handle(s,new byte[0],SceneInitFinishReq.newBuilder().setEnterSceneToken(now).build().toByteArray());new HandlerEnterSceneDoneReq().handle(s,new byte[0],EnterSceneDoneReq.newBuilder().setEnterSceneToken(now).build().toByteArray());}
  new HandlerPostEnterSceneReq().handle(s,new byte[0],PostEnterSceneReq.newBuilder().setEnterSceneToken(now).build().toByteArray());
  if(!p.hasAcknowledgedPostEntry(dest,now))throw new IllegalStateException("current post-entry not acknowledged");
  for(int i=0;i<100&&q.getState()!=QuestState.QUEST_STATE_FINISHED;i++){p.getQuestManager().flushPendingEvents();Thread.sleep(50);}
  if(q.getState()!=QuestState.QUEST_STATE_FINISHED)throw new IllegalStateException("valid scene presence failed");
  System.out.println("HANDSHAKE_VALID_ENTRY id="+id+" staleControl="+stale);
  if(!(staleInit&&staleDone&&staleRewind))throw new IllegalStateException("scene handshake authority failed");
 }
 public static void main(String[] args){
  int e=1;try{var b=StoryWalkRealPostAuthBatchFixture.bootFresh();
   b.runScenario("scene_presence_stale_303103",StoryWalkRealPostAuthBatchFixture.ScenarioScope.SEEDED_MECHANIC,(p,s)->scenario(p,s,303103,true));
   e=0;
  }catch(Throwable t){t.printStackTrace();}finally{System.exit(e);}
 }
}
