package emu.grasscutter.game.dungeons.challenge.factory;

import emu.grasscutter.game.dungeons.challenge.WorldChallenge;
import emu.grasscutter.game.dungeons.challenge.enums.ChallengeType;
import emu.grasscutter.game.dungeons.challenge.trigger.TriggerGroupTriggerTrigger;
import emu.grasscutter.game.world.Scene;
import emu.grasscutter.scripts.data.SceneGroup;
import java.util.List;

/** Do something a number of times, without a time limit, such as defeating three camp leaders. */
public class TriggerCountChallengeFactoryHandler implements ChallengeFactoryHandler {
    @Override
    public boolean isThisType(ChallengeType challengeType) {
        // ActiveChallenge with 101, 2005010, 3, 123, 4, 1
        return challengeType == ChallengeType.CHALLENGE_TRIGGER_COUNT;
    }

    @Override
    public WorldChallenge build(
            int challengeIndex,
            int challengeId,
            int eventType,
            int triggerTag,
            int goal,
            int alreadyDone,
            Scene scene,
            SceneGroup group) {
        return new WorldChallenge(
                scene,
                group,
                challengeId,
                challengeIndex,
                List.of(goal),
                0, // No time limit
                goal,
                List.of(
                        new TriggerGroupTriggerTrigger(
                                Integer.toString(triggerTag), 1, alreadyDone)));
    }
}
