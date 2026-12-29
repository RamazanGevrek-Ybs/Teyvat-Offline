package emu.grasscutter.game.quest;
import emu.grasscutter.Grasscutter;
import emu.grasscutter.game.player.Player.SceneLoadState;
import emu.grasscutter.server.packet.recv.*;
import emu.grasscutter.net.proto.SceneInitFinishReqOuterClass.SceneInitFinishReq;
import emu.grasscutter.net.proto.EnterSceneDoneReqOuterClass.EnterSceneDoneReq;
import emu.grasscutter.net.proto.PostEnterSceneReqOuterClass.PostEnterSceneReq;
import java.util.List;
import emu.grasscutter.net.proto.PlayerEnterDungeonReqOuterClass.PlayerEnterDungeonReq;
public final class StoryWalkRealDungeonTrialFixture {
 public static void main(String[] args) {
  int exit=1;
  try {
   String name=Grasscutter.config.databaseInfo.game.collection;
   String reservation=StoryWalkSnapshot.reserveWalkDatabase(name);
   Grasscutter.main(new String[0]);
   var result=StoryWalkPostAuthLoginProbe.run(Grasscutter.getGameServer(),name,reservation);
   var player=result.player(); var session=result.session();
   var scene=player.getScene(); int token=player.getEnterSceneToken();
   if(scene==null||token==0) throw new IllegalStateException("no actual scene token");
   int baseline=session.writes().size();
   new HandlerEnterSceneReadyReq().handle(session,new byte[0],new byte[0]);
   new HandlerSceneInitFinishReq().handle(session,new byte[0],SceneInitFinishReq.newBuilder().setEnterSceneToken(token).build().toByteArray());
   new HandlerEnterSceneDoneReq().handle(session,new byte[0],EnterSceneDoneReq.newBuilder().setEnterSceneToken(token).build().toByteArray());
   new HandlerPostEnterSceneReq().handle(session,new byte[0],PostEnterSceneReq.newBuilder().setEnterSceneToken(token).build().toByteArray());
   var writes=session.writes().subList(baseline,session.writes().size());
   StoryWalkPostAuthLoginProbe.requireOrderedWrites(writes,List.of("PacketEnterScenePeerNotify","PacketEnterSceneReadyRsp","PacketSceneInitFinishRsp","PacketEnterSceneDoneRsp","PacketPostEnterSceneRsp"));
   if(player.getSceneLoadState()!=SceneLoadState.LOADED || !player.hasAcknowledgedPostEntry(scene,token)) throw new IllegalStateException("scene not acknowledged");
   System.out.println("SERVER_SCENE_HANDSHAKE_PASS writes="+writes.size()+" scene="+scene.getId()+" activeTeam="+player.getTeamManager().getActiveTeam().size());
   // This is deliberately a seeded test quest, NOT natural prologue traversal.
   int trialBefore=player.getTeamManager().getTrialAvatars().size();
   int beforeTrialWrites=session.writes().size();
   var quest=player.getQuestManager().addQuest(30602);
   if(quest==null) throw new IllegalStateException("quest fixture unavailable");
   // Exact authored entry condition: dungeon 1001, point 20. Let actual handler and
   // actual post-entry dungeon manager queue its completion event.
   new HandlerPlayerEnterDungeonReq().handle(session,new byte[0],PlayerEnterDungeonReq.newBuilder().setPointId(20).setDungeonId(1001).build().toByteArray());
   var destination=player.getScene(); int dungeonToken=player.getEnterSceneToken();
   if(destination==scene||dungeonToken==token||destination.getDungeonManager()==null||destination.getDungeonManager().getDungeonData().getId()!=1001) throw new IllegalStateException("actual dungeon entry rejected");
   new HandlerEnterSceneReadyReq().handle(session,new byte[0],new byte[0]);
   new HandlerSceneInitFinishReq().handle(session,new byte[0],SceneInitFinishReq.newBuilder().setEnterSceneToken(dungeonToken).build().toByteArray());
   new HandlerEnterSceneDoneReq().handle(session,new byte[0],EnterSceneDoneReq.newBuilder().setEnterSceneToken(dungeonToken).build().toByteArray());
   new HandlerPostEnterSceneReq().handle(session,new byte[0],PostEnterSceneReq.newBuilder().setEnterSceneToken(dungeonToken).build().toByteArray());
   if(!player.hasAcknowledgedPostEntry(destination,dungeonToken))throw new IllegalStateException("dungeon scene not acknowledged");
   player.getQuestManager().flushPendingEvents();
   System.out.println("SERVER_DUNGEON_ENTRY_PASS scene="+destination.getId());
   long end=System.nanoTime()+10_000_000_000L;
   while(player.getTeamManager().getTrialAvatars().size()<=trialBefore && System.nanoTime()<end) Thread.sleep(100);
   var trial=player.getTeamManager().getTrialAvatars();
   var all=session.writes(); var trialWrites=all.subList(beforeTrialWrites,all.size());
   System.out.println("TRIAL_FIXTURE_EVIDENCE state="+quest.getState()+" before="+trialBefore+" after="+trial.size()+" trialIds="+trial.values().stream().map(a->a.getTrialAvatarId()).toList()+" frames="+trialWrites.stream().map(w->w.packetClass()+":"+w.delivered()).toList());
   if(trial.size()<=trialBefore || player.getTeamManager().getActiveTeam().stream().noneMatch(e->trial.containsKey(e.getAvatar().getAvatarId()))) throw new IllegalStateException("actual trial not in active team");
   if(trialWrites.stream().noneMatch(w->w.delivered() && (w.packetClass().contains("Avatar")||w.packetClass().contains("Team")))) throw new IllegalStateException("no actual avatar/team packet");
   System.out.println("SERVER_TRIAL_FIXTURE_PASS");
   exit=0;
  } catch(Throwable t) {t.printStackTrace();}
  finally {System.exit(exit);}
 }
}
