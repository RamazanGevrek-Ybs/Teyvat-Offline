package emu.grasscutter.game.quest;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.quest.enums.QuestState;
import emu.grasscutter.net.proto.PlayerEnterDungeonReqOuterClass.PlayerEnterDungeonReq;
import emu.grasscutter.net.proto.SceneInitFinishReqOuterClass.SceneInitFinishReq;
import emu.grasscutter.net.proto.EnterSceneDoneReqOuterClass.EnterSceneDoneReq;
import emu.grasscutter.net.proto.PostEnterSceneReqOuterClass.PostEnterSceneReq;
import emu.grasscutter.server.packet.recv.*;
public final class SnezhnayaDungeonBatch {
 static void entry(Player p,StoryWalkPostAuthLoginProbe.RecordingSession s,int point,float x,float y,float z,int correct,int wrong)throws Exception{
  final int dungeon=1322;
  var original=p.getScene(); int token=p.getEnterSceneToken();
  if(original.getId()!=3)throw new IllegalStateException("wrong starting scene");
  var q=p.getQuestManager().addQuest(correct);
  var n=p.getQuestManager().addQuest(wrong);
  if(q==null||n==null||q.getState()!=QuestState.QUEST_STATE_UNFINISHED||n.getState()!=QuestState.QUEST_STATE_UNFINISHED)throw new IllegalStateException("fixture seed failed");
  p.getPosition().set(x,y,z);
  new HandlerPlayerEnterDungeonReq().handle(s,new byte[0],PlayerEnterDungeonReq.newBuilder().setPointId(point).setDungeonId(dungeon).build().toByteArray());
  var dest=p.getScene(); int t=p.getEnterSceneToken();
  if(dest==original||t==token||dest.getId()!=20353||dest.getDungeonManager()==null||dest.getDungeonManager().getDungeonData().getId()!=dungeon)throw new IllegalStateException("authored entry rejected");
  new HandlerEnterSceneReadyReq().handle(s,new byte[0],new byte[0]);
  new HandlerSceneInitFinishReq().handle(s,new byte[0],SceneInitFinishReq.newBuilder().setEnterSceneToken(t).build().toByteArray());
  new HandlerEnterSceneDoneReq().handle(s,new byte[0],EnterSceneDoneReq.newBuilder().setEnterSceneToken(t).build().toByteArray());
  new HandlerPostEnterSceneReq().handle(s,new byte[0],PostEnterSceneReq.newBuilder().setEnterSceneToken(t).build().toByteArray());
  if(!p.hasAcknowledgedPostEntry(dest,t))throw new IllegalStateException("post entry not acknowledged");
  for(int i=0;i<80&&q.getState()!=QuestState.QUEST_STATE_FINISHED;i++){p.getQuestManager().flushPendingEvents();Thread.sleep(100);}
  p.getQuestManager().flushPendingEvents();
  System.out.println("SNEZH_DUNGEON_POINT point="+point+" correct="+q.getState()+" wrong="+n.getState());
  if(q.getState()!=QuestState.QUEST_STATE_FINISHED||n.getState()!=QuestState.QUEST_STATE_UNFINISHED)throw new IllegalStateException("point discrimination failed");
 }
 public static void main(String[] args){
  int exit=1;
  try {
   var b=StoryWalkRealPostAuthBatchFixture.bootFresh();
   b.runScenario("snez_point_2025",StoryWalkRealPostAuthBatchFixture.ScenarioScope.SEEDED_MECHANIC,(p,s)->entry(p,s,2025,9761.121f,405.583f,6636.073f,700903,700501));
   b.runScenario("snez_point_2029",StoryWalkRealPostAuthBatchFixture.ScenarioScope.SEEDED_MECHANIC,(p,s)->entry(p,s,2029,9446.801f,372.916f,6606.814f,700501,700903));
   System.out.println("SNEZH_TWO_POINT_BATCH_PASS");exit=0;
  }catch(Throwable e){e.printStackTrace();}
  finally{System.exit(exit);}
 }
}
