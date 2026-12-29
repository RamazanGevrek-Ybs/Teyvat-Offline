package emu.grasscutter.game.quest;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.quest.enums.QuestState;
import emu.grasscutter.net.proto.PlayerEnterDungeonReqOuterClass.PlayerEnterDungeonReq;
import emu.grasscutter.server.packet.recv.HandlerPlayerEnterDungeonReq;
public final class MissingDungeonMetadataFixture {
 static void missing(Player p,StoryWalkPostAuthLoginProbe.RecordingSession s)throws Exception{
  var q=p.getQuestManager().addQuest(703101);if(q==null||q.getState()!=QuestState.QUEST_STATE_UNFINISHED||p.getSceneId()!=3)throw new IllegalStateException("bad seed");
  p.getPosition().set(9660.963f,395.43f,6579.075f);
  var scene=p.getScene();var token=p.getEnterSceneToken();var pos=p.getPosition().clone();var load=p.getSceneLoadState();
  for(int i=0;i<2;i++){
   int n=s.writes().size();
   new HandlerPlayerEnterDungeonReq().handle(s,new byte[0],PlayerEnterDungeonReq.newBuilder().setPointId(2325).setDungeonId(1344).build().toByteArray());
   p.getQuestManager().flushPendingEvents();
   var frames=s.writes().subList(n,s.writes().size());
   boolean rsp=frames.stream().anyMatch(w->w.packetClass().equals("PacketPlayerEnterDungeonRsp"));
   boolean jump=frames.stream().anyMatch(w->w.packetClass().equals("PacketPlayerEnterSceneNotify"));
   if(!rsp||jump||p.getScene()!=scene||p.getEnterSceneToken()!=token||p.getSceneLoadState()!=load||p.getPosition().computeDistance(pos)>0.01||q.getState()!=QuestState.QUEST_STATE_UNFINISHED)throw new IllegalStateException("unsafe missing metadata refusal");
  }
  System.out.println("MISSING_DUNGEON_META_SAFE_REFUSAL repeated=2 sceneUnchanged=true questUnfinished=true");
 }
 public static void main(String[] args){int e=1;try{var b=StoryWalkRealPostAuthBatchFixture.bootFresh();
 b.runScenario("missing_root_20378",StoryWalkRealPostAuthBatchFixture.ScenarioScope.SEEDED_MECHANIC,MissingDungeonMetadataFixture::missing);
 b.runScenario("known_dungeon_2025",StoryWalkRealPostAuthBatchFixture.ScenarioScope.SEEDED_MECHANIC,(p,s)->SnezhnayaDungeonBatch.entry(p,s,2025,9761.121f,405.583f,6636.073f,700903,700501));
 e=0;}catch(Throwable t){t.printStackTrace();}finally{System.exit(e);}}
}
