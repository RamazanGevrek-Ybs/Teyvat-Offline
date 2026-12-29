package emu.grasscutter.game.quest;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.entity.EntityMonster;
import emu.grasscutter.game.entity.EntityGadget;
import emu.grasscutter.game.entity.gadget.GadgetWorktop;
import emu.grasscutter.game.quest.enums.QuestState;
import emu.grasscutter.game.quest.enums.QuestExec;
import emu.grasscutter.net.proto.SelectWorktopOptionReqOuterClass.SelectWorktopOptionReq;
import emu.grasscutter.server.packet.recv.HandlerSelectWorktopOptionReq;
import java.util.List;
import java.util.Set;
import java.util.Arrays;
public final class NodKraiSeededMechanicsBatch {
 static void battle(Player player,StoryWalkPostAuthLoginProbe.RecordingSession session)throws Exception {
  var scene=player.getScene();int group=133509164;
  player.getPosition().set(-1204.858f,258.806f,9244.420f);
  if(scene.getScriptManager().getGroupInstanceById(group)!=null)throw new IllegalStateException("group already loaded");
  var q=player.getQuestManager().addQuest(600509);
  if(q==null||q.getState()!=QuestState.QUEST_STATE_UNFINISHED)throw new IllegalStateException("seed quest not active");
  if(q.getQuestData().getBeginExec().stream().noneMatch(e->e.getType()==QuestExec.QUEST_EXEC_REGISTER_DYNAMIC_GROUP&&Arrays.equals(e.getParam(),new String[]{"3","133509164"})))throw new IllegalStateException("source restored group not present");
  List<EntityMonster> monsters=List.of();
  for(int k=0;k<100;k++){monsters=scene.getEntities().values().stream().filter(e->e instanceof EntityMonster&&e.getGroupId()==group&&!e.isDead()).map(e->(EntityMonster)e).toList();if(monsters.size()==2)break;Thread.sleep(100);}
  if(!monsters.stream().map(EntityMonster::getConfigId).collect(java.util.stream.Collectors.toSet()).equals(Set.of(164001,164002)))throw new IllegalStateException("authored group not exact");
  for(int n=0;n<2;n++){var e=monsters.get(n);if(e.isDead()||scene.getEntities().get(e.getId())!=e)throw new IllegalStateException("invalid fixture target");scene.killEntity(e,0);Thread.sleep(200);player.getQuestManager().flushPendingEvents();if(n==0&&(q.getState()!=QuestState.QUEST_STATE_UNFINISHED||player.getPlayerProgress().getCurrentProgress("600509")>0))throw new IllegalStateException("partial death progressed");}
  for(int i=0;i<50&&q.getState()!=QuestState.QUEST_STATE_FINISHED;i++){player.getQuestManager().flushPendingEvents();Thread.sleep(100);}
  if(q.getState()!=QuestState.QUEST_STATE_FINISHED||player.getPlayerProgress().getCurrentProgress("600509")!=1)throw new IllegalStateException("last death did not supply progress");
  System.out.println("BATCH_NODKRAI_BATTLE_PASS seed=600509 partial=1 terminal=1");
 }
 static void worktop(Player player,StoryWalkPostAuthLoginProbe.RecordingSession session)throws Exception {
  var scene=player.getScene();int group=133606255;
  player.getPosition().set(1906.059f,200.287f,10898.120f);
  var q=player.getQuestManager().addQuest(602020);
  if(q==null||q.getState()!=QuestState.QUEST_STATE_UNFINISHED)throw new IllegalStateException("seed quest not active");
  var e=scene.getEntityByConfigId(255001,group);
  for(int k=0;k<100&&e==null;k++){scene.checkGroups();Thread.sleep(50);e=scene.getEntityByConfigId(255001,group);}
  if(!(e instanceof EntityGadget gadget)||!(gadget.getContent() instanceof GadgetWorktop w)||!w.getWorktopOptions().contains(10055002))throw new IllegalStateException("native source option missing");
  new HandlerSelectWorktopOptionReq().handle(session,new byte[0],SelectWorktopOptionReq.newBuilder().setGadgetEntityId(e.getId()).setOptionId(10055003).build().toByteArray());
  player.getQuestManager().flushPendingEvents();if(q.getState()!=QuestState.QUEST_STATE_UNFINISHED)throw new IllegalStateException("unavailable option progressed");
  new HandlerSelectWorktopOptionReq().handle(session,new byte[0],SelectWorktopOptionReq.newBuilder().setGadgetEntityId(e.getId()).setOptionId(10055002).build().toByteArray());
  for(int k=0;k<100&&q.getState()!=QuestState.QUEST_STATE_FINISHED;k++){player.getQuestManager().flushPendingEvents();Thread.sleep(50);}
  if(q.getState()!=QuestState.QUEST_STATE_FINISHED||player.getPlayerProgress().getCurrentProgress("Q602020_Finish")!=1)throw new IllegalStateException("native worktop not completed");
  System.out.println("BATCH_NODKRAI_WORKTOP_PASS seed=602020 wrongOptionRejected");
 }
 public static void main(String[] args){
  int exit=1;
  try{
   var batch=StoryWalkRealPostAuthBatchFixture.bootFresh();
   batch.runScenario("nod_battle_600509",StoryWalkRealPostAuthBatchFixture.ScenarioScope.SEEDED_MECHANIC,NodKraiSeededMechanicsBatch::battle);
   batch.runScenario("nod_worktop_602020",StoryWalkRealPostAuthBatchFixture.ScenarioScope.SEEDED_MECHANIC,NodKraiSeededMechanicsBatch::worktop);
   System.out.println("BATCH_TWO_DISTINCT_ACTUAL_MECHANICS_PASS");
   exit=0;
  }catch(Throwable e){e.printStackTrace();}
  finally{System.exit(exit);}
 }
}
