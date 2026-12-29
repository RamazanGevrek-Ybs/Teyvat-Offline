package emu.grasscutter.game.quest;
import emu.grasscutter.Grasscutter;
import emu.grasscutter.game.player.Player.SceneLoadState;
import emu.grasscutter.server.packet.recv.*;
import emu.grasscutter.net.proto.SceneInitFinishReqOuterClass.SceneInitFinishReq;
import emu.grasscutter.net.proto.EnterSceneDoneReqOuterClass.EnterSceneDoneReq;
import emu.grasscutter.net.proto.PostEnterSceneReqOuterClass.PostEnterSceneReq;
import java.util.List;
import emu.grasscutter.net.proto.PlayerEnterDungeonReqOuterClass.PlayerEnterDungeonReq;
public final class NodKraiRangeRollbackRealFixture {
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
   // Explicit seed of target quest and position in this isolated server only; not natural story.
   int group=133606104; var scripts=scene.getScriptManager();
   player.getPosition().set(1766.035f,222.628f,10426.500f);
   if(scripts.getGroupInstanceById(group)!=null)throw new IllegalStateException("group already loaded before quest");
   var quest=player.getQuestManager().addQuest(600014);
   if(quest==null||quest.getState()!=emu.grasscutter.game.quest.enums.QuestState.QUEST_STATE_UNFINISHED)throw new IllegalStateException("seeded target did not activate");
   if(quest.getQuestData().getBeginExec().stream().noneMatch(e->e.getType()==emu.grasscutter.game.quest.enums.QuestExec.QUEST_EXEC_REGISTER_DYNAMIC_GROUP&&java.util.Arrays.equals(e.getParam(),new String[]{"3","133606104"})))throw new IllegalStateException("missing exact restored action");
   java.util.List<emu.grasscutter.game.entity.EntityMonster> monsters=java.util.List.of();
   long end=System.nanoTime()+10_000_000_000L;
   while(System.nanoTime()<end){monsters=scene.getEntities().values().stream().filter(e->e instanceof emu.grasscutter.game.entity.EntityMonster&&e.getGroupId()==group&&!e.isDead()).map(e->(emu.grasscutter.game.entity.EntityMonster)e).toList();if(monsters.size()==3)break;Thread.sleep(100);}
   if(!monsters.stream().map(e->e.getConfigId()).collect(java.util.stream.Collectors.toSet()).equals(java.util.Set.of(104002,104003,104004)))throw new IllegalStateException("authored group did not spawn 3 monsters");
   var target=monsters.get(0);scene.killEntity(target,0);Thread.sleep(250);player.getQuestManager().flushPendingEvents();
   if(quest.getState()!=emu.grasscutter.game.quest.enums.QuestState.QUEST_STATE_UNFINISHED||player.getPlayerProgress().getCurrentProgress("600014")>0)throw new IllegalStateException("partial death progressed");
   // Move the isolated player from the authored range center to 70m outside; actual periodic
   // quest state check must detect the source-authored radius50, no injected failure event.
   player.getPosition().set(1835.667f,222.485f,10424.930f);
   end=System.nanoTime()+8_000_000_000L;while(quest.getState()==emu.grasscutter.game.quest.enums.QuestState.QUEST_STATE_UNFINISHED&&System.nanoTime()<end){Thread.sleep(200);player.getQuestManager().flushPendingEvents();}
   var predecessor=player.getQuestManager().getQuestById(600028);
   long live=scene.getEntities().values().stream().filter(z->z instanceof emu.grasscutter.game.entity.EntityMonster&&z.getGroupId()==group&&!z.isDead()).count();
   System.out.println("NODKRAI_RANGE_ROLLBACK quest="+quest.getState()+" predecessor="+(predecessor==null?"missing":predecessor.getState())+" living="+live+" progress="+player.getPlayerProgress().getCurrentProgress("600014"));
   if(predecessor==null||predecessor.getState()!=emu.grasscutter.game.quest.enums.QuestState.QUEST_STATE_UNFINISHED||quest.getState()==emu.grasscutter.game.quest.enums.QuestState.QUEST_STATE_FINISHED||live!=0)throw new IllegalStateException("authored failure rollback/unregister incomplete");
   System.out.println("NODKRAI_RANGE_ROLLBACK_PASS");
   exit=0;
  } catch(Throwable t) {t.printStackTrace();}
  finally {System.exit(exit);}
 }
}
