package emu.grasscutter.server.packet.send;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.Gson;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.binout.ScenePointEntry;
import emu.grasscutter.data.common.PointData;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.world.TestWorld;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.proto.SceneTransToPointReqOuterClass.SceneTransToPointReq;
import emu.grasscutter.net.proto.SceneTransToPointRspOuterClass.SceneTransToPointRsp;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.recv.HandlerSceneTransToPointReq;
import emu.grasscutter.net.proto.GetScenePointRspOuterClass.GetScenePointRsp;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

/** Actual 7.3 server packet serializer; authored portal row from existing upstream 7.2 fixture. */
@ExtendWith(ServerResourceFixture.class)
final class PortalSnapshotAdmissionTest {
    static final int SCENE=3,PORTAL=25,LOCKED=65011,WAYPOINT=65012,NO_DEST=65013,DOOR=27,UNRELATED=65015;
    static final Gson JSON=new Gson();
    Map<Integer,ScenePointEntry> previous=new HashMap<>();
    List<Integer> previousList;
    emu.grasscutter.data.excels.scene.SceneData previousScene;
    Player player;
    @BeforeEach void setup(){
        player=new Player();player.setUid(991721);
        previousScene=GameData.getSceneDataMap().put(SCENE,TestWorld.sceneData(SCENE,emu.grasscutter.game.props.SceneType.SCENE_WORLD));
        previousList=GameData.getScenePointsPerScene().put(SCENE,List.of(PORTAL,LOCKED,WAYPOINT,NO_DEST,DOOR,UNRELATED));
        put(PORTAL,"{\"$type\":\"SceneTransPoint\",\"type\":\"PORTAL\",\"unlocked\":true,\"gadgetId\":70110003,\"areaId\":1,\"pos\":{\"x\":1558.2,\"y\":376.1,\"z\":-2085.19},\"tranPos\":{\"x\":1649.37,\"y\":206.98,\"z\":-2588.83}}");
        put(LOCKED,"{\"$type\":\"SceneTransPoint\",\"type\":\"PORTAL\",\"tranPos\":{\"x\":1}}");
        put(WAYPOINT,"{\"$type\":\"SceneTransPoint\",\"unlocked\":true,\"tranPos\":{\"x\":1}}");
        put(NO_DEST,"{\"$type\":\"SceneTransPoint\",\"type\":\"PORTAL\",\"unlocked\":true}");
        put(DOOR,"{\"$type\":\"PersonalSceneJumpPoint\",\"tranSceneId\":1004,\"gadgetId\":70010002,\"unlocked\":true}");
        put(UNRELATED,"{\"$type\":\"SceneBuildingPoint\",\"type\":\"TOWER\",\"unlocked\":true,\"tranPos\":{\"x\":1}}");
    }
    void put(int id,String json){
        var data=JSON.fromJson(json,PointData.class);data.setId(id);
        int key=(SCENE<<16)+id;previous.put(key,GameData.getScenePointEntryMap().put(key,new ScenePointEntry(SCENE,data)));
    }
    @AfterEach void restore(){
        if(previousScene==null)GameData.getSceneDataMap().remove(SCENE);else GameData.getSceneDataMap().put(SCENE,previousScene);
        previous.forEach((key,value)->{if(value==null)GameData.getScenePointEntryMap().remove(key);else GameData.getScenePointEntryMap().put(key,value);});
        if(previousList==null)GameData.getScenePointsPerScene().remove(SCENE);else GameData.getScenePointsPerScene().put(SCENE,previousList);
    }
    GetScenePointRsp snapshot()throws Exception {
        return GetScenePointRsp.parseFrom(new PacketGetScenePointRsp(player,SCENE).getData());
    }
    SceneTransToPointRsp teleport(int id)throws Exception {
        class S extends GameSession {
            BasePacket last;
            S(){super(null);}
            @Override public Player getPlayer(){return player;}
            @Override public void send(BasePacket p){last=p;}
        }
        var session=new S();
        var req=SceneTransToPointReq.newBuilder().setSceneId(SCENE).setPointId(id).build();
        new HandlerSceneTransToPointReq().handle(session,new byte[0],req.toByteArray());
        return SceneTransToPointRsp.parseFrom(session.last.getData());
    }
    @Test void advertisedPortalAndActualTeleportAdmissionAgree()throws Exception{
        var world=TestWorld.create(player);world.transferResult=true;player.setSceneId(SCENE);
        var rsp=teleport(PORTAL);assertEquals(0,rsp.getRetcode());
        assertEquals(PORTAL,rsp.getPointId());assertEquals(1,world.transfers.size());
        assertEquals(1649.37f,world.transfers.getFirst().getTeleportTo().getX(),0.001f);
        assertTrue(snapshot().getUnlockedPointListList().contains(PORTAL));
        assertTrue(player.getUnlockedScenePoints(SCENE).isEmpty());
    }
    @Test void questHiddenAndLockedPortalStillCannotTeleport()throws Exception{
        var world=TestWorld.create(player);world.transferResult=true;player.setSceneId(SCENE);
        player.getForceLockedScenePoints(SCENE).add(PORTAL);assertNotEquals(0,teleport(PORTAL).getRetcode());
        player.getForceLockedScenePoints(SCENE).clear();player.getScenePointVisibility(SCENE).put(PORTAL,false);
        assertNotEquals(0,teleport(PORTAL).getRetcode());assertTrue(world.transfers.isEmpty());
    }
    @Test void unvisitedWaypointAndInvalidPortalStillCannotTeleport()throws Exception{
        var world=TestWorld.create(player);world.transferResult=true;player.setSceneId(SCENE);
        for(int id:new int[]{LOCKED,WAYPOINT,NO_DEST,UNRELATED})assertNotEquals(0,teleport(id).getRetcode());
        assertTrue(world.transfers.isEmpty());
    }
    @Test void authoredOpenPortalAdvertisedWithoutPersistedActivationOrReward()throws Exception{
        var rsp=snapshot();
        assertTrue(rsp.getUnlockedPointListList().contains(PORTAL));
        assertEquals(SCENE,rsp.getSceneId());assertEquals(player.getUid(),rsp.getBelongUid());
        assertTrue(player.getUnlockedScenePoints(SCENE).isEmpty());
        assertTrue(player.getPendingTransPointRewards(SCENE).isEmpty());
        assertTrue(player.getScenePointVisibility(SCENE).isEmpty());
    }
    @Test void forceLockedPortalDoesNotAdvertiseUnlockUntilQuestReleasesLock()throws Exception{
        player.getForceLockedScenePoints(SCENE).add(PORTAL);
        var rsp=snapshot();
        assertFalse(rsp.getUnlockedPointListList().contains(PORTAL));
        assertTrue(rsp.getLockedPointListList().contains(PORTAL));
        player.getForceLockedScenePoints(SCENE).remove(PORTAL);
        assertTrue(snapshot().getUnlockedPointListList().contains(PORTAL));
        assertTrue(player.getUnlockedScenePoints(SCENE).isEmpty());
    }
    @Test void questHideRemainsExplicitAndIsNotOverwrittenByStaticPortal()throws Exception{
        player.getScenePointVisibility(SCENE).put(PORTAL,false);
        var rsp=snapshot();
        assertTrue(rsp.getHidePointListList().contains(PORTAL));
        assertFalse(rsp.getUnhidePointListList().contains(PORTAL));
        assertEquals(Map.of(PORTAL,false),player.getScenePointVisibility(SCENE));
    }
    @Test void unvisitedOrdinaryWaypointLockedPortalAndUnrelatedAreNotAdvertised()throws Exception{
        var unlocked=snapshot().getUnlockedPointListList();
        assertFalse(unlocked.contains(LOCKED));assertFalse(unlocked.contains(WAYPOINT));
        assertFalse(unlocked.contains(UNRELATED));
    }
    @Test void incompletePortalWithoutDestinationCannotBeAdvertised()throws Exception{
        assertFalse(snapshot().getUnlockedPointListList().contains(NO_DEST));
    }
    @Test void authoredOpenBuildingDoorStillAdvertised()throws Exception{
        assertTrue(snapshot().getUnlockedPointListList().contains(DOOR));
    }
    @Test void ordinaryPersistedActivationStillAdvertisedAndVisibleAfterRelogSnapshot()throws Exception{
        player.getUnlockedScenePoints(SCENE).add(WAYPOINT);
        var rsp=snapshot();assertTrue(rsp.getUnlockedPointListList().contains(WAYPOINT));
        assertTrue(rsp.getUnhidePointListList().contains(WAYPOINT));
        assertEquals(Set.of(WAYPOINT),player.getUnlockedScenePoints(SCENE));
    }
}
