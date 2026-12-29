package emu.grasscutter.game.quest;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.quest.enums.QuestState;

/** Native authored scene-region trigger. Seed quest/position only, never call Lua or inject progress. */
public final class RegionQuest7155507Fixture {
 static void scenario(Player p,StoryWalkPostAuthLoginProbe.RecordingSession s)throws Exception{
  var scene=p.getScene(); if(scene.getId()!=3)throw new IllegalStateException("wrong scene");
  p.getPosition().set(-465f,236.763f,1272.853f);
  var q=p.getQuestManager().addQuest(7155507);
  if(q==null||q.getState()!=QuestState.QUEST_STATE_UNFINISHED)throw new IllegalStateException("not active");
  var sm=scene.getScriptManager(); final int group=133106284;
  for(int i=0;i<100&&sm.getGroupInstanceById(group)==null;i++){scene.checkGroups();Thread.sleep(50);}
  if(sm.getGroupInstanceById(group)==null)throw new IllegalStateException("native group not loaded");
  var avatar=p.getTeamManager().getCurrentAvatarEntity();
  if(avatar==null||scene.getEntityById(avatar.getId())!=avatar)throw new IllegalStateException("no actual avatar entity");
  for(int i=0;i<5;i++){sm.checkRegions();p.getQuestManager().flushPendingEvents();Thread.sleep(50);}
  if(q.getState()!=QuestState.QUEST_STATE_UNFINISHED||p.getPlayerProgress().getCurrentProgress("7155507_finish")>0)
   throw new IllegalStateException("outside region prematurely progressed");
  // Actual membership detector reads current avatar position; no direct trigger/quest event.
  p.getPosition().set(-492.993f,236.763f,1272.853f);
  for(int i=0;i<100&&p.getPlayerProgress().getCurrentProgress("7155507_finish")<1;i++){
   sm.checkRegions();p.getQuestManager().flushPendingEvents();Thread.sleep(50);
  }
  p.getQuestManager().flushPendingEvents();
  var n=p.getPlayerProgress().getCurrentProgress("7155507_finish");
  System.out.println("AUTHORED_REGION_OBSERVATION nativeProgress="+n+" quest="+q.getState());
  if(n!=1||q.getState()!=QuestState.QUEST_STATE_FINISHED)
   throw new IllegalStateException("native region signal or terminal condition failed");
  for(int i=0;i<6;i++){sm.checkRegions();p.getQuestManager().flushPendingEvents();Thread.sleep(50);}
  if(p.getPlayerProgress().getCurrentProgress("7155507_finish")!=1)
   throw new IllegalStateException("standing in region duplicated progress");
  System.out.println("AUTHORED_REGION_7155507_PASS");
 }
 public static void main(String[] args){int c=1;try{var b=StoryWalkRealPostAuthBatchFixture.bootFresh();b.runScenario("authored_region_7155507",StoryWalkRealPostAuthBatchFixture.ScenarioScope.SEEDED_MECHANIC,RegionQuest7155507Fixture::scenario);c=0;}catch(Throwable t){t.printStackTrace();}finally{System.exit(c);}}
}
