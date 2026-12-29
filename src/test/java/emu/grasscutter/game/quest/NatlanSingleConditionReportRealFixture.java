package emu.grasscutter.game.quest;
import emu.grasscutter.Grasscutter;
import emu.grasscutter.game.player.Player.SceneLoadState;
import emu.grasscutter.server.packet.recv.*;
import emu.grasscutter.net.proto.SceneInitFinishReqOuterClass.SceneInitFinishReq;
import emu.grasscutter.net.proto.EnterSceneDoneReqOuterClass.EnterSceneDoneReq;
import emu.grasscutter.net.proto.PostEnterSceneReqOuterClass.PostEnterSceneReq;
import java.util.List;
import emu.grasscutter.net.proto.AddQuestContentProgressReqOuterClass.AddQuestContentProgressReq;
import emu.grasscutter.game.quest.enums.QuestContent;
import emu.grasscutter.net.proto.PlayerEnterDungeonReqOuterClass.PlayerEnterDungeonReq;
public final class NatlanSingleConditionReportRealFixture {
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

   var quest=player.getQuestManager().addQuest(500209);
   if(quest==null) throw new IllegalStateException("quest fixture unavailable");
   var conds=quest.getQuestData().getFinishCond();if(conds.size()!=1||!java.util.Arrays.equals(conds.get(0).getParam(),new int[]{1213,1338}))throw new IllegalStateException("not exact single-condition fixture");
   System.out.println("SINGLE_AUTHORED_CONDITION 1213/1338");
   // Exact authored entry condition: dungeon 1213, expected point 1338, tested wrong valid point 1307. Let actual handler and
   // actual post-entry dungeon manager queue its completion event.
   if(quest.getState()!=emu.grasscutter.game.quest.enums.QuestState.QUEST_STATE_UNFINISHED)throw new IllegalStateException("quest not active before entry");
   var report=AddQuestContentProgressReq.newBuilder().setContentType(QuestContent.QUEST_CONTENT_ENTER_DUNGEON.getValue()).setParam(1213).build();
   // Negative admission control: no authoritative current dungeon exists yet.
   new HandlerAddQuestContentProgressReq().handle(session,new byte[0],report.toByteArray());
   player.getQuestManager().flushPendingEvents();
   if(quest.getState()!=emu.grasscutter.game.quest.enums.QuestState.QUEST_STATE_UNFINISHED)throw new IllegalStateException("unbound client report progressed without dungeon");
   System.out.println("NATLAN_OPEN_WORLD_REPORT_REJECTED");
   new HandlerPlayerEnterDungeonReq().handle(session,new byte[0],PlayerEnterDungeonReq.newBuilder().setPointId(0).setDungeonId(1213).build().toByteArray());
   if(player.getScene()!=scene||player.getEnterSceneToken()!=token)throw new IllegalStateException("invalid point moved player");
   boolean correct="1".equals(System.getenv("TEYVAT_NATLAN_CORRECT")); int tested=correct?1338:1307;
   var point=emu.grasscutter.data.GameData.getScenePointEntryById(3,tested);
   if(point==null||point.getPointData()==null)throw new IllegalStateException("authored point missing");
   // Seeded movement to the authored point, not a natural walk.
   if(correct)player.getPosition().set(-2772.48999f,207f,8932.79199f);else player.getPosition().set(-1875.19397f,54.16769f,9072.4834f);
   new HandlerPlayerEnterDungeonReq().handle(session,new byte[0],PlayerEnterDungeonReq.newBuilder().setPointId(tested).setDungeonId(1213).build().toByteArray());
   var destination=player.getScene(); int dungeonToken=player.getEnterSceneToken();
   if(destination==scene||dungeonToken==token||destination.getDungeonManager()==null||destination.getDungeonManager().getDungeonData().getId()!=1213) throw new IllegalStateException("actual dungeon entry rejected");
   new HandlerEnterSceneReadyReq().handle(session,new byte[0],new byte[0]);
   new HandlerSceneInitFinishReq().handle(session,new byte[0],SceneInitFinishReq.newBuilder().setEnterSceneToken(dungeonToken).build().toByteArray());
   new HandlerEnterSceneDoneReq().handle(session,new byte[0],EnterSceneDoneReq.newBuilder().setEnterSceneToken(dungeonToken).build().toByteArray());
   new HandlerPostEnterSceneReq().handle(session,new byte[0],PostEnterSceneReq.newBuilder().setEnterSceneToken(dungeonToken).build().toByteArray());
   if(!player.hasAcknowledgedPostEntry(destination,dungeonToken))throw new IllegalStateException("dungeon scene not acknowledged");
   player.getQuestManager().flushPendingEvents();
   System.out.println("SERVER_DUNGEON_ENTRY_PASS scene="+destination.getId());
   long end=System.nanoTime()+10_000_000_000L;
   player.getQuestManager().flushPendingEvents();Thread.sleep(500);player.getQuestManager().flushPendingEvents();
   var all=session.writes();var results=all.subList(beforeFrames,all.size());
   System.out.println("NATLAN_POINT_EVIDENCE quest="+quest.getState()+" scene="+destination.getId()+" writes="+results.size()+" dungeonRsp="+results.stream().filter(w->w.packetClass().equals("PacketPlayerEnterDungeonRsp")&&w.delivered()).count());
   System.out.println("NATLAN_POINT prevPoint="+destination.getPrevScenePoint()+" expected1338 actual="+tested+" state="+quest.getState());
   if(destination.getId()!=20227||destination.getPrevScenePoint()!=tested)throw new IllegalStateException("wrong valid point fixture did not reach actual dungeon");
   if(quest.getState()!=(correct?emu.grasscutter.game.quest.enums.QuestState.QUEST_STATE_FINISHED:emu.grasscutter.game.quest.enums.QuestState.QUEST_STATE_UNFINISHED))throw new IllegalStateException(correct?"correct point not fulfilled":"wrong valid point incorrectly fulfills quest");
   // Same client report after actual scene post-entry: must inherit actual point, not guessed.
   new HandlerAddQuestContentProgressReq().handle(session,new byte[0],report.toByteArray());
   player.getQuestManager().flushPendingEvents();
   if(quest.getState()!=(correct?emu.grasscutter.game.quest.enums.QuestState.QUEST_STATE_FINISHED:emu.grasscutter.game.quest.enums.QuestState.QUEST_STATE_UNFINISHED))throw new IllegalStateException("client duplicate bypassed actual point");
   var afterReport=session.writes();
   if(afterReport.stream().filter(w->w.packetClass().equals("PacketAddQuestContentProgressRsp")&&w.delivered()).count()!=2)throw new IllegalStateException("missing report responses");
   System.out.println("NATLAN_IN_DUNGEON_REPORT_BOUND_TO_ACTUAL_POINT");
   if(results.stream().filter(w->w.packetClass().equals("PacketPlayerEnterDungeonRsp")&&w.delivered()).count()!=2)throw new IllegalStateException("missing negative/positive responses");
   System.out.println("NATLAN_POINT_EXPECTATION_PASS");
   exit=0;
  } catch(Throwable t) {t.printStackTrace();}
  finally {System.exit(exit);}
 }
}
