package emu.grasscutter.game.theater;

import java.time.DateTimeException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.Collection;
import java.util.List;

/**
 * Which season of the Imaginarium Theater is on stage.
 *
 * <p>The rotation starts with July 2024, goes on to the newest season and then starts again. It
 * changes every Monday at 04:00, or on the first of the month. The config can name one season that
 * stays instead.
 */
public final class TheaterSeasons {
    /** The first real season. The two rows before it hold no released season. */
    static final int OLDEST = 3;

    private static final YearMonth OLDEST_MONTH = YearMonth.of(2024, 7);

    /** December 2026, the newest season whose enemies are all known. */
    static final int NEWEST = 32;

    private static final LocalTime CHANGE = LocalTime.of(4, 0);
    /** The Monday of the first full week. The first season is on stage before it, too. */
    private static final LocalDate OPENING = LocalDate.of(2027, 1, 4);

    private TheaterSeasons() {}

    /** A season with the time it is on stage, both in server time. */
    public record Season(int scheduleId, LocalDateTime start, LocalDateTime end) {}

    /** The seasons that are played, oldest first. */
    static List<Integer> playable(Collection<Integer> scheduleIds) {
        return scheduleIds.stream()
                .filter(id -> id >= OLDEST && id <= NEWEST)
                .distinct()
                .sorted()
                .toList();
    }

    /** The season of a month written as "2026-12", or 0 when there is none. */
    static int ofMonth(String month, Collection<Integer> scheduleIds) {
        if (month == null || month.isBlank()) return 0;
        try {
            // There is one season per month without a gap, so the id follows from the month.
            long id = OLDEST + ChronoUnit.MONTHS.between(OLDEST_MONTH, YearMonth.parse(month.trim()));
            return playable(scheduleIds).stream().filter(s -> s == id).findFirst().orElse(0);
        } catch (DateTimeException e) {
            return 0;
        }
    }

    /**
     * The season on stage at {@code now}, or null when the game data holds none.
     *
     * @param fixedMonth the season that stays, as "2026-12"; empty or unknown rotates
     * @param monthly change on the first of the month instead of every Monday
     */
    public static Season at(
            LocalDateTime now, Collection<Integer> scheduleIds, String fixedMonth, boolean monthly) {
        var seasons = playable(scheduleIds);
        if (seasons.isEmpty()) return null;

        var day = now.minusHours(CHANGE.getHour()).toLocalDate();
        LocalDate start;
        LocalDate end;
        long passed;
        if (monthly) {
            var first = OPENING.withDayOfMonth(1);
            start = day.withDayOfMonth(1);
            passed = Math.max(0, ChronoUnit.MONTHS.between(first, start));
            end = (start.isBefore(first) ? first : start).plusMonths(1);
        } else {
            start = day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            passed = Math.max(0, ChronoUnit.WEEKS.between(OPENING, start));
            end = (start.isBefore(OPENING) ? OPENING : start).plusWeeks(1);
        }

        int fixed = ofMonth(fixedMonth, scheduleIds);
        int season = fixed != 0 ? fixed : seasons.get((int) (passed % seasons.size()));
        return new Season(season, start.atTime(CHANGE), end.atTime(CHANGE));
    }
}
