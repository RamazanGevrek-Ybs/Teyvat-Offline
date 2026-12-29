package emu.grasscutter.game.dungeons.challenge.factory;

import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.Grasscutter;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.binout.config.ConfigGlobalCombat;
import emu.grasscutter.data.excels.dungeon.DungeonChallengeConfigData;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.SceneType;
import emu.grasscutter.game.world.TestWorld;
import emu.grasscutter.scripts.ScriptLib;
import emu.grasscutter.scripts.data.SceneGroup;
import emu.grasscutter.utils.JsonUtils;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(ServerResourceFixture.class)
final class MissingChallengeDataTest {
    private static final int ID=990411;
    private DungeonChallengeConfigData previous;
    private boolean oldEnable;
    private ConfigGlobalCombat oldCombat;
    @BeforeEach void setup(){
        oldEnable=Grasscutter.getConfig().server.game.enableScriptInBigWorld;
        oldCombat=GameData.getConfigGlobalCombat();
        Grasscutter.getConfig().server.game.enableScriptInBigWorld=false;
        previous=GameData.getDungeonChallengeConfigDataMap().remove(ID);
    }
    @AfterEach void cleanup(){
        if(previous==null) GameData.getDungeonChallengeConfigDataMap().remove(ID);
        else GameData.getDungeonChallengeConfigDataMap().put(ID,previous);
        Grasscutter.getConfig().server.game.enableScriptInBigWorld=oldEnable;
        GameData.setConfigGlobalCombat(oldCombat);
    }
    private void put(String type) {
        GameData.getDungeonChallengeConfigDataMap().put(ID,JsonUtils.decode(
                type==null ? "{id:"+ID+"}" : "{id:"+ID+",challengeType:'"+type+"'}",
                DungeonChallengeConfigData.class));
    }
    @Test void missingDataReturnsNoChallengeWithoutFabricatingType(){
        assertNull(ChallengeFactory.getChallenge(666,ID,300,26,888,1,null,null));
    }
    @Test void actualLuaEntryMissingDataReturnsExistingFailureCodeAndDoesNotStart(){
        var world=TestWorld.create(new Player());
        var scene=new TestWorld.TestScene(world,3,SceneType.SCENE_WORLD);
        var group=new SceneGroup();group.id=990012;
        var lib=new ScriptLib();lib.setSceneScriptManager(scene.getScriptManager());lib.setCurrentGroup(group);
        try {
            assertEquals(1,lib.ActiveChallenge(666,ID,300,26,888,1));
            assertNull(scene.getChallenge());
        } finally {lib.removeCurrentGroup();lib.removeSceneScriptManager();}
    }
    @Test void unknownOrNullTypeStillDoesNotCreateChallenge(){
        put("CHALLENGE_NONE");
        assertNull(ChallengeFactory.getChallenge(666,ID,300,26,888,1,null,null));
        put(null);
        assertNull(ChallengeFactory.getChallenge(666,ID,300,26,888,1,null,null));
    }
    @Test void validSurviveBuildsRealChallengeWithoutStarting(){
        put("CHALLENGE_SURVIVE");
        var c=ChallengeFactory.getChallenge(666,ID,300,26,888,1,null,null);
        assertNotNull(c);assertEquals(ID,c.getChallengeId());assertEquals(666,c.getChallengeIndex());
        assertEquals(300,c.getTimeLimit());assertFalse(c.inProgress());assertFalse(c.isSuccess());
    }
}
