package emu.grasscutter.game.quest.content;

import static org.junit.jupiter.api.Assertions.*;

import emu.grasscutter.data.excels.quest.QuestData;
import org.junit.jupiter.api.Test;

final class ContentEnterDungeonTest {
    private static boolean matches(int[] expected, int... actual) {
        var condition = new QuestData.QuestContentCondition();
        condition.setParam(expected);
        return new ContentEnterDungeon().execute(null, condition, "", actual);
    }

    @Test void natlanSameDungeonDistinctPointsAreNotInterchangeable() {
        assertTrue(matches(new int[]{1213, 1307}, 1213, 1307));
        assertFalse(matches(new int[]{1213, 1307}, 1213, 1338));
        assertTrue(matches(new int[]{1213, 1338}, 1213, 1338));
        assertFalse(matches(new int[]{1213, 1338}, 1213, 1307));
    }

    @Test void correctPointCannotOverrideDifferentDungeon() {
        assertFalse(matches(new int[]{1213, 1307}, 1214, 1307));
    }

    @Test void authoredWildcardRemainsCompatible() {
        assertTrue(matches(new int[]{1213, 0}, 1213, 1338));
        assertTrue(matches(new int[]{1213}, 1213, 1338));
    }

    @Test void zeroAndMissingActualPointAreLegacyUnknownNotAnExactPointProof() {
        assertTrue(matches(new int[]{1213, 1307}, 1213, 0));
        assertTrue(matches(new int[]{1213, 1307}, 1213));
        assertFalse(matches(new int[]{1213, 1307}, 1214, 0));
    }

    @Test void malformedInputsCannotAdvance() {
        assertFalse(matches(new int[]{1213, 1307}));
        assertFalse(matches(new int[]{1213, 1307}, (int[]) null));
        assertFalse(matches(null, 1213, 1307));
        assertFalse(matches(new int[]{}, 1213, 1307));
        assertFalse(matches(new int[]{0, 1307}, 0, 1307));
        assertFalse(matches(new int[]{1213, -1}, 1213, 1307));
        assertFalse(matches(new int[]{1213, 1307}, 1213, -1));
    }
}
