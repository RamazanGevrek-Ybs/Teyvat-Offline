package emu.grasscutter.game.quest;
import emu.grasscutter.Grasscutter;
import emu.grasscutter.game.player.Player.SceneLoadState;
import emu.grasscutter.server.packet.recv.*;
import emu.grasscutter.net.proto.SceneInitFinishReqOuterClass.SceneInitFinishReq;
import emu.grasscutter.net.proto.EnterSceneDoneReqOuterClass.EnterSceneDoneReq;
import emu.grasscutter.net.proto.PostEnterSceneReqOuterClass.PostEnterSceneReq;
import java.util.List;
import emu.grasscutter.net.proto.PlayerEnterDungeonReqOuterClass.PlayerEnterDungeonReq;
public final class NodKraiDungeonEntryRealFixture {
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
   int beforeFrames=session.writes().size();

   var quest=player.getQuestManager().addQuest(600110);
   if(quest==null) throw new IllegalStateException("quest fixture unavailable");
   // Exact authored entry condition: dungeon 1256, point 1632. Let actual handler and
   // actual post-entry dungeon manager queue its completion event.
   if(quest.getState()!=emu.grasscutter.game.quest.enums.QuestState.QUEST_STATE_UNFINISHED)throw new IllegalStateException("quest not active before entry");
   new HandlerPlayerEnterDungeonReq().handle(session,new byte[0],PlayerEnterDungeonReq.newBuilder().setPointId(0).setDungeonId(1256).build().toByteArray());
   if(player.getScene()!=scene||player.getEnterSceneToken()!=token)throw new IllegalStateException("invalid point moved player");
   var point=emu.grasscutter.data.GameData.getScenePointEntryById(3,1632);
   if(point==null||point.getPointData()==null)throw new IllegalStateException("authored point missing");
   // Seeded movement to the authored point, not a natural walk.
   player.getPosition().set(1955.18896f,224.7746f,10557.99023f);
   new HandlerPlayerEnterDungeonReq().handle(session,new byte[0],PlayerEnterDungeonReq.newBuilder().setPointId(1632).setDungeonId(1256).build().toByteArray());
   var destination=player.getScene(); int dungeonToken=player.getEnterSceneToken();
   if(destination==scene||dungeonToken==token||destination.getDungeonManager()==null||destination.getDungeonManager().getDungeonData().getId()!=1256) throw new IllegalStateException("actual dungeon entry rejected");
   new HandlerEnterSceneReadyReq().handle(session,new byte[0],new byte[0]);
   new HandlerSceneInitFinishReq().handle(session,new byte[0],SceneInitFinishReq.newBuilder().setEnterSceneToken(dungeonToken).build().toByteArray());
   new HandlerEnterSceneDoneReq().handle(session,new byte[0],EnterSceneDoneReq.newBuilder().setEnterSceneToken(dungeonToken).build().toByteArray());
   new HandlerPostEnterSceneReq().handle(session,new byte[0],PostEnterSceneReq.newBuilder().setEnterSceneToken(dungeonToken).build().toByteArray());
   if(!player.hasAcknowledgedPostEntry(destination,dungeonToken))throw new IllegalStateException("dungeon scene not acknowledged");
   player.getQuestManager().flushPendingEvents();
   System.out.println("SERVER_DUNGEON_ENTRY_PASS scene="+destination.getId());
   long end=System.nanoTime()+10_000_000_000L;
   while(quest.getState()!=emu.grasscutter.game.quest.enums.QuestState.QUEST_STATE_FINISHED && System.nanoTime()<end){player.getQuestManager().flushPendingEvents();Thread.sleep(100);}
   var all=session.writes();var results=all.subList(beforeFrames,all.size());
   System.out.println("NODKRAI_DUNGEON_EVIDENCE quest="+quest.getState()+" scene="+destination.getId()+" writes="+results.size()+" dungeonRsp="+results.stream().filter(w->w.packetClass().equals("PacketPlayerEnterDungeonRsp")&&w.delivered()).count());
   if(destination.getId()!=20277||quest.getState()!=emu.grasscutter.game.quest.enums.QuestState.QUEST_STATE_FINISHED)throw new IllegalStateException("authored entry condition not fulfilled");
   if(results.stream().filter(w->w.packetClass().equals("PacketPlayerEnterDungeonRsp")&&w.delivered()).count()!=2)throw new IllegalStateException("missing negative/positive responses");
   System.out.println("NODKRAI_DUNGEON_ENTRY_FIXTURE_PASS");
   exit=0;
  } catch(Throwable t) {t.printStackTrace();}
  finally {System.exit(exit);}
 }
}
