package emu.grasscutter.server.packet.recv;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.Gson;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.Grasscutter;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.binout.ScenePointEntry;
import emu.grasscutter.data.common.PointData;
import emu.grasscutter.data.excels.scene.SceneData;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.player.PlayerProgressManager;
import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.quest.GameQuest;
import emu.grasscutter.game.quest.enums.QuestExec;
import emu.grasscutter.game.quest.exec.ExecLockPoint;
import emu.grasscutter.game.props.SceneType;
import emu.grasscutter.game.world.*;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.proto.PersonalSceneJumpReqOuterClass.PersonalSceneJumpReq;
import emu.grasscutter.net.proto.PersonalSceneJumpRspOuterClass.PersonalSceneJumpRsp;
import emu.grasscutter.net.proto.RetcodeOuterClass.Retcode;
import emu.grasscutter.server.game.GameSession;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

/** Actual PersonalSceneJumpReq handler and packet response, transfer boundary captured.
 * Synthetic authored door and scene metadata; no quest changes or real client. */
@ExtendWith(ServerResourceFixture.class)
final class PersonalDoorQuestGateTest {
    static final int ORIGIN=3,DEST=9872,DOOR=9911,NEXT=9912;
    static final Gson JSON=new Gson();
    SceneData oldOrigin,oldDest;
    ScenePointEntry oldDoor,oldNext;
    boolean oldScripts;
    P player;
    TestWorld world;
    TestWorld.TestScene origin,destination;
    static class P extends Player {
        final PlayerProgressManager progress=new PlayerProgressManager(this);
        @Override public PlayerProgressManager getProgressManager(){return progress;}
        @Override public void save(){}
        @Override public void sendPacket(BasePacket packet){}
    }
    static class Session extends GameSession {
        final Player p;
        final List<BasePacket> packets=new ArrayList<>();
        Session(Player p){super(null);this.p=p;}
        @Override public Player getPlayer(){return p;}
        @Override public void send(BasePacket packet){packets.add(packet);}
    }
    @BeforeEach void setup(){
        oldScripts=Grasscutter.getConfig().server.game.enableScriptInBigWorld;
        Grasscutter.getConfig().server.game.enableScriptInBigWorld=false;
        oldOrigin=GameData.getSceneDataMap().put(ORIGIN,TestWorld.sceneData(ORIGIN,SceneType.SCENE_WORLD));
        oldDest=GameData.getSceneDataMap().put(DEST,TestWorld.sceneData(DEST,SceneType.SCENE_WORLD));
        oldDoor=put(DOOR,"{\"$type\":\"PersonalSceneJumpPoint\",\"tranSceneId\":"+DEST+",\"tranPos\":{\"x\":10,\"y\":20,\"z\":30}}");
        oldNext=put(NEXT,"{\"$type\":\"SceneTransPoint\",\"tranSceneId\":"+DEST+",\"tranPos\":{\"x\":10,\"y\":20,\"z\":30}}");
        player=new P();player.setUid(992201);world=TestWorld.create(player);
        origin=new TestWorld.TestScene(world,ORIGIN,SceneType.SCENE_WORLD);destination=new TestWorld.TestScene(world,DEST,SceneType.SCENE_WORLD);
        origin.setPrevScene(80);destination.setPrevScene(81);player.setScene(origin);player.setSceneId(ORIGIN);
        world.transferResult=true;
        world.transferEffect=(p,transfer)->p.setScene(destination);
    }
    ScenePointEntry put(int id,String json){var data=JSON.fromJson(json,PointData.class);data.setId(id);
        return GameData.getScenePointEntryMap().put((ORIGIN<<16)+id,new ScenePointEntry(ORIGIN,data));}
    @AfterEach void restore(){
        Grasscutter.getConfig().server.game.enableScriptInBigWorld=oldScripts;
        restore(GameData.getSceneDataMap(),ORIGIN,oldOrigin);restore(GameData.getSceneDataMap(),DEST,oldDest);
        restore(GameData.getScenePointEntryMap(),(ORIGIN<<16)+DOOR,oldDoor);restore(GameData.getScenePointEntryMap(),(ORIGIN<<16)+NEXT,oldNext);
    }
    static <T> void restore(Map<Integer,T> map,int key,T old){if(old==null)map.remove(key);else map.put(key,old);}
    PersonalSceneJumpRsp jump(int id)throws Exception{
        var s=new Session(player);var req=PersonalSceneJumpReq.newBuilder().setPointId(id).build();
        new HandlerPersonalSceneJumpReq().handle(s,new byte[0],req.toByteArray());
        assertEquals(1,s.packets.size());return PersonalSceneJumpRsp.parseFrom(s.packets.get(0).getData());
    }
    void denied(int id)throws Exception{
        var rsp=jump(id);assertEquals(Retcode.RET_ENTER_SCENE_FAIL_VALUE,rsp.getRetcode());
        assertTrue(world.transfers.isEmpty());assertSame(origin,player.getScene());
        assertEquals(80,origin.getPrevScene());assertEquals(81,destination.getPrevScene());
    }
    void accepted()throws Exception{
        var rsp=jump(DOOR);assertEquals(0,rsp.getRetcode());assertEquals(DEST,rsp.getDestSceneId());
        assertEquals(10f,rsp.getDestPos().getX());assertEquals(1,world.transfers.size());
        assertSame(destination,player.getScene());assertEquals(ORIGIN,destination.getPrevScene());
        assertTrue(player.getUnlockedScenePoints(ORIGIN).isEmpty());
        assertTrue(player.getPendingTransPointRewards(ORIGIN).isEmpty());
    }
    void questAction(QuestExec kind) {
        var data=JSON.fromJson("{subId:992211,mainId:99221,finishCond:[],failCond:[]}",QuestData.class);
        var quest=new GameQuest(null,data){@Override public Player getOwner(){return player;}};
        var condition=new QuestData.QuestExecParam();condition.setType(kind);
        assertTrue(new ExecLockPoint().execute(quest,condition,Integer.toString(ORIGIN),Integer.toString(DOOR)));
    }
    @Test void questForcedLockBlocksEvenValidDoorThenReleaseRestoresNormalEntry()throws Exception{
        questAction(QuestExec.QUEST_EXEC_LOCK_POINT);denied(DOOR);
        assertTrue(player.getForceLockedScenePoints(ORIGIN).contains(DOOR));
        player.getForceLockedScenePoints(ORIGIN).remove(DOOR);accepted();
    }
    @Test void questExplicitHideBlocksEvenValidDoorThenRevealRestoresEntry()throws Exception{
        questAction(QuestExec.QUEST_EXEC_HIDE_SCENE_POINT);denied(DOOR);
        assertEquals(Boolean.FALSE,player.getScenePointVisibility(ORIGIN).get(DOOR));
        questAction(QuestExec.QUEST_EXEC_UNHIDE_SCENE_POINT);accepted();
    }
    @Test void savedActivationDoesNotBypassQuestDoorLock()throws Exception{
        player.getUnlockedScenePoints(ORIGIN).add(DOOR);player.getForceLockedScenePoints(ORIGIN).add(DOOR);denied(DOOR);
        assertEquals(Set.of(DOOR),player.getUnlockedScenePoints(ORIGIN));
    }
    @Test void sameIdInOtherSceneDoesNotLockThisDoor()throws Exception{
        player.getForceLockedScenePoints(DEST).add(DOOR);player.getScenePointVisibility(DEST).put(DOOR,false);accepted();
    }
    @Test void nativeInteractionDoorWithoutStaticUnlockedFlagRemainsAllowed()throws Exception{
        assertFalse(GameData.getScenePointEntryById(ORIGIN,DOOR).getPointData().isUnlocked());accepted();
    }
    @Test void invalidAndNonDoorPointStillRejectedBeforeTransfer()throws Exception{
        denied(0);denied(65536+DOOR);denied(NEXT);
    }
    @Test void transferFailureKeepsOriginAndReturnsFailure()throws Exception{
        world.transferResult=false;var rsp=jump(DOOR);assertEquals(Retcode.RET_ENTER_SCENE_FAIL_VALUE,rsp.getRetcode());
        assertEquals(1,world.transfers.size());assertSame(origin,player.getScene());assertEquals(80,origin.getPrevScene());
    }
}
