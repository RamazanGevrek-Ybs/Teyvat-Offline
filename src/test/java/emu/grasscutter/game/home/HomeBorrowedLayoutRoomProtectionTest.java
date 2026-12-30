package emu.grasscutter.game.home;
import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.binout.HomeworldDefaultSaveData;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.net.proto.HomeSceneArrangementInfoOuterClass.HomeSceneArrangementInfo;
import emu.grasscutter.net.proto.HomeBlockArrangementInfoOuterClass.HomeBlockArrangementInfo;
import emu.grasscutter.utils.JsonUtils;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import java.util.*;

@ExtendWith(ServerResourceFixture.class)
final class HomeBorrowedLayoutRoomProtectionTest {
    static final int FIRST=2001, REALM=2007, ROOM=2202;
    final Map<Integer, HomeworldDefaultSaveData> prior=new HashMap<>();
    private void put(int id,String json) {
        prior.put(id,GameData.getHomeworldDefaultSaveData().put(id,JsonUtils.decode(json,HomeworldDefaultSaveData.class)));
    }
    @BeforeEach void setup(){
        put(FIRST,"{homeBlockLists:[],bornPos:{x:1.0},mainhouse:{id:375101}}");
        put(REALM,"{homeBlockLists:[],bornPos:{x:2.0},mainhouse:{id:375106}}");
        put(ROOM,"{homeBlockLists:[{blockId:1}],bornPos:{x:0.0},mainhouse:{}}");
    }
    @AfterEach void restore(){prior.forEach((id,v)->{if(v==null)GameData.getHomeworldDefaultSaveData().remove(id);else GameData.getHomeworldDefaultSaveData().put(id,v);});}
    static GameHome home(){return GameHome.create(991231);}
    static HomeSceneItem source(){return HomeSceneItem.parseFrom(GameData.getHomeworldDefaultSaveData().get(FIRST),REALM);}
    static HomeSceneItem room(){return HomeSceneItem.parseFrom(GameData.getHomeworldDefaultSaveData().get(ROOM),ROOM);}
    @Test void actualEditedIndoorSceneSurvivesOutdoorResourceRepair(){
        var h=home();var out=source();var inside=room();
        inside.update(HomeSceneArrangementInfo.newBuilder().setBgmId(100).build(), new Player());
        assertNotNull(inside.getArrangementData());
        h.getSceneMap().put(REALM,out);h.getMainHouseMap().put(REALM,inside);
        assertSame(out,h.getHomeSceneItem(REALM));
        assertSame(inside,h.getMainHouseMap().get(REALM));
        assertEquals(100,inside.getHomeBgmId());
    }
    @Test void persistedBlockEditWithoutRootArrangementAlsoSurvives(){
        var h=home();var out=source();var inside=room();
        var block=inside.getBlockItems().get(1);
        block.update(HomeBlockArrangementInfo.newBuilder().setBlockId(1).build(),new Player());
        assertNotNull(block.getArrangementData()); assertNull(inside.getArrangementData());
        h.getSceneMap().put(REALM,out);h.getMainHouseMap().put(REALM,inside);
        assertSame(out,h.getHomeSceneItem(REALM));
        assertSame(inside,h.getMainHouseMap().get(REALM));
    }
    @Test void untouchedRoomStillAllowsExistingOutdoorLayoutRepair(){
        var h=home();var out=source();var inside=room();
        h.getSceneMap().put(REALM,out);h.getMainHouseMap().put(REALM,inside);
        var repaired=h.getHomeSceneItem(REALM);
        assertNotSame(out,repaired); assertEquals(375106,repaired.getMainHouse().getFurnitureId());
        assertFalse(h.getMainHouseMap().containsKey(REALM));
    }
    @Test void unrelatedSavedRoomIsNotUsedToBlockAnotherRealmsRepair(){
        var h=home();var out=source();var inside=room();inside.setArrangementData(new byte[]{8,1});
        h.getSceneMap().put(REALM,out); h.getMainHouseMap().put(2006,inside);
        assertNotSame(out,h.getHomeSceneItem(REALM));
        assertSame(inside,h.getMainHouseMap().get(2006));
    }
}
