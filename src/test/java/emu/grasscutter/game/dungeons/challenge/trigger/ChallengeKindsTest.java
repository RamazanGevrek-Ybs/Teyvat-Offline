package emu.grasscutter.game.dungeons.challenge.trigger;

import static org.junit.jupiter.api.Assertions.*;

import emu.grasscutter.game.dungeons.challenge.enums.ChallengeType;
import emu.grasscutter.game.dungeons.challenge.factory.*;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Every kind of challenge the one-time domains and the open world use has exactly one builder. */
final class ChallengeKindsTest {
    private static final List<ChallengeFactoryHandler> HANDLERS =
            List.of(
                    new KillAndGuardChallengeFactoryHandler(),
                    new KillMonsterCountChallengeFactoryHandler(),
                    new KillMonsterInTimeChallengeFactoryHandler(),
                    new KillMonsterTimeChallengeFactoryHandler(),
                    new KillMonsterFrozenLessChallengeFactoryHandler(),
                    new SurviveChallengeFactoryHandler(),
                    new TriggerInTimeChallengeFactoryHandler(),
                    new TriggerCountChallengeFactoryHandler(),
                    new KillMonsterCountInTimeIncChallengeFactoryHandler());

    @Test
    void eachKindHasOneBuilder() {
        for (var type :
                List.of(
                        ChallengeType.CHALLENGE_KILL_COUNT_FROZEN_LESS,
                        ChallengeType.CHALLENGE_TRIGGER_IN_TIME,
                        ChallengeType.CHALLENGE_TRIGGER_IN_TIME_FLY,
                        ChallengeType.CHALLENGE_TRIGGER_COUNT,
                        ChallengeType.CHALLENGE_KILL_COUNT_FAST,
                        ChallengeType.CHALLENGE_TIME_FLY)) {
            assertEquals(1, HANDLERS.stream().filter(h -> h.isThisType(type)).count(), "" + type);
        }
    }
}
