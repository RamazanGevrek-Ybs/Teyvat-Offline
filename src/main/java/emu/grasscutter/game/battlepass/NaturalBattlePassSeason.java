package emu.grasscutter.game.battlepass;
import emu.grasscutter.utils.GameDay;

/** The permanent offline pass shares the immutable first-account UTC epoch with the calendar. */
final class NaturalBattlePassSeason {
    static final String ENV = "TEYVAT_NATURAL_BP_ANCHOR";
    static final long WEEK = 7L * 86400;
    static final long SEASON = 6 * WEEK;
    record Window(int anchor, int begin, int end, int cycleBegin, int cycleEnd, int dayKey) {}
    private NaturalBattlePassSeason() {}
    static int configuredAnchor() { return parseAnchor(System.getenv(ENV)); }
    static int parseAnchor(String raw) {
        if (raw == null || !raw.matches("[1-9][0-9]{0,9}"))
            throw new IllegalStateException("Missing/invalid permanent BP anchor");
        long a = Long.parseLong(raw);
        if (a <= 0 || a + SEASON > Integer.MAX_VALUE)
            throw new IllegalStateException("Permanent BP anchor outside supported epoch");
        return (int) a;
    }
    static Window window(long now) { return window(now, configuredAnchor()); }
    static Window window(long now, int anchor) {
        if (anchor <= 0 || now < anchor || now > Integer.MAX_VALUE - SEASON)
            throw new IllegalStateException("Permanent BP clock outside supported anchor");
        long begin = anchor + Math.floorDiv(now-anchor, SEASON)*SEASON;
        long week = begin + Math.floorDiv(now-begin,WEEK)*WEEK;
        return new Window(anchor,(int)begin,(int)(begin+SEASON-1),(int)week,(int)(week+WEEK-1),GameDay.dateKey(now));
    }
}
