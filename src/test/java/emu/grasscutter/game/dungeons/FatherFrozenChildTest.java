package emu.grasscutter.game.dungeons;

import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.dungeon.DungeonChallengeConfigData;
import emu.grasscutter.game.dungeons.challenge.*;
import emu.grasscutter.game.dungeons.challenge.factory.ChallengeFactory;
import emu.grasscutter.game.dungeons.challenge.trigger.FrozenLimitTrigger;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.SceneType;
import emu.grasscutter.game.systems.TestPlayers;
import emu.grasscutter.game.world.TestWorld;
import emu.grasscutter.game.world.World;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.scripts.ScriptLoader;
import emu.grasscutter.scripts.data.SceneGroup;
import emu.grasscutter.utils.JsonUtils;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(ServerResourceFixture.class)
final class FatherFrozenChildTest {
    static final int FROZEN_ID = 992771;
    static final int SURVIVE_ID = 992772;
    final Player host = new TestPlayers.TestPlayer(TestPlayers.server(), 992773);
    final TestWorld.TestScene scene = new TestWorld.TestScene(new World(host), 992774, SceneType.SCENE_DUNGEON) {
        @Override public void broadcastPacket(BasePacket packet) {}
        @Override public int getSceneTimeSeconds() { return 100; }
    };
    final SceneGroup group = SceneGroup.of(201051003);
    DungeonChallengeConfigData priorFrozen, priorSurvive;

    @BeforeAll static void lua() throws Exception { ScriptLoader.init(); }

    @BeforeEach void setupData() {
        var data = GameData.getDungeonChallengeConfigDataMap();
        priorFrozen = data.put(FROZEN_ID, JsonUtils.decode("{id:992771,challengeType:'CHALLENGE_KILL_COUNT_FROZEN_LESS'}", DungeonChallengeConfigData.class));
        priorSurvive = data.put(SURVIVE_ID, JsonUtils.decode("{id:992772,challengeType:'CHALLENGE_SURVIVE'}", DungeonChallengeConfigData.class));
    }
    @AfterEach void restoreData() {
        var data = GameData.getDungeonChallengeConfigDataMap();
        if (priorFrozen == null) data.remove(FROZEN_ID); else data.put(FROZEN_ID, priorFrozen);
        if (priorSurvive == null) data.remove(SURVIVE_ID); else data.put(SURVIVE_ID, priorSurvive);
    }

    @Test void activeFrozenChildFailsFatherOnlyAboveItsLimit() {
        var father = father(1);
        var child = frozen(father, 5, 2, 1);
        father.start();
        scene.getChallenge().onAvatarFrozen();
        scene.getChallenge().onAvatarFrozen();
        assertTrue(child.inProgress());
        assertTrue(father.inProgress());
        scene.getChallenge().onAvatarFrozen();
        assertFalse(child.inProgress());
        assertFalse(child.isSuccess());
        assertFalse(father.inProgress());
        assertFalse(father.isSuccess());
        assertEquals(1, father.getFailSum());
    }

    @Test void multipleChildrenWithDifferentLimitsPreserveIndividualWeightAndStopState() {
        var father = father(3);
        var first = frozen(father, 5, 0, 1);
        var second = frozen(father, 6, 2, 2);
        father.start();
        scene.getChallenge().onAvatarFrozen();
        assertFalse(first.inProgress());
        assertTrue(second.inProgress());
        assertEquals(1, father.getFailSum());
        scene.getChallenge().onAvatarFrozen();
        assertEquals(1, father.getFailSum());
        assertTrue(father.inProgress());
        scene.getChallenge().onAvatarFrozen();
        assertFalse(second.inProgress());
        assertFalse(father.inProgress());
        assertFalse(father.isSuccess());
        assertEquals(3, father.getFailSum());
        scene.getChallenge().onAvatarFrozen();
        assertEquals(3, father.getFailSum());
    }

    @Test void preStartAndPostStopReportsDoNotCountOrRevive() {
        var father = father(1);
        var child = frozen(father, 5, 1, 1);
        scene.getChallenge().onAvatarFrozen();
        assertEquals(0, father.getFailSum());
        father.start();
        scene.getChallenge().onAvatarFrozen();
        assertTrue(child.inProgress());
        father.abortQuiet();
        scene.getChallenge().onAvatarFrozen();
        assertEquals(0, father.getFailSum());
        assertFalse(child.inProgress());
        assertFalse(father.inProgress());
    }

    @Test void unrelatedSurvivalChildKeepsItsExistingBehavior() {
        var father = father(1);
        var child = father.attach(7, SURVIVE_ID, new int[]{60,0,0,0}, 1,1);
        father.start();
        for(int i=0;i<5;i++) scene.getChallenge().onAvatarFrozen();
        assertTrue(child.inProgress());
        assertTrue(father.inProgress());
        assertEquals(0, father.getFailSum());
    }

    @Test void ordinaryNonCompositeFrozenChallengeStillFailsAfterLimit() {
        // Factory-produced trigger, but explicitly provide same fixture group when no script assets.
        var built = ChallengeFactory.getChallenge(5, FROZEN_ID, group.id, 7, 1, 0, scene, group);
        assertNotNull(built);
        assertTrue(built.getChallengeTriggers().stream().anyMatch(FrozenLimitTrigger.class::isInstance));
        var ordinary = new WorldChallenge(scene, group, FROZEN_ID, 5, built.getParamList(),
                built.getTimeLimit(), built.getGoal(), built.getChallengeTriggers());
        scene.setChallenge(ordinary);
        ordinary.start();
        scene.getChallenge().onAvatarFrozen();
        assertTrue(ordinary.inProgress());
        scene.getChallenge().onAvatarFrozen();
        assertFalse(ordinary.inProgress());
        assertFalse(ordinary.isSuccess());
    }

    private FatherChallenge father(int failCount) {
        var f = new FatherChallenge(scene, group, 10, 11, 400, 2, failCount);
        scene.setChallenge(f);
        return f;
    }
    private ChildChallenge frozen(FatherChallenge father, int index, int limit, int weight) {
        var c = father.attach(index, FROZEN_ID, new int[]{group.id,7,limit,0}, 1,weight);
        assertTrue(c.getChallengeTriggers().stream().anyMatch(FrozenLimitTrigger.class::isInstance));
        return c;
    }
}
