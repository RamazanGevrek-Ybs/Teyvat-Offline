package emu.grasscutter.game.quest;
import emu.grasscutter.Grasscutter;
import emu.grasscutter.database.DatabaseHelper;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.player.Player.SceneLoadState;
import emu.grasscutter.game.quest.enums.QuestState;
import emu.grasscutter.game.entity.EntityGadget;
import emu.grasscutter.game.entity.gadget.GadgetWorktop;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.recv.*;
import emu.grasscutter.net.proto.SceneInitFinishReqOuterClass.SceneInitFinishReq;
import emu.grasscutter.net.proto.EnterSceneDoneReqOuterClass.EnterSceneDoneReq;
import emu.grasscutter.net.proto.PostEnterSceneReqOuterClass.PostEnterSceneReq;
import emu.grasscutter.net.proto.PlayerEnterDungeonReqOuterClass.PlayerEnterDungeonReq;
import emu.grasscutter.net.proto.SelectWorktopOptionReqOuterClass.SelectWorktopOptionReq;
import java.util.List;
public final class SumeruRealReentryFixture {
 static void handshake(Player player,GameSession session) throws Exception {
  var scene=player.getScene();int token=player.getEnterSceneToken();
  if(scene==null||token==0)throw new IllegalStateException("missing scene token");
  new HandlerEnterSceneReadyReq().handle(session,new byte[0],new byte[0]);
  new HandlerSceneInitFinishReq().handle(session,new byte[0],SceneInitFinishReq.newBuilder().setEnterSceneToken(token).build().toByteArray());
  new HandlerEnterSceneDoneReq().handle(session,new byte[0],EnterSceneDoneReq.newBuilder().setEnterSceneToken(token).build().toByteArray());
  new HandlerPostEnterSceneReq().handle(session,new byte[0],PostEnterSceneReq.newBuilder().setEnterSceneToken(token).build().toByteArray());
  if(player.getSceneLoadState()!=SceneLoadState.LOADED||!player.hasAcknowledgedPostEntry(scene,token))throw new IllegalStateException("scene handshake failed");
  player.getQuestManager().flushPendingEvents();
 }
 static void enter(Player player,GameSession session) throws Exception {
  if(player.getSceneId()==20162){handshake(player,session);return;}
  if(player.getSceneId()!=3)throw new IllegalStateException("unsupported original return scene "+player.getSceneId());
  // Explicit fixture position at existing authored entrance; not natural travel.
  player.getPosition().set(-384.079f,283.199f,2844.061f);
  new HandlerPlayerEnterDungeonReq().handle(session,new byte[0],PlayerEnterDungeonReq.newBuilder().setPointId(678).setDungeonId(1162).build().toByteArray());
  if(player.getSceneId()!=20162||player.getScene().getDungeonManager()==null||player.getScene().getDungeonManager().getDungeonData().getId()!=1162)
   throw new IllegalStateException("actual reentry dungeon rejected");
  handshake(player,session);
 }
 static void action(Player player,int config) throws Exception {
  var scene=player.getScene();var scripts=scene.getScriptManager();int group=220162002;
  var in=scripts.getGroupInstanceById(group);
  if(in==null)throw new IllegalStateException("native group absent");
  int region=config==2017?2033:2035,extra=config==2017?2025:2026;
  var r=in.getLuaGroup().regions.get(region);
  if(r==null||!scripts.hasRegion(group,region))throw new IllegalStateException("native region absent");
  player.getPosition().set(r.pos);
  scripts.checkRegions();
  for(int n=0;n<100&&scene.getEntityByConfigId(extra,group)==null;n++)Thread.sleep(50);
  if(scene.getEntityByConfigId(extra,group)==null)throw new IllegalStateException("native extra absent");
  var e=scene.getEntityByConfigId(config,group);
  if(!(e instanceof EntityGadget g)||!(g.getContent() instanceof GadgetWorktop w)||!w.getWorktopOptions().contains(64))throw new IllegalStateException("native option unavailable");
  new HandlerSelectWorktopOptionReq().handle(player.getSession(),new byte[0],SelectWorktopOptionReq.newBuilder().setGadgetEntityId(e.getId()).setOptionId(64).build().toByteArray());
  long end=System.nanoTime()+5_000_000_000L;
  while(w.getWorktopOptions().contains(64)&&System.nanoTime()<end){Thread.sleep(50);}
  Thread.sleep(200);player.getQuestManager().flushPendingEvents();
 }
 static GameMainQuest stored(Player p,int mask) throws Exception {
  for(int i=0;i<100;i++){var found=DatabaseHelper.getAllQuests(p).stream().filter(x->x.getParentQuestId()==3022).findFirst().orElse(null);if(found!=null&&found.sumeruWorktopProofMask()==mask)return found;Thread.sleep(50);}
  throw new IllegalStateException("typed stored mask not observed "+mask);
 }
 static String snapshot(Player p){
  var main=p.getQuestManager().getMainQuestById(3022);if(main==null)return "main absent";
  var a=main.getChildQuestById(302232);var b=main.getChildQuestById(302249);
  return "scene="+p.getSceneId()+" mask="+main.sumeruWorktopProofMask()+" attempt="+main.sumeruWorktopAttempt()+" first="+a.getState()+" second="+b.getState()+" old="+p.getPlayerProgress().getCurrentProgress("2201620021")+" new="+p.getPlayerProgress().getCurrentProgress("2201620022");
 }
 public static void main(String[] args){
  int exit=1;
  try{
   String name=Grasscutter.config.databaseInfo.game.collection;
   String reservation=StoryWalkSnapshot.reserveWalkDatabase(name);
   Grasscutter.main(new String[0]);
   var result=StoryWalkPostAuthLoginProbe.run(Grasscutter.getGameServer(),name,reservation);
   var p=result.player();var session=result.session();var account=session.getAccount();int uid=p.getUid();
   handshake(p,session);enter(p,session);
   var first=p.getQuestManager().addQuest(302232);
   if(first==null||first.getState()!=QuestState.QUEST_STATE_UNFINISHED)throw new IllegalStateException("seed first step failed");
   var scripts=p.getScene().getScriptManager();
   for(int i=0;i<100&&!scripts.isInitAttempted();i++)Thread.sleep(100);
   if(!scripts.isInit()||!scripts.refreshGroupSuite(220162002,2))throw new IllegalStateException("initial fixture suite2 activation failed");
   action(p,2017);
   var main=p.getQuestManager().getMainQuestById(3022);
   if(main.sumeruWorktopProofMask()!=1||first.getState()!=QuestState.QUEST_STATE_FINISHED||main.getChildQuestById(302249).getState()!=QuestState.QUEST_STATE_UNFINISHED)throw new IllegalStateException("first native action not proved: "+snapshot(p));
   stored(p,1);
   System.out.println("REENTRY_BEFORE_LOGOUT "+snapshot(p));
   // Normal disconnect handling, actual logout and persistence, not a fake readiness switch.
   session.handleClose();
   if(Grasscutter.getGameServer().getPlayers().containsKey(uid))throw new IllegalStateException("old player remains registered");
   Player fresh=null;
   for(int i=0;i<100;i++){fresh=DatabaseHelper.getPlayerByUid(uid);if(fresh!=null&&fresh!=p&&fresh.getSceneId()==3)break;Thread.sleep(50);}
   if(fresh==null||fresh==p)throw new IllegalStateException("fresh typed player not restored");
   var next=new StoryWalkPostAuthLoginProbe.RecordingSession(Grasscutter.getGameServer());next.attachRecordingSink();next.setAccount(account);next.setPlayer(fresh);fresh.loadFromDatabase();
   System.out.println("REENTRY_TYPED_BEFORE_LOGIN "+snapshot(fresh));
   next.setState(GameSession.SessionState.WAITING_FOR_LOGIN);
   new HandlerPlayerLoginReq().handle(next,new byte[0],new byte[0]);
   if(!fresh.hasSentLoginPackets()||next.getState()!=GameSession.SessionState.ACTIVE)throw new IllegalStateException("real second login not active");
   handshake(fresh,next);
   System.out.println("REENTRY_AFTER_LOGIN "+snapshot(fresh));
   enter(fresh,next);
   var ms=fresh.getScene().getScriptManager();for(int i=0;i<100&&!ms.isInitAttempted();i++)Thread.sleep(100);
   fresh.getScene().checkGroups();Thread.sleep(300);fresh.getQuestManager().flushPendingEvents();
   // No manual suite refresh on reentry. Observe native state before any action.
   var instance=ms.getGroupInstanceById(220162002);
   System.out.println("REENTRY_DUNGEON "+snapshot(fresh)+" group="+(instance==null?"missing":instance.getActiveSuiteId()+":"+instance.getCachedVariables()));
   if(instance==null){System.out.println("REENTRY_BLOCKED_NATIVE_GROUP");exit=2;}
   else {
    var m=fresh.getQuestManager().getMainQuestById(3022);
    var a=m.getChildQuestById(302232);var b=m.getChildQuestById(302249);
    if(a.getState()==QuestState.QUEST_STATE_UNFINISHED){action(fresh,2017);}
    if(b.getState()!=QuestState.QUEST_STATE_UNFINISHED)throw new IllegalStateException("native successor not active after reentry");
    action(fresh,2018);
    if(b.getState()!=QuestState.QUEST_STATE_FINISHED)throw new IllegalStateException("native reentry puzzle incomplete");
    System.out.println("REENTRY_NATIVE_ACTIONS_PASS "+snapshot(fresh));exit=0;
   }
  }catch(Throwable t){t.printStackTrace();}
  finally{System.exit(exit);}
 }
}
