package emu.grasscutter.game.quest;
import emu.grasscutter.Grasscutter;
import emu.grasscutter.game.player.Player.SceneLoadState;
import emu.grasscutter.server.packet.recv.*;
import emu.grasscutter.net.proto.SceneInitFinishReqOuterClass.SceneInitFinishReq;
import emu.grasscutter.net.proto.EnterSceneDoneReqOuterClass.EnterSceneDoneReq;
import emu.grasscutter.net.proto.PostEnterSceneReqOuterClass.PostEnterSceneReq;
import java.util.List;
import emu.grasscutter.net.proto.PlayerEnterDungeonReqOuterClass.PlayerEnterDungeonReq;
public final class FontaineLuaBattleRealFixture {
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
   int group=133401161; var scripts=scene.getScriptManager();
   player.getPosition().set(3606.596f,428.202f,4588.310f);
   if(scripts.getGroupInstanceById(group)!=null)throw new IllegalStateException("group already loaded before quest");
   var quest=player.getQuestManager().addQuest(400503);
   if(quest==null||quest.getState()!=emu.grasscutter.game.quest.enums.QuestState.QUEST_STATE_UNFINISHED)throw new IllegalStateException("seeded target did not activate");
   if(quest.getQuestData().getBeginExec().stream().noneMatch(e->e.getType()==emu.grasscutter.game.quest.enums.QuestExec.QUEST_EXEC_REGISTER_DYNAMIC_GROUP&&java.util.Arrays.equals(e.getParam(),new String[]{"3","133401161"})))throw new IllegalStateException("missing exact restored action");
   java.util.List<emu.grasscutter.game.entity.EntityMonster> monsters=java.util.List.of();
   long end=System.nanoTime()+10_000_000_000L;
   while(System.nanoTime()<end){monsters=scene.getEntities().values().stream().filter(e->e instanceof emu.grasscutter.game.entity.EntityMonster&&e.getGroupId()==group&&!e.isDead()).map(e->(emu.grasscutter.game.entity.EntityMonster)e).toList();if(monsters.size()==4)break;Thread.sleep(100);}
   if(!monsters.stream().map(e->e.getConfigId()).collect(java.util.stream.Collectors.toSet()).equals(java.util.Set.of(161001,161002,161003,161008)))throw new IllegalStateException("authored group did not spawn 4 monsters");
   for(int n=0;n<monsters.size();n++){var target=monsters.get(n);if(scene.getEntities().get(target.getId())!=target||target.getGroupId()!=group||target.isDead())throw new IllegalStateException("invalid fixture target");scene.killEntity(target,0);Thread.sleep(250);player.getQuestManager().flushPendingEvents();int progress=player.getPlayerProgress().getCurrentProgress("400503");System.out.println("FONTAINE_NATIVE_DEATH index="+(n+1)+" progress="+progress+" state="+quest.getState());if(n<3&&(progress>0||quest.getState()!=emu.grasscutter.game.quest.enums.QuestState.QUEST_STATE_UNFINISHED))throw new IllegalStateException("partial wave progressed prematurely");}
   end=System.nanoTime()+5_000_000_000L;while(quest.getState()!=emu.grasscutter.game.quest.enums.QuestState.QUEST_STATE_FINISHED&&System.nanoTime()<end){player.getQuestManager().flushPendingEvents();Thread.sleep(100);}
   if(quest.getState()!=emu.grasscutter.game.quest.enums.QuestState.QUEST_STATE_FINISHED||player.getPlayerProgress().getCurrentProgress("400503")!=1)throw new IllegalStateException("native last death failed to progress");
   System.out.println("FONTAINE_LUA_BATTLE_FIXTURE_PASS");
   exit=0;
  } catch(Throwable t) {t.printStackTrace();}
  finally {System.exit(exit);}
 }
}
