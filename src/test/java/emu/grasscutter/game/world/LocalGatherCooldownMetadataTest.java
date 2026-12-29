package emu.grasscutter.game.world;

import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.Grasscutter;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.binout.config.ConfigGlobalCombat;
import emu.grasscutter.data.excels.ItemData;
import emu.grasscutter.database.DatabaseManager;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.SceneType;
import emu.grasscutter.utils.JsonUtils;
import java.util.Map;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(ServerResourceFixture.class)
final class LocalGatherCooldownMetadataTest {
    private static final int OWNER=990521, OTHER=990522, SCENE=3, GROUP=990523, CFG=990524,
            OCULUS=990525, PLANT=990526;
    private boolean oldEnable;
    private ConfigGlobalCombat oldCombat;
    private ItemData oldOculus,oldPlant;
    private Scene scene;
    @BeforeEach void setup() {
        assertNull(DatabaseManager.getGameDatastore(),"Test requires intentionally unavailable datastore; never use live DB");
        oldEnable=Grasscutter.getConfig().server.game.enableScriptInBigWorld;
        oldCombat=GameData.getConfigGlobalCombat();
        Grasscutter.getConfig().server.game.enableScriptInBigWorld=false;
        oldOculus=GameData.getItemDataMap().put(OCULUS,JsonUtils.decode("{id:"+OCULUS+",itemType:'ITEM_MATERIAL',materialType:'MATERIAL_ELEM_CRYSTAL'}",ItemData.class));
        oldPlant=GameData.getItemDataMap().put(PLANT,JsonUtils.decode("{id:"+PLANT+",itemType:'ITEM_MATERIAL',materialType:'MATERIAL_NONE'}",ItemData.class));
        assertTrue(OpenWorldSpawnHelper.isPermanentGather(OCULUS));
        assertFalse(OpenWorldSpawnHelper.isPermanentGather(PLANT));
        scene=scene(OWNER);
    }
    @AfterEach void cleanup()throws Exception {
        var field=OpenWorldSpawnHelper.class.getDeclaredField("LOCAL_COOLDOWN");field.setAccessible(true);
        var cache=(Map<?,?>)field.get(null);
        cache.remove(OWNER+":"+SCENE+":"+GROUP+":"+CFG);
        cache.remove(OTHER+":"+SCENE+":"+GROUP+":"+CFG);
        restore(OCULUS,oldOculus);restore(PLANT,oldPlant);
        Grasscutter.getConfig().server.game.enableScriptInBigWorld=oldEnable;
        GameData.setConfigGlobalCombat(oldCombat);
    }
    private static void restore(int id,ItemData previous){
        if(previous==null)GameData.getItemDataMap().remove(id);else GameData.getItemDataMap().put(id,previous);
    }
    private Scene scene(int uid) {
        var player=new Player();player.setUid(uid);
        return new TestWorld.TestScene(TestWorld.create(player),SCENE,SceneType.SCENE_WORLD);
    }
    private void persist(int item,int refresh,long hoursAgo) {
        long now=System.currentTimeMillis()/1000;
        OpenWorldSpawnHelper.persistGather(OWNER,SCENE,GROUP,CFG,0,item,0,0,0,refresh,now-hoursAgo*3600);
    }
    private boolean blocked(){return OpenWorldSpawnHelper.isEntityRespawnBlocked(scene,GROUP,CFG);}
    @Test void specialtyRemainsBlockedDuringItsActual48hWithoutDatabase() {
        persist(PLANT,999921,20);
        assertTrue(blocked());
    }
    @Test void permanentOculusNeverExpiresFromLocalFallback() {
        persist(OCULUS,999900,240);
        assertTrue(blocked());
    }
    @Test void normalDailyGatherExpiresAfter24h() {
        persist(PLANT,999900,26);
        assertFalse(blocked());
    }
    @Test void currentRecordRemainsBlockedAndOtherOwnerUnaffected() {
        persist(PLANT,999900,1);
        assertTrue(blocked());
        assertFalse(OpenWorldSpawnHelper.isEntityRespawnBlocked(scene(OTHER),GROUP,CFG));
    }
    @Test void explicitClearRemovesLocalEntry() {
        persist(PLANT,999900,1);
        assertTrue(blocked());
        OpenWorldSpawnHelper.clearGroupEntityDeathRecord(scene,GROUP,CFG);
        assertFalse(blocked());
    }
}
