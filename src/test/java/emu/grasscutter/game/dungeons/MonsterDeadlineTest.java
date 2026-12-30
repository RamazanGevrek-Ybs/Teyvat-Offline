package emu.grasscutter.game.dungeons;

import static org.junit.jupiter.api.Assertions.*;

import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.excels.monster.MonsterData;
import emu.grasscutter.game.dungeons.challenge.WorldChallenge;
import emu.grasscutter.game.dungeons.challenge.trigger.*;
import emu.grasscutter.game.entity.EntityMonster;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.SceneType;
import emu.grasscutter.game.systems.TestPlayers;
import emu.grasscutter.game.world.Position;
import emu.grasscutter.game.world.TestWorld;
import emu.grasscutter.game.world.World;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.scripts.ScriptLoader;
import emu.grasscutter.scripts.data.SceneGroup;
import emu.grasscutter.utils.JsonUtils;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(ServerResourceFixture.class)
final class MonsterDeadlineTest {
    private final Player host = new TestPlayers.TestPlayer(TestPlayers.server(), 992765);
    private final ClockScene scene = new ClockScene(new World(host));
    private final SceneGroup group = SceneGroup.of(242001001);

    @BeforeAll static void lua() throws Exception { ScriptLoader.init(); }

    @Test void lateFinalKillCannotFinishBeforePeriodicTimeout() {
        var c = challenge(1, List.of(new KillMonsterCountTrigger(), new InTimeTrigger()));
        scene.now = 111;
        c.onMonsterDeath(monster(group.id, 10));
        assertFalse(c.inProgress());
        assertFalse(c.isSuccess());
        assertEquals(0, c.getScore().get());
    }

    @Test void exactlyAtDeadlineIsStillValidAsInPeriodicRule() {
        var c = challenge(1, List.of(new KillMonsterCountTrigger(), new InTimeTrigger()));
        scene.now = 110;
        c.onMonsterDeath(monster(group.id, 10));
        assertFalse(c.inProgress());
        assertTrue(c.isSuccess());
        assertEquals(1, c.getScore().get());
    }

    @Test void lateNonFinalKillCannotRefreshAnExpiredTimer() {
        var c = challenge(2, List.of(new KillMonsterCountTrigger(), new InTimeTrigger(),
            new KillMonsterTimeIncTrigger(10, 0)));
        scene.now = 111;
        c.onMonsterDeath(monster(group.id, 10));
        assertFalse(c.inProgress());
        assertFalse(c.isSuccess());
        assertEquals(0, c.getScore().get());
        assertEquals(10, c.getTimeLimit());
    }

    @Test void validNonFinalKillRefreshesTimerAndLateOriginalDeadlineRemainsValid() {
        var c = challenge(2, List.of(new KillMonsterCountTrigger(), new InTimeTrigger(),
            new KillMonsterTimeIncTrigger(10, 0)));
        scene.now = 107;
        c.onMonsterDeath(monster(group.id, 10));
        assertEquals(17, c.getTimeLimit());
        assertTrue(c.inProgress());
        scene.now = 115;
        c.onMonsterDeath(monster(group.id, 11));
        assertTrue(c.isSuccess());
        assertEquals(2, c.getScore().get());
    }

    @Test void lateExactTargetCannotFinish() {
        var c = challenge(1, List.of(new KillMonsterTrigger(10), new InTimeTrigger()));
        scene.now = 111;
        c.onMonsterDeath(monster(group.id, 10));
        assertFalse(c.inProgress());
        assertFalse(c.isSuccess());
    }

    @Test void validExactTargetStillFinishes() {
        var c = challenge(1, List.of(new KillMonsterTrigger(10), new InTimeTrigger()));
        scene.now = 109;
        c.onMonsterDeath(monster(group.id, 11));
        assertTrue(c.inProgress());
        c.onMonsterDeath(monster(group.id, 10));
        assertTrue(c.isSuccess());
    }

    @Test void noDeadlineTriggerDoesNotChangeExistingUntimedObjective() {
        var c = challenge(1, List.of(new KillMonsterCountTrigger()));
        scene.now = 111;
        c.onMonsterDeath(monster(group.id, 10));
        assertTrue(c.isSuccess());
    }

    @Test void unrelatedGroupDoesNotTouchDeadlineOrProgress() {
        var c = challenge(1, List.of(new KillMonsterCountTrigger(), new InTimeTrigger()));
        scene.now = 111;
        c.onMonsterDeath(monster(group.id + 1, 10));
        assertTrue(c.inProgress());
        assertEquals(0, c.getScore().get());
        c.onCheckTimeOut();
        assertFalse(c.inProgress());
        assertFalse(c.isSuccess());
    }

    private WorldChallenge challenge(int goal, List<ChallengeTrigger> triggers) {
        scene.now = 100;
        var c = new WorldChallenge(scene, group, 5, 1001, List.of(), 10, goal, triggers);
        scene.setChallenge(c);
        c.start();
        return c;
    }
    private EntityMonster monster(int groupId, int configId) {
        var data = JsonUtils.decode("{id:992766,hpBase:10}", MonsterData.class);
        var m = new EntityMonster(scene, data, new Position(), new Position(), 1) {
            @Override public void initAbilities() {}
        };
        m.setGroupId(groupId);
        m.setConfigId(configId);
        return m;
    }
    private static final class ClockScene extends TestWorld.TestScene {
        int now;
        ClockScene(World w) { super(w, 992767, SceneType.SCENE_DUNGEON); }
        @Override public int getSceneTimeSeconds() { return now; }
        @Override public void broadcastPacket(BasePacket packet) {}
    }
}
