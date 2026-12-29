package emu.grasscutter.game.quest;
import emu.grasscutter.Grasscutter;
import emu.grasscutter.game.player.Player.SceneLoadState;
import emu.grasscutter.server.packet.recv.*;
import emu.grasscutter.net.proto.SceneInitFinishReqOuterClass.SceneInitFinishReq;
import emu.grasscutter.net.proto.EnterSceneDoneReqOuterClass.EnterSceneDoneReq;
import emu.grasscutter.net.proto.PostEnterSceneReqOuterClass.PostEnterSceneReq;
import java.util.List;
import emu.grasscutter.net.proto.GadgetInteractReqOuterClass.GadgetInteractReq;
import emu.grasscutter.net.proto.InterOpTypeOuterClass.InterOpType;
import emu.grasscutter.game.entity.EntityGadget;
import emu.grasscutter.game.entity.gadget.GadgetChest;
import emu.grasscutter.net.proto.PlayerEnterDungeonReqOuterClass.PlayerEnterDungeonReq;
public final class NodKraiChestQuestRealFixture {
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
   int group=133607032;var scripts=scene.getScriptManager();
   player.getPosition().set(1567.354f,216.196f,9383.215f);
   var quest=player.getQuestManager().addQuest(600023);
   if(quest==null||quest.getState()!=emu.grasscutter.game.quest.enums.QuestState.QUEST_STATE_UNFINISHED)throw new IllegalStateException("seeded chest quest failed");
   if(quest.getQuestData().getBeginExec().stream().noneMatch(e->e.getType()==emu.grasscutter.game.quest.enums.QuestExec.QUEST_EXEC_REGISTER_DYNAMIC_GROUP&&java.util.Arrays.equals(e.getParam(),new String[]{"3","133607032"})))throw new IllegalStateException("missing exact restored action");
   long end=System.nanoTime()+10_000_000_000L;var e=scene.getEntityByConfigId(32007,group);
   while(e==null&&System.nanoTime()<end){Thread.sleep(100);e=scene.getEntityByConfigId(32007,group);}
   if(!(e instanceof EntityGadget g)||!(g.getContent() instanceof GadgetChest)||g.getGadgetId()!=70210119)throw new IllegalStateException("authored chest unavailable");
   int state=g.getState();var before=loot(player);int beforeFrames=session.writes().size();
   var start=GadgetInteractReq.newBuilder().setGadgetEntityId(g.getId()).setGadgetId(g.getGadgetId()).setOpType(InterOpType.InterOpType_INTER_OP_START).build();
   var finish=GadgetInteractReq.newBuilder().setGadgetEntityId(g.getId()).setGadgetId(g.getGadgetId()).setOpType(InterOpType.InterOpType_INTER_OP_FINISH).build();
   new HandlerGadgetInteractReq().handle(session,new byte[0],start.toByteArray());
   player.getQuestManager().flushPendingEvents();
   if(g.getState()!=state||!before.equals(loot(player))||quest.getState()!=emu.grasscutter.game.quest.enums.QuestState.QUEST_STATE_UNFINISHED)throw new IllegalStateException("START changed loot or completion");
   new HandlerGadgetInteractReq().handle(session,new byte[0],finish.toByteArray());
   end=System.nanoTime()+5_000_000_000L;while(quest.getState()!=emu.grasscutter.game.quest.enums.QuestState.QUEST_STATE_FINISHED&&System.nanoTime()<end){player.getQuestManager().flushPendingEvents();Thread.sleep(100);}
   var after=loot(player);var frames=session.writes();var delta=frames.subList(beforeFrames,frames.size());
   System.out.println("NODKRAI_CHEST_NATIVE beforeState="+state+" afterState="+g.getState()+" progress="+player.getPlayerProgress().getCurrentProgress("600023")+" quest="+quest.getState()+" lootChanged="+!before.equals(after)+" openNotify="+delta.stream().filter(w->w.packetClass().equals("PacketWorldChestOpenNotify")&&w.delivered()).count());
   if(g.getState()!=102||quest.getState()!=emu.grasscutter.game.quest.enums.QuestState.QUEST_STATE_FINISHED||player.getPlayerProgress().getCurrentProgress("600023")!=1)throw new IllegalStateException("native chest opening did not fulfill actual quest");
   if(before.equals(after))throw new IllegalStateException("no observed reward change");
   new HandlerGadgetInteractReq().handle(session,new byte[0],finish.toByteArray()); player.getQuestManager().flushPendingEvents();Thread.sleep(250);
   if(!after.equals(loot(player)))throw new IllegalStateException("repeat chest finish changed rewards");
   System.out.println("NODKRAI_CHEST_QUEST_FIXTURE_PASS duplicateLoot=false");
   exit=0;
  } catch(Throwable t) {t.printStackTrace();}
  finally {System.exit(exit);}
 }
 static java.util.Map<Integer,Long> loot(emu.grasscutter.game.player.Player p){var counts=new java.util.TreeMap<Integer,Long>();p.getInventory().getItems().values().forEach(i->counts.merge(i.getItemId(),(long)i.getCount(),Long::sum));counts.put(-1,(long)p.getPrimogems());counts.put(-2,(long)p.getMora());return counts;}
}
