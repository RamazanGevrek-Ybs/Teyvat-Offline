package emu.grasscutter.game.quest;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.quest.enums.QuestState;
import emu.grasscutter.game.entity.EntityGadget;
import emu.grasscutter.game.entity.gadget.GadgetWorktop;
import emu.grasscutter.net.proto.SelectWorktopOptionReqOuterClass.SelectWorktopOptionReq;
import emu.grasscutter.server.packet.recv.HandlerSelectWorktopOptionReq;

/** Source-authored cross-parent event: seed only quest states and position, no direct global-variable or Lua calls. */
public final class AuthoredGlobalWorktopFixture {
 static void scenario(Player p,StoryWalkPostAuthLoginProbe.RecordingSession s)throws Exception{
  var qm=p.getQuestManager();var scene=p.getScene();if(scene.getId()!=3)throw new IllegalStateException("wrong scene");
  var a=qm.addQuest(703014);var b=qm.addQuest(7713436);
  if(a==null||b==null||a.getState()!=QuestState.QUEST_STATE_UNFINISHED||b.getState()!=QuestState.QUEST_STATE_UNFINISHED)throw new IllegalStateException("seed invalid");
  p.getPosition().set(9667.204f,-321.225f,4286.116f);
  final int group=133721003,id=3070,option=10119007;
  emu.grasscutter.game.entity.GameEntity e=null;
  for(int i=0;i<140&&e==null;i++){Thread.sleep(100);e=scene.getEntityByConfigId(id,group);}
  System.out.println("GLOBAL_WORKTOP_GROUP visible="+scene.getPlayerActiveGroups(p).contains(group)+" loaded="+(scene.getScriptManager().getGroupInstanceById(group)!=null)+" entity="+(e!=null));
  if(!(e instanceof EntityGadget g)||!(g.getContent() instanceof GadgetWorktop w)||!w.getWorktopOptions().contains(option))throw new IllegalStateException("authored worktop unavailable");
  qm.flushPendingEvents();
  if(qm.getQuestGlobalVarValue(703001)!=0||a.getState()!=QuestState.QUEST_STATE_UNFINISHED||b.getState()!=QuestState.QUEST_STATE_UNFINISHED)throw new IllegalStateException("premature cross-parent progress");
  new HandlerSelectWorktopOptionReq().handle(s,new byte[0],SelectWorktopOptionReq.newBuilder().setGadgetEntityId(e.getId()).setOptionId(option+1).build().toByteArray());
  qm.flushPendingEvents();
  if(qm.getQuestGlobalVarValue(703001)!=0||a.getState()!=QuestState.QUEST_STATE_UNFINISHED||b.getState()!=QuestState.QUEST_STATE_UNFINISHED)throw new IllegalStateException("wrong option progressed");
  new HandlerSelectWorktopOptionReq().handle(s,new byte[0],SelectWorktopOptionReq.newBuilder().setGadgetEntityId(e.getId()).setOptionId(option).build().toByteArray());
  for(int i=0;i<100&&(a.getState()!=QuestState.QUEST_STATE_FINISHED||b.getState()!=QuestState.QUEST_STATE_FINISHED);i++){qm.flushPendingEvents();Thread.sleep(50);}
  System.out.println("GLOBAL_WORKTOP_RESULT producer="+b.getState()+" consumer="+a.getState()+" value="+qm.getQuestGlobalVarValue(703001)+" progress="+p.getPlayerProgress().getCurrentProgress("Q7713436")+" optionRemaining="+w.getWorktopOptions().contains(option));
  if(a.getState()!=QuestState.QUEST_STATE_FINISHED||b.getState()!=QuestState.QUEST_STATE_FINISHED||qm.getQuestGlobalVarValue(703001)!=3||p.getPlayerProgress().getCurrentProgress("Q7713436")!=1)throw new IllegalStateException("authored global variable chain not complete");
 }
 public static void main(String[] args){int e=1;try{var b=StoryWalkRealPostAuthBatchFixture.bootFresh();b.runScenario("global_worktop_7713436_703014",StoryWalkRealPostAuthBatchFixture.ScenarioScope.SEEDED_MECHANIC,AuthoredGlobalWorktopFixture::scenario);e=0;}catch(Throwable t){t.printStackTrace();}finally{System.exit(e);}}
}
