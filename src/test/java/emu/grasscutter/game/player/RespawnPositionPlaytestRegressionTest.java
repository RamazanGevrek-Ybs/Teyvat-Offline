package emu.grasscutter.game.player;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.Gson;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.binout.ScenePointEntry;
import emu.grasscutter.data.common.PointData;
import emu.grasscutter.game.systems.TestPlayers;
import emu.grasscutter.game.managers.stamina.StaminaManager;
import emu.grasscutter.game.world.Position;
import emu.grasscutter.game.world.World;
import emu.grasscutter.game.world.data.TeleportProperties;
import emu.grasscutter.game.props.EnterReason;
import emu.grasscutter.net.proto.EnterTypeOuterClass.EnterType;
import java.lang.reflect.Field;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(ServerResourceFixture.class)
class RespawnPositionPlaytestRegressionTest {
    private static final int SCENE = 3;
    private static final int STATUE = 65001;
    private static final int WAYPOINT = 65002;

    @AfterEach void cleanup() {
        for (int point : new int[]{STATUE, WAYPOINT})
            GameData.getScenePointEntryMap().remove((SCENE << 16) + point);
    }
    private void point(int id, String type, int spring, float x) {
        var data = new Gson().fromJson("""
                {"$type":"%s","maxSpringVolume":%d,"pos":{"x":%f,"y":9,"z":0},"tranPos":{"x":%f,"y":9,"z":0}}
                """.formatted(type,spring,x,x), PointData.class);
        data.setId(id);
        GameData.getScenePointEntryMap().put((SCENE << 16)+id,new ScenePointEntry(SCENE,data));
    }
    private TestPlayers.TestPlayer player() throws Exception {
        var player = new TestPlayers.TestPlayer(TestPlayers.server(), 991541);
        player.setSceneId(SCENE);
        player.getPosition().set(10,0,0);
        Field f=Player.class.getDeclaredField("staminaManager"); f.setAccessible(true);
        f.set(player,new StaminaManager(player));
        return player;
    }
    @Test void unlockedObfuscatedStatueIsSafeRespawnDestination() throws Exception {
        point(STATUE,"KDEHKECBDBO",50000,20);
        var player=player(); player.getUnlockedScenePoints(SCENE).add(STATUE);
        Position respawn=RespawnPositionHelper.find(player);
        assertEquals(20f,respawn.getX());
        assertEquals(9f,respawn.getY());
        assertEquals(10f,player.getPosition().getX(),"lookup must not mutate player");
    }
    @Test void lockedStatueDoesNotOverrideUnlockedWaypoint() throws Exception {
        point(STATUE,"KDEHKECBDBO",50000,20); point(WAYPOINT,"TransPointNormal",0,100);
        var player=player(); player.getUnlockedScenePoints(SCENE).add(WAYPOINT);
        assertEquals(100f,RespawnPositionHelper.find(player).getX());
    }
    @Test void teamRespawnUsesExistingWorldReentryLifecycle() throws Exception {
        var player=player();
        final TeleportProperties[] observed = {null};
        player.setWorld(new World(player) {
            @Override public boolean transferPlayerToScene(Player target,TeleportProperties props) {
                observed[0]=props; return true;
            }
        });
        player.getTeamManager().respawnTeam();
        assertNotNull(observed[0],"must use same scene lifecycle as ordinary scene respawn");
        assertEquals(EnterReason.Revival,observed[0].getEnterReason());
        assertEquals(EnterType.EnterType_ENTER_GOTO,observed[0].getEnterType());
        assertEquals(SCENE,observed[0].getSceneId());
    }
}
