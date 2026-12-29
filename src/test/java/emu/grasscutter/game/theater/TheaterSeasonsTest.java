package emu.grasscutter.game.theater;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class TheaterSeasonsTest {
    /** The rows of the 7.3 table: 1-33 and the test row 101. */
    private static final List<Integer> ROWS =
            IntStream.concat(IntStream.rangeClosed(1, 33), IntStream.of(101)).boxed().toList();

    private static final LocalDateTime OPENING = LocalDateTime.of(2027, 1, 4, 4, 0);

    private static TheaterSeasons.Season weekly(LocalDateTime now) {
        return TheaterSeasons.at(now, ROWS, "", false);
    }

    @Test
    void startsWithJuly2024AndChangesOnMondayAtFour() {
        assertEquals(3, weekly(LocalDateTime.of(2026, 12, 27, 20, 0)).scheduleId());
        assertEquals(3, weekly(LocalDateTime.of(2027, 1, 11, 3, 59)).scheduleId());
        assertEquals(4, weekly(LocalDateTime.of(2027, 1, 11, 4, 0)).scheduleId());
    }

    @Test
    void startsAgainAfterDecember2026() {
        assertEquals(32, weekly(OPENING.plusWeeks(29)).scheduleId());
        assertEquals(3, weekly(OPENING.plusWeeks(30)).scheduleId());
    }

    @Test
    void aSeasonLastsOneWeekAndTheFirstOneUntilTheEndOfTheOpeningWeek() {
        var season = weekly(LocalDateTime.of(2027, 1, 13, 12, 0));
        assertEquals(OPENING.plusWeeks(1), season.start());
        assertEquals(OPENING.plusWeeks(2), season.end());
        assertEquals(
                OPENING.plusWeeks(1), weekly(LocalDateTime.of(2026, 12, 27, 20, 0)).end());
    }

    @Test
    void canChangeMonthly() {
        var january = TheaterSeasons.at(LocalDateTime.of(2027, 1, 31, 12, 0), ROWS, "", true);
        assertEquals(3, january.scheduleId());
        assertEquals(LocalDateTime.of(2027, 2, 1, 4, 0), january.end());
        assertEquals(
                4,
                TheaterSeasons.at(LocalDateTime.of(2027, 2, 1, 4, 0), ROWS, "", true).scheduleId());
    }

    @Test
    void theConfigCanKeepOneSeason() {
        assertEquals(32, TheaterSeasons.at(OPENING, ROWS, "2026-12", false).scheduleId());
        assertEquals(32, TheaterSeasons.at(OPENING.plusWeeks(5), ROWS, "2026-12", false).scheduleId());
        assertEquals(9, TheaterSeasons.ofMonth("2025-01", ROWS));
    }

    @Test
    void anUnknownMonthRotates() {
        for (var month : new String[] {"2027-01", "2024-06", "December", " ", null}) {
            assertEquals(3, TheaterSeasons.at(OPENING, ROWS, month, false).scheduleId());
        }
    }

    @Test
    void leavesOutTestRowsAndTheUnfinishedSeason() {
        var seasons = TheaterSeasons.playable(ROWS);
        assertEquals(30, seasons.size());
        assertEquals(3, seasons.get(0));
        assertEquals(32, seasons.get(29));
    }

    @Test
    void noSeasonWithoutData() {
        assertNull(TheaterSeasons.at(OPENING, List.of(), "", false));
    }
}
