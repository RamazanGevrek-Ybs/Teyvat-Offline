package emu.grasscutter.game.quest;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.entity.EntityMonster;
import emu.grasscutter.game.entity.EntityGadget;
import emu.grasscutter.game.entity.gadget.GadgetWorktop;
import emu.grasscutter.game.quest.enums.QuestState;
import emu.grasscutter.net.proto.PlayerEnterDungeonReqOuterClass.PlayerEnterDungeonReq;
import emu.grasscutter.net.proto.SceneInitFinishReqOuterClass.SceneInitFinishReq;
import emu.grasscutter.net.proto.EnterSceneDoneReqOuterClass.EnterSceneDoneReq;
import emu.grasscutter.net.proto.PostEnterSceneReqOuterClass.PostEnterSceneReq;
import emu.grasscutter.net.proto.SelectWorktopOptionReqOuterClass.SelectWorktopOptionReq;
import emu.grasscutter.server.packet.recv.*;
public final class SnezhnayaWorktopBattleBatch {
 static void entry(Player p,StoryWalkPostAuthLoginProbe.RecordingSession s,int point,int dungeon,int scene,float x,float y,float z)throws Exception{
  var original=p.getScene();int token=p.getEnterSceneToken();
  if(original.getId()!=3)throw new IllegalStateException("wrong starting scene");
  p.getPosition().set(x,y,z);
  new HandlerPlayerEnterDungeonReq().handle(s,new byte[0],PlayerEnterDungeonReq.newBuilder().setPointId(point).setDungeonId(dungeon).build().toByteArray());
  var dest=p.getScene();int t=p.getEnterSceneToken();
  if(dest==original||t==token||dest.getId()!=scene||dest.getDungeonManager()==null||dest.getDungeonManager().getDungeonData().getId()!=dungeon)throw new IllegalStateException("authored entry rejected");
  new HandlerEnterSceneReadyReq().handle(s,new byte[0],new byte[0]);
  new HandlerSceneInitFinishReq().handle(s,new byte[0],SceneInitFinishReq.newBuilder().setEnterSceneToken(t).build().toByteArray());
  new HandlerEnterSceneDoneReq().handle(s,new byte[0],EnterSceneDoneReq.newBuilder().setEnterSceneToken(t).build().toByteArray());
  new HandlerPostEnterSceneReq().handle(s,new byte[0],PostEnterSceneReq.newBuilder().setEnterSceneToken(t).build().toByteArray());
  if(!p.hasAcknowledgedPostEntry(dest,t))throw new IllegalStateException("post entry not acknowledged");
 }
 static void worktop(Player p,StoryWalkPostAuthLoginProbe.RecordingSession s)throws Exception{
  entry(p,s,2025,1322,20353,9761.121f,405.583f,6636.073f);
  var q=p.getQuestManager().addQuest(700905);
  if(q==null||q.getState()!=QuestState.QUEST_STATE_UNFINISHED)throw new IllegalStateException("seed failure");
  var scene=p.getScene();p.getPosition().set(9970.887f,418.286f,6753.197f);
  var e=scene.getEntityByConfigId(2001,220353002);
  for(int k=0;k<100&&e==null;k++){scene.checkGroups();Thread.sleep(50);e=scene.getEntityByConfigId(2001,220353002);}
  System.out.println("WORKTOP_DIAGNOSTIC pos="+p.getPosition()+" visible="+scene.getPlayerActiveGroups(p).contains(220353002)+" loaded="+(scene.getScriptManager().getGroupInstanceById(220353002)!=null)+" entity="+(e==null?"null":e.getClass().getSimpleName())+" groupEntities="+scene.getEntities().values().stream().filter(v->v.getGroupId()==220353002).map(v->v.getConfigId()+":"+v.getClass().getSimpleName()).toList()); if(e instanceof EntityGadget gg)System.out.println("WORKTOP_CONTENT "+gg.getContent()); if(e instanceof EntityGadget gg && gg.getContent() instanceof GadgetWorktop ww)System.out.println("WORKTOP_OPTIONS "+ww.getWorktopOptions());
  if(!(e instanceof EntityGadget g)||!(g.getContent() instanceof GadgetWorktop w)||!w.getWorktopOptions().contains(10108001))throw new IllegalStateException("authored worktop missing");
  new HandlerSelectWorktopOptionReq().handle(s,new byte[0],SelectWorktopOptionReq.newBuilder().setGadgetEntityId(e.getId()).setOptionId(10108002).build().toByteArray());
  p.getQuestManager().flushPendingEvents();
  if(q.getState()!=QuestState.QUEST_STATE_UNFINISHED)throw new IllegalStateException("invalid option progressed");
  new HandlerSelectWorktopOptionReq().handle(s,new byte[0],SelectWorktopOptionReq.newBuilder().setGadgetEntityId(e.getId()).setOptionId(10108001).build().toByteArray());
  for(int k=0;k<100&&q.getState()!=QuestState.QUEST_STATE_FINISHED;k++){p.getQuestManager().flushPendingEvents();Thread.sleep(50);}
  if(q.getState()!=QuestState.QUEST_STATE_FINISHED||p.getPlayerProgress().getCurrentProgress("Q700905")!=1)throw new IllegalStateException("native worktop failed");
  System.out.println("SNEZH_WORKTOP_PASS seed=700905 invalidOptionRejected");
 }
 static void battle(Player p,StoryWalkPostAuthLoginProbe.RecordingSession s)throws Exception{
  entry(p,s,2102,1334,20366,8543.463f,211.808f,7798.396f);
  var q=p.getQuestManager().addQuest(702010);
  if(q==null||q.getState()!=QuestState.QUEST_STATE_UNFINISHED)throw new IllegalStateException("seed failure");
  var scene=p.getScene();p.getPosition().set(383.146f,203.512f,583.216f);
  var e=scene.getEntityByConfigId(2003,220366002);
  for(int k=0;k<100&&e==null;k++){scene.checkGroups();Thread.sleep(50);e=scene.getEntityByConfigId(2003,220366002);}
  System.out.println("BATTLE_DIAGNOSTIC visible="+scene.getPlayerActiveGroups(p).contains(220366002)+" loaded="+(scene.getScriptManager().getGroupInstanceById(220366002)!=null)+" entity="+(e==null?"null":e.getClass().getSimpleName()));
  if(!(e instanceof EntityMonster m)||m.isDead())throw new IllegalStateException("native monster missing");
  if(p.getPlayerProgress().getCurrentProgress("702010")>0)throw new IllegalStateException("premature progress");
  scene.killEntity(m,0);
  for(int k=0;k<100&&q.getState()!=QuestState.QUEST_STATE_FINISHED;k++){p.getQuestManager().flushPendingEvents();Thread.sleep(50);}
  if(q.getState()!=QuestState.QUEST_STATE_FINISHED||p.getPlayerProgress().getCurrentProgress("702010")!=1)throw new IllegalStateException("native death event failed");
  System.out.println("SNEZH_BATTLE_PASS seed=702010 progress=1");
 }
 public static void main(String[] args){
  int exit=1;
  try{var b=StoryWalkRealPostAuthBatchFixture.bootFresh();
   b.runScenario("snez_battle_702010",StoryWalkRealPostAuthBatchFixture.ScenarioScope.SEEDED_MECHANIC,SnezhnayaWorktopBattleBatch::battle);
   b.runScenario("snez_worktop_700905",StoryWalkRealPostAuthBatchFixture.ScenarioScope.SEEDED_MECHANIC,SnezhnayaWorktopBattleBatch::worktop);
   System.out.println("SNEZH_TWO_MECHANICS_PASS");exit=0;
  }catch(Throwable t){t.printStackTrace();}finally{System.exit(exit);}
 }
}
