package emu.grasscutter.game.city;

import static org.junit.jupiter.api.Assertions.*;

import java.time.ZonedDateTime;
import java.util.function.IntUnaryOperator;
import org.junit.jupiter.api.Test;

class CityReputationManagerTest {
    /** Level 1 needs 400 points, level 2 needs 420, level 3 is the last. */
    private static final IntUnaryOperator NEED =
            level -> level == 1 ? 400 : level == 2 ? 420 : 0;

    @Test
    void pointsRaiseTheLevelAndTheRestStays() {
        var data = new CityReputationData();
        CityReputationManager.addPoints(data, 399, NEED);
        assertEquals(1, data.getLevel());
        CityReputationManager.addPoints(data, 11, NEED);
        assertEquals(2, data.getLevel());
        assertEquals(10, data.getExp());
    }

    @Test
    void manyPointsPassSeveralLevelsAndStopAtTheLast() {
        var data = new CityReputationData();
        CityReputationManager.addPoints(data, 5000, NEED);
        assertEquals(3, data.getLevel());
        assertEquals(0, data.getExp());
    }

    @Test
    void requestsChangeOnMondayAtFour() {
        var monday = ZonedDateTime.parse("2026-12-28T04:00:00+01:00");
        assertEquals(
                monday,
                CityReputationManager.nextWeek(ZonedDateTime.parse("2026-12-26T16:00:00+01:00")));
        assertEquals(monday, CityReputationManager.nextWeek(monday.minusMinutes(1)));
        assertEquals(monday.plusWeeks(1), CityReputationManager.nextWeek(monday));
    }

    @Test
    void negativePointsChangeNothing() {
        var data = new CityReputationData();
        CityReputationManager.addPoints(data, -50, NEED);
        assertEquals(0, data.getExp());
    }
}
