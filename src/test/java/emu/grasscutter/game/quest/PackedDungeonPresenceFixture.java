package emu.grasscutter.game.quest;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.quest.enums.QuestState;
import emu.grasscutter.net.proto.PlayerEnterDungeonReqOuterClass.PlayerEnterDungeonReq;
import emu.grasscutter.net.proto.SceneInitFinishReqOuterClass.SceneInitFinishReq;
import emu.grasscutter.net.proto.EnterSceneDoneReqOuterClass.EnterSceneDoneReq;
import emu.grasscutter.net.proto.PostEnterSceneReqOuterClass.PostEnterSceneReq;
import emu.grasscutter.server.packet.recv.*;
public final class PackedDungeonPresenceFixture {
 static void scenario(Player p,StoryWalkPostAuthLoginProbe.RecordingSession s,int id,int point,int dungeon,int scene,float x,float y,float z,boolean batch)throws Exception{
  var qm=p.getQuestManager();var q=qm.addQuest(id);
  if(q==null||q.getState()!=QuestState.QUEST_STATE_UNFINISHED||p.getSceneId()!=3)throw new IllegalStateException("fixture seed failed");
  int old=p.getEnterSceneToken();p.getPosition().set(x,y,z);
  new HandlerPlayerEnterDungeonReq().handle(s,new byte[0],PlayerEnterDungeonReq.newBuilder().setPointId(point).setDungeonId(dungeon).build().toByteArray());
  var dest=p.getScene();int now=p.getEnterSceneToken();
  if(dest.getId()!=scene||now==old||dest.getDungeonManager()==null||dest.getDungeonManager().getDungeonData().getId()!=dungeon)throw new IllegalStateException("authored dungeon entry failed");
  new HandlerEnterSceneReadyReq().handle(s,new byte[0],new byte[0]);
  new HandlerSceneInitFinishReq().handle(s,new byte[0],SceneInitFinishReq.newBuilder().setEnterSceneToken(now).build().toByteArray());
  new HandlerEnterSceneDoneReq().handle(s,new byte[0],EnterSceneDoneReq.newBuilder().setEnterSceneToken(now).build().toByteArray());
  qm.flushPendingEvents();
  if(q.getState()!=QuestState.QUEST_STATE_UNFINISHED||p.hasAcknowledgedPostEntry(dest,now))throw new IllegalStateException("premature after load");
  ReportedScenePresenceFixture.report(s,scene,batch);
  for(int i=0;i<15;i++){qm.flushPendingEvents();Thread.sleep(50);}
  if(q.getState()!=QuestState.QUEST_STATE_UNFINISHED||p.hasAcknowledgedPostEntry(dest,now))throw new IllegalStateException("nonacknowledged report advanced");
  new HandlerPostEnterSceneReq().handle(s,new byte[0],PostEnterSceneReq.newBuilder().setEnterSceneToken(now).build().toByteArray());
  for(int i=0;i<100&&q.getState()!=QuestState.QUEST_STATE_FINISHED;i++){qm.flushPendingEvents();Thread.sleep(50);}
  if(q.getState()!=QuestState.QUEST_STATE_FINISHED||!p.hasAcknowledgedPostEntry(dest,now))throw new IllegalStateException("valid post failed");
  System.out.println("PACKED_DUNGEON_PRESENCE_PASS id="+id+" scene="+scene+" batch="+batch);
 }
 public static void main(String[] args){int e=1;try{var b=StoryWalkRealPostAuthBatchFixture.bootFresh();
 b.runScenario("dungeon_presence_701519",StoryWalkRealPostAuthBatchFixture.ScenarioScope.SEEDED_MECHANIC,(p,s)->scenario(p,s,701519,2165,1342,20375,9666.860f,395.375f,6597.062f,false));
 b.runScenario("dungeon_presence_703101",StoryWalkRealPostAuthBatchFixture.ScenarioScope.SEEDED_MECHANIC,(p,s)->scenario(p,s,703101,2325,1344,20378,9660.963f,395.43f,6579.075f,true));
 e=0;
 }catch(Throwable t){t.printStackTrace();}finally{System.exit(e);}}
}
