package emu.grasscutter.game.dungeons.challenge.factory;

import emu.grasscutter.game.dungeons.challenge.WorldChallenge;
import emu.grasscutter.game.dungeons.challenge.enums.ChallengeType;
import emu.grasscutter.game.dungeons.challenge.trigger.FrozenLimitTrigger;
import emu.grasscutter.game.dungeons.challenge.trigger.KillMonsterCountTrigger;
import emu.grasscutter.game.world.Scene;
import emu.grasscutter.scripts.data.SceneGroup;
import java.util.List;

/** Defeat a number of enemies without being frozen too often, as in the Temple of the Lion. */
public class KillMonsterFrozenLessChallengeFactoryHandler implements ChallengeFactoryHandler {
    @Override
    public boolean isThisType(ChallengeType challengeType) {
        // ActiveChallenge with 2, 6, 240014003, 7, 5, 0
        return challengeType == ChallengeType.CHALLENGE_KILL_COUNT_FROZEN_LESS;
    }

    @Override
    public WorldChallenge build(
            int challengeIndex,
            int challengeId,
            int groupId,
            int goal,
            int frozenLimit,
            int unused,
            Scene scene,
            SceneGroup group) {
        return new WorldChallenge(
                scene,
                scene.getScriptManager().getGroupById(groupId),
                challengeId,
                challengeIndex,
                List.of(goal, frozenLimit),
                0, // No time limit
                goal,
                List.of(new KillMonsterCountTrigger(), new FrozenLimitTrigger(frozenLimit)));
    }
}
