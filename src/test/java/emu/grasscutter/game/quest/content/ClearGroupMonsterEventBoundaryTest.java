package emu.grasscutter.game.quest.content;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/** Actual pinned content-handler event-source guard; synthetic group IDs, no game assets. */
final class ClearGroupMonsterEventBoundaryTest {
    @Test void exactTargetGroupIsRequiredBeforeAnySceneClearPredicate() {
        assertFalse(ContentClearGroupMonster.matchesGroupEvent(101));
        assertFalse(ContentClearGroupMonster.matchesGroupEvent(0, 0));
        assertFalse(ContentClearGroupMonster.matchesGroupEvent(101, 102));
        assertTrue(ContentClearGroupMonster.matchesGroupEvent(101, 101));
    }
}
