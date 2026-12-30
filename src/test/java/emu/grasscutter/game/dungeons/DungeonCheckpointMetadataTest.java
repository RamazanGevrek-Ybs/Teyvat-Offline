package emu.grasscutter.game.dungeons;

import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.binout.ScenePointEntry;
import emu.grasscutter.data.common.PointData;
import emu.grasscutter.data.excels.dungeon.DungeonData;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.SceneType;
import emu.grasscutter.game.world.Position;
import emu.grasscutter.game.world.TestWorld;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.utils.JsonUtils;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/** Actual checkpoint manager and real respawnPlayer transfer selection; synthetic metadata. */
@ExtendWith(ServerResourceFixture.class)
final class DungeonCheckpointMetadataTest {
    static final int SCENE=9810, DUNGEON=991832;
    static final int GOOD=41, MISSING=42, NULL_DATA=43, NONFINITE=44, SLIP=45;
    static int key(int p){return (SCENE<<16)+p;}
    static final class Fixture implements AutoCloseable {
        final Player player=new Player(){@Override public void sendPacket(BasePacket p){}};
        final TestWorld world=TestWorld.create(player);
        final Map<Integer,ScenePointEntry> previous=new HashMap<>();
        final Position born=new Position(101,102,103), bornRot=new Position(0,170,0);
        final TestWorld.TestScene scene=new TestWorld.TestScene(world,SCENE,SceneType.SCENE_DUNGEON){
            @Override public Position getDefaultLocation(Player p){return born;}
            @Override public Position getDefaultRotation(Player p){return bornRot;}
        };
        final DungeonManager dungeon=new DungeonManager(scene,JsonUtils.decode(
                "{id:"+DUNGEON+",sceneId:"+SCENE+"}",DungeonData.class));
        Fixture() {
            scene.setDungeonManager(dungeon);player.setScene(scene);world.transferResult=true;
        }
        void put(int id, String json) {
            previous.putIfAbsent(id,GameData.getScenePointEntryMap().get(key(id)));
            GameData.getScenePointEntryMap().put(key(id),new ScenePointEntry(SCENE,
                json==null?null:JsonUtils.decode(json,PointData.class)));
        }
        void good(){put(GOOD,"{id:41,$type:'DungeonWayPoint',tranPos:{x:10,y:11,z:12},rot:{x:0,y:15,z:0}}");}
        void respawnAt(float x,float ry) {
            assertTrue(scene.respawnPlayer(player,false)); // selection only; no void damage in this fixture
            var t=world.transfers.getLast();
            assertEquals(SCENE,t.getSceneId());
            assertEquals(x,t.getTeleportTo().getX());
            assertEquals(ry,t.getTeleportRot().getY());
        }
        @Override public void close(){
            previous.forEach((id,row)->{
                if(row==null)GameData.getScenePointEntryMap().remove(key(id));
                else GameData.getScenePointEntryMap().put(key(id),row);
            });
        }
    }
    @Test void missingDestinationDoesNotReplaceValidCheckpoint() {
        try(var f=new Fixture()){
            f.good();assertTrue(f.dungeon.activateRespawnPoint(GOOD,"DungeonWayPoint"));
            f.put(MISSING,"{id:42,$type:'DungeonWayPoint',rot:{x:0,y:99,z:0}}");
            assertFalse(f.dungeon.activateRespawnPoint(MISSING,"DungeonWayPoint"));
            assertTrue(f.dungeon.isWayPointActive(GOOD));
            assertFalse(f.dungeon.isWayPointActive(MISSING));
            f.respawnAt(10,15);
        }
    }
    @Test void nullPointDataRejectedBeforeActivation() {
        try(var f=new Fixture()){
            f.good();assertTrue(f.dungeon.activateRespawnPoint(GOOD,"DungeonWayPoint"));
            f.put(NULL_DATA,null);
            assertFalse(f.dungeon.activateRespawnPoint(NULL_DATA,"DungeonWayPoint"));
            assertFalse(f.dungeon.activateRespawnPoint(NULL_DATA)); // trusted script path too
            assertFalse(f.dungeon.isWayPointActive(NULL_DATA));
            f.respawnAt(10,15);
        }
    }
    @Test void nonfiniteDestinationRejectedBeforeTeleport() throws Exception {
        try(var f=new Fixture()){
            f.good();assertTrue(f.dungeon.activateRespawnPoint(GOOD,"DungeonWayPoint"));
            f.put(NONFINITE,"{id:44,$type:'DungeonWayPoint',tranPos:{x:1,y:2,z:3}}");
            var data=GameData.getScenePointEntryMap().get(key(NONFINITE)).getPointData();
            data.getTranPos().setX(Float.NaN);
            assertFalse(f.dungeon.activateRespawnPoint(NONFINITE,"DungeonWayPoint"));
            f.respawnAt(10,15);
        }
    }
    @Test void postActivationMissingRowFallsBackWithoutThrowing() {
        try(var f=new Fixture()){
            f.good();assertTrue(f.dungeon.activateRespawnPoint(GOOD,"DungeonWayPoint"));
            GameData.getScenePointEntryMap().remove(key(GOOD));
            assertNull(f.dungeon.getRespawnLocation());
            assertNull(f.dungeon.getRespawnRotation());
            f.respawnAt(101,170);
        }
    }
    @Test void postActivationNonfiniteDestinationFallsBackToNativeDefault(){
        try(var f=new Fixture()){
            f.good();assertTrue(f.dungeon.activateRespawnPoint(GOOD,"DungeonWayPoint"));
            GameData.getScenePointEntryMap().get(key(GOOD)).getPointData().getTranPos().setY(Float.POSITIVE_INFINITY);
            assertNull(f.dungeon.getRespawnLocation());
            assertNull(f.dungeon.getRespawnRotation());
            f.respawnAt(101,170);
        }
    }
    @Test void nonfiniteRotationFallsBackWithoutLosingValidCheckpoint(){
        try(var f=new Fixture()){
            f.good();
            GameData.getScenePointEntryMap().get(key(GOOD)).getPointData().getRot().setY(Float.NaN);
            assertTrue(f.dungeon.activateRespawnPoint(GOOD,"DungeonWayPoint"));
            f.respawnAt(10,170);
        }
    }
    @Test void missingRotationFallsBackButValidSlipDestinationPreserved(){
        try(var f=new Fixture()){
            f.put(SLIP,"{id:45,$type:'DungeonSlipRevivePoint',tranPos:{x:0,y:0,z:0},pos:{x:20,y:21,z:22}}");
            assertTrue(f.dungeon.activateRespawnPoint(SLIP,"DungeonSlipRevivePoint"));
            f.respawnAt(20,170);
        }
    }
}
