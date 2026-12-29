package emu.grasscutter.game.quest;

import org.junit.jupiter.api.Test;

/** Keep strict acceptance policy in the normal test suite as well as the standalone harness. */
final class StoryWalkStrictPolicyTest {
    @Test
    void syntheticEvidenceMustNeverMasqueradeAsCompleteGameplay() {
        StoryWalkStrictPolicyChecks.run();
    }
}
