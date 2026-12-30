package emu.grasscutter.game.dungeons;

import static org.junit.jupiter.api.Assertions.*;

import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.dungeon.DungeonChallengeConfigData;
import emu.grasscutter.game.dungeons.challenge.WorldChallenge;
import emu.grasscutter.game.props.SceneType;
import emu.grasscutter.game.systems.TestPlayers;
import emu.grasscutter.game.world.TestWorld;
import emu.grasscutter.game.world.World;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.scripts.ScriptLib;
import emu.grasscutter.scripts.data.SceneGroup;
import emu.grasscutter.server.game.GameServer;
import emu.grasscutter.utils.JsonUtils;
import java.util.List;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(ServerResourceFixture.class)
final class FatherChallengeBusyAdmissionTest {
    private static final int FATHER=991917, CHILD=991918, SURVIVE=991919;
    private final GameServer server=TestPlayers.server();
    private final QuietScene scene=new QuietScene(new World(new TestPlayers.TestPlayer(server,991916)));
    private final ScriptLib lib=new ScriptLib();
    private DungeonChallengeConfigData previous;

    @BeforeEach
    void setup() {
        previous=GameData.getDungeonChallengeConfigDataMap().put(SURVIVE,
            JsonUtils.decode("{id:"+SURVIVE+",challengeType:'CHALLENGE_SURVIVE'}",DungeonChallengeConfigData.class));
        lib.setSceneScriptManager(scene.getScriptManager());
        lib.setCurrentGroup(SceneGroup.of(991920));
    }

    @AfterEach
    void cleanup() {
        lib.removeCurrentGroup();
        lib.removeSceneScriptManager();
        if(previous==null)GameData.getDungeonChallengeConfigDataMap().remove(SURVIVE);
        else GameData.getDungeonChallengeConfigDataMap().put(SURVIVE,previous);
    }

    @Test
    void busySceneRetainsExactPendingFatherAndChildrenForLaterRetry() {
        var existing=new WorldChallenge(scene,SceneGroup.of(991921),99,88,List.of(),10,1,List.of());
        scene.setChallenge(existing);
        existing.start();
        assertTrue(existing.inProgress());

        assertEquals(0,lib.CreateFatherChallenge(FATHER,776,20,null));
        assertEquals(0,lib.AttachChildChallenge(FATHER,CHILD,SURVIVE,new int[]{5,0,0,0},null,null));
        var pending=scene.getScriptManager().getPendingFatherChallenges().get(FATHER);
        assertEquals(1,pending.getChildren().size());

        assertEquals(1,lib.StartFatherChallenge(FATHER));
        assertSame(existing,scene.getChallenge());
        assertTrue(existing.inProgress());
        assertSame(pending,scene.getScriptManager().getPendingFatherChallenges().get(FATHER));
        assertFalse(pending.inProgress());
        assertFalse(pending.getChildren().getFirst().inProgress());

        existing.fail();
        assertEquals(0,lib.StartFatherChallenge(FATHER));
        assertSame(pending,scene.getChallenge());
        assertTrue(pending.inProgress());
        assertTrue(pending.getChildren().getFirst().inProgress());
        assertFalse(scene.getScriptManager().getPendingFatherChallenges().containsKey(FATHER));
    }

    @Test
    void normalStartConsumesPendingExactlyOnce() {
        assertEquals(0,lib.CreateFatherChallenge(FATHER,776,20,null));
        assertEquals(0,lib.AttachChildChallenge(FATHER,CHILD,SURVIVE,new int[]{5,0,0,0},null,null));
        var pending=scene.getScriptManager().getPendingFatherChallenges().get(FATHER);
        assertEquals(0,lib.StartFatherChallenge(FATHER));
        assertEquals(1,lib.StartFatherChallenge(FATHER));
        assertSame(pending,scene.getChallenge());
        assertTrue(pending.inProgress());
        assertTrue(pending.getChildren().getFirst().inProgress());
        assertFalse(scene.getScriptManager().getPendingFatherChallenges().containsKey(FATHER));
    }

    @Test
    void unknownPendingDoesNotReplaceRunningChallenge() {
        var existing=new WorldChallenge(scene,SceneGroup.of(991921),99,88,List.of(),10,1,List.of());
        scene.setChallenge(existing);
        existing.start();
        assertEquals(1,lib.StartFatherChallenge(FATHER));
        assertSame(existing,scene.getChallenge());
        assertTrue(existing.inProgress());
    }

    private static final class QuietScene extends TestWorld.TestScene {
        QuietScene(World world){super(world,991922,SceneType.SCENE_DUNGEON);}
        @Override public void broadcastPacket(BasePacket packet){}
    }
}
