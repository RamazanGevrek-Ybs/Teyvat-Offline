package emu.grasscutter.game.theater;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class TheaterRecordTest {
    private static TheaterRun run(int season, boolean... stars) {
        var run = new TheaterRun(season, 1, 3, 0, 0, List.of(1), List.of());
        for (boolean star : stars) {
            run.winAct(0, star, 50, Map.of());
            run.nextAct();
        }
        return run;
    }

    @Test
    void keepsTheBestRunOfTheSeason() {
        var record = new TheaterRecord();
        record.add(run(3, true, false), 1);
        record.add(run(3, true), 1);
        assertEquals(2, record.getBestAct());
        assertEquals(1, record.getStarActs().size());
        assertTrue(record.canTakeAct(2));
        assertFalse(record.canTakeAct(3));
        assertFalse(record.canTakeAct(0));
        record.getTakenActs().add(2);
        assertFalse(record.canTakeAct(2));
        assertTrue(record.canTakeFirstAct(2));
    }

    @Test
    void anotherSeasonKeepsOnlyTheFirstTimeRewards() {
        var record = new TheaterRecord();
        record.add(run(3, true, true, true), 1);
        record.getTakenActs().add(1);
        record.getTakenFirstActs().add(1);
        record.setSeason(4);
        assertEquals(0, record.getBestAct());
        assertEquals(0, record.getStarActs().size());
        assertTrue(record.getTakenActs().isEmpty());
        assertFalse(record.canTakeFirstAct(1));
        assertTrue(record.canTakeFirstAct(3));
        assertEquals(List.of(1), record.getFinishedLevels());
    }

    @Test
    void anActPlayedAgainCountsOnce() {
        var run = new TheaterRun(3, 1, 3, 0, 0, List.of(1), List.of());
        run.winAct(0, true, 50, Map.of());
        assertTrue(run.restartAct());
        assertEquals(0, run.starActs().size());
        run.winAct(0, false, 70, Map.of());
        assertEquals(0, run.starActs().size());
        assertEquals(70, run.totalSeconds());
    }

    @Test
    void oneLunarArcanaCardIsDrawnEachSeason() {
        var record = new TheaterRecord();
        record.setSeason(32);
        assertTrue(record.drawTarotCard(12));
        assertFalse(record.drawTarotCard(7));
        record.setSeason(33);
        assertTrue(record.drawTarotCard(12));
        assertEquals(Map.of(12, 2), record.getTarotCards());
    }
}
