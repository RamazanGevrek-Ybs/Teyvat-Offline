package emu.grasscutter.game.quest;

import java.util.List;

/** Test-only conservative policy: initial actual scene entry, then observed prologue boundary. */
final class StoryWalkRealPrologueBoundaryPolicy {
    enum Status {
        WAIT_FOR_BOOTSTRAP,
        BLOCKED_UNSUPPORTED_CLIENT_PLOT,
        BLOCKED_UNRECOGNIZED_CONDITION,
        BLOCKED_UNEXPECTED_QUEST_STATE,
        OBSERVED_NATURAL_SERVER_COMPLETION_UNVERIFIED
    }

    record Condition(String type, List<Integer> params) {
        Condition { params = List.copyOf(params); }
    }

    record Step(int main, int sub, String state, List<Condition> conditions) {
        Step { conditions = List.copyOf(conditions); }
    }

    static Status evaluate(Step step) {
        if (step == null) return Status.WAIT_FOR_BOOTSTRAP;
        if (step.main() != 351 || step.sub() != 35104) {
            return Status.BLOCKED_UNEXPECTED_QUEST_STATE;
        }
        if ("QUEST_STATE_FINISHED".equals(step.state())) {
            // Observed state is evidence, not proof of a rendered opening or completed traversal.
            return Status.OBSERVED_NATURAL_SERVER_COMPLETION_UNVERIFIED;
        }
        if (!"QUEST_STATE_UNFINISHED".equals(step.state())) {
            return Status.BLOCKED_UNEXPECTED_QUEST_STATE;
        }
        if (step.conditions().equals(List.of(new Condition(
                "QUEST_CONTENT_FINISH_PLOT", List.of(35104, 0))))) {
            return Status.BLOCKED_UNSUPPORTED_CLIENT_PLOT;
        }
        return Status.BLOCKED_UNRECOGNIZED_CONDITION;
    }
}
