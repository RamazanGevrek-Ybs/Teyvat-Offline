package emu.grasscutter.game.talk;
import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.RestoredTalkExecs;
import emu.grasscutter.data.excels.TalkConfigData;
import emu.grasscutter.data.excels.scene.SceneData;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.SceneType;
import emu.grasscutter.game.quest.GameMainQuest;
import emu.grasscutter.game.quest.enums.QuestTrigger;
import emu.grasscutter.game.systems.TestPlayers;
import emu.grasscutter.game.world.*;
import emu.grasscutter.game.world.data.TeleportProperties;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.proto.NpcTalkReqOuterClass.NpcTalkReq;
import emu.grasscutter.net.proto.NpcTalkRspOuterClass.NpcTalkRsp;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.recv.HandlerNpcTalkReq;
import emu.grasscutter.utils.JsonUtils;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(ServerResourceFixture.class)
class TalkTransferReceiptTest {
    static final int TALK=7615901, PARENT=76159;
    static final class TestPlayer extends Player {
        TalkManager tm;
        @Override public TalkManager getTalkManager() { return tm==null?super.getTalkManager():tm; }
        @Override public void sendPacket(BasePacket packet) {}
    }
    static final class RecordingParent extends GameMainQuest {
        int writes;
        RecordingParent(Player player) { super(player,PARENT); }
        @Override public void save() { writes++; }
    }
    final TestPlayer player=new TestPlayer();
    final RecordingParent parent=new RecordingParent(player);
    final List<QuestTrigger> events=new ArrayList<>();
    final List<BasePacket> responses=new ArrayList<>();
    final List<TeleportProperties> transfers=new ArrayList<>();
    TalkConfigData oldTalk;
    SceneData oldScene;
    boolean transferAccepted;
    TalkConfigData talk;
    GameSession session;
    @BeforeEach void setup() {
        var server=TestPlayers.server();
        var system=new TalkSystem(server);
        var world=new World(server,player) {
            @Override public boolean transferPlayerToScene(Player player,TeleportProperties props) {
                transfers.add(props); return transferAccepted;
            }
        };
        player.setWorld(world);
        player.setScene(new TestWorld.TestScene(world,991935,SceneType.SCENE_WORLD));
        player.getQuestManager().getMainQuests().put(PARENT,parent);
        player.tm=new TalkManager(player,e->true,(d,a)->system.triggerExec(player,d,a),
                (t,id)-> { assertEquals(TALK,id); events.add(t); });
        session=new GameSession(server) {
            @Override public void send(BasePacket p) { responses.add(p); }
        };
        session.setPlayer(player); player.setSession(session);
        talk=new TalkConfigData(); talk.setId(TALK); talk.setQuestId(PARENT);
        oldTalk=GameData.getTalkConfigDataMap().put(TALK,talk);
        assertEquals(1,RestoredTalkExecs.apply(),"actual restored resource action");
        assertEquals(1,talk.getFinishExec().size());
        assertEquals(TalkExec.TALK_EXEC_TRANS_SCENE_DUMMY_POINT,talk.getFinishExec().getFirst().getType());
        oldScene=GameData.getSceneDataMap().remove(3);
    }
    @AfterEach void restore() {
        if(oldTalk==null) GameData.getTalkConfigDataMap().remove(TALK);
        else GameData.getTalkConfigDataMap().put(TALK,oldTalk);
        if(oldScene==null) GameData.getSceneDataMap().remove(3);
        else GameData.getSceneDataMap().put(3,oldScene);
    }
    private void installTargetScene() { GameData.getSceneDataMap().put(3,JsonUtils.decode("{id:3,type:'SCENE_WORLD'}",SceneData.class)); }
    private NpcTalkRsp talk() throws Exception {
        responses.clear();
        var req=NpcTalkReq.newBuilder().setTalkId(TALK).build();
        new HandlerNpcTalkReq().handle(session,new byte[0],req.toByteArray());
        assertEquals(1,responses.size());
        return NpcTalkRsp.parseFrom(responses.getFirst().getData());
    }
    private void assertNoReceipt(NpcTalkRsp reply) {
        assertAll(
                ()->assertNotEquals(0,reply.getRetcode()),
                ()->assertTrue(parent.getTalks().isEmpty()),
                ()->assertEquals(0,parent.writes),
                ()->assertTrue(events.isEmpty()));
    }
    @Test void actualAuthoredTransferWithoutSceneDoesNotConsumeTalkAndRetryWorks() throws Exception {
        assertNoReceipt(talk());
        assertTrue(transfers.isEmpty());
        installTargetScene(); transferAccepted=true;
        assertEquals(0,talk().getRetcode());
        assertEquals(1,transfers.size());
        var p=transfers.getFirst();
        assertEquals(3,p.getSceneId());
        assertEquals(2197.366f,p.getTeleportTo().getX(),.001f);
        assertEquals(272.767f,p.getTeleportTo().getY(),.001f);
        assertEquals(-1675.652f,p.getTeleportTo().getZ(),.001f);
        assertTrue(parent.getTalks().containsKey(TALK)); assertEquals(1,parent.writes);
        assertEquals(List.of("QUEST_CONTENT_COMPLETE_ANY_TALK","QUEST_CONTENT_COMPLETE_TALK","QUEST_COND_COMPLETE_TALK"),
                events.stream().map(Object::toString).toList());
    }
    @Test void rejectedTransferAtTypedBoundaryDoesNotConsumeTalk() throws Exception {
        installTargetScene();
        assertNoReceipt(talk());
        assertEquals(1,transfers.size());
        transferAccepted=true;
        assertEquals(0,talk().getRetcode());
        assertEquals(2,transfers.size()); assertEquals(3,events.size()); assertEquals(1,parent.writes);
    }
    @Test void invalidAuthoredPointDoesNotConsumeSoleAction() throws Exception {
        installTargetScene(); transferAccepted=true;
        talk.getFinishExec().getFirst().setParam(new String[]{"3","[4_1:1,2,3]"});
        assertNoReceipt(talk());
        assertTrue(transfers.isEmpty());
    }
    @Test void mixedActionRejectionRetainsExistingContract() throws Exception {
        var second=new TalkConfigData.TalkExecParam();
        second.setType(TalkExec.TALK_EXEC_SET_GAME_TIME);
        second.setParam(new String[0]); // known no-op; mixed transaction intentionally unchanged
        talk.setFinishExec(List.of(talk.getFinishExec().getFirst(),second));
        assertEquals(0,talk().getRetcode());
        assertEquals(3,events.size()); assertTrue(parent.getTalks().containsKey(TALK));
    }
    @Test void ordinaryTalkWithoutTransferStillCompletes() throws Exception {
        talk.setFinishExec(List.of());
        assertEquals(0,talk().getRetcode());
        assertEquals(3,events.size()); assertEquals(1,parent.writes); assertTrue(transfers.isEmpty());
    }
}
