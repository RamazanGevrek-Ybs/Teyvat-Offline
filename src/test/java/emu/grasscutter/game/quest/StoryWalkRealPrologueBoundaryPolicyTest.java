package emu.grasscutter.game.quest;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class StoryWalkRealPrologueBoundaryPolicyTest {
    private static final StoryWalkRealPrologueBoundaryPolicy.Condition PLOT =
            new StoryWalkRealPrologueBoundaryPolicy.Condition(
                    "QUEST_CONTENT_FINISH_PLOT", List.of(35104, 0));

    private static StoryWalkRealPrologueBoundaryPolicy.Step step(
            int main, int sub, String state,
            List<StoryWalkRealPrologueBoundaryPolicy.Condition> conditions) {
        return new StoryWalkRealPrologueBoundaryPolicy.Step(main, sub, state, conditions);
    }

    @Test void freshBootstrapAbsentIsNotCompletion() {
        assertEquals(StoryWalkRealPrologueBoundaryPolicy.Status.WAIT_FOR_BOOTSTRAP,
                StoryWalkRealPrologueBoundaryPolicy.evaluate(null));
    }

    @Test void actualObservedOpeningWaitsForClientPlot() {
        assertEquals(StoryWalkRealPrologueBoundaryPolicy.Status.BLOCKED_UNSUPPORTED_CLIENT_PLOT,
                StoryWalkRealPrologueBoundaryPolicy.evaluate(
                        step(351, 35104, "QUEST_STATE_UNFINISHED", List.of(PLOT))));
    }

    @Test void differentParamsOrAdditionalConditionsAreNotSilentlyTreatedAsKnown() {
        var different = new StoryWalkRealPrologueBoundaryPolicy.Condition(
                "QUEST_CONTENT_FINISH_PLOT", List.of(35105, 0));
        assertEquals(StoryWalkRealPrologueBoundaryPolicy.Status.BLOCKED_UNRECOGNIZED_CONDITION,
                StoryWalkRealPrologueBoundaryPolicy.evaluate(
                        step(351, 35104, "QUEST_STATE_UNFINISHED", List.of(different))));
        assertEquals(StoryWalkRealPrologueBoundaryPolicy.Status.BLOCKED_UNRECOGNIZED_CONDITION,
                StoryWalkRealPrologueBoundaryPolicy.evaluate(
                        step(351, 35104, "QUEST_STATE_UNFINISHED", List.of(PLOT, different))));
    }

    @Test void wrongParentOrSubQuestStops() {
        assertEquals(StoryWalkRealPrologueBoundaryPolicy.Status.BLOCKED_UNEXPECTED_QUEST_STATE,
                StoryWalkRealPrologueBoundaryPolicy.evaluate(
                        step(303, 35104, "QUEST_STATE_UNFINISHED", List.of(PLOT))));
        assertEquals(StoryWalkRealPrologueBoundaryPolicy.Status.BLOCKED_UNEXPECTED_QUEST_STATE,
                StoryWalkRealPrologueBoundaryPolicy.evaluate(
                        step(351, 35105, "QUEST_STATE_UNFINISHED", List.of(PLOT))));
    }

    @Test void failedStateIsNotWaitingOrFinished() {
        assertEquals(StoryWalkRealPrologueBoundaryPolicy.Status.BLOCKED_UNEXPECTED_QUEST_STATE,
                StoryWalkRealPrologueBoundaryPolicy.evaluate(
                        step(351, 35104, "QUEST_STATE_FAILED", List.of(PLOT))));
    }

    @Test void alreadyFinishedStateIsStillNotTraversalAcceptance() {
        assertEquals(
                StoryWalkRealPrologueBoundaryPolicy.Status.OBSERVED_NATURAL_SERVER_COMPLETION_UNVERIFIED,
                StoryWalkRealPrologueBoundaryPolicy.evaluate(
                        step(351, 35104, "QUEST_STATE_FINISHED", List.of(PLOT))));
    }
}
