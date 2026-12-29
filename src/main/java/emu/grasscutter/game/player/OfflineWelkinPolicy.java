package emu.grasscutter.game.player;

import java.time.LocalDate;

/** Pure, calendar-day subscription plan. Clock rollback and malformed legacy state fail closed. */
public final class OfflineWelkinPolicy {
    private OfflineWelkinPolicy() {}

    public record Plan(LocalDate start, int duration, int remaining, int crystals, int primogems) {
        public boolean changes() { return crystals != 0 || primogems != 0; }
    }

    public static Plan next(LocalDate today, LocalDate previousStart, int previousDuration,
                            LocalDate latestClaim) {
        if (today == null || (latestClaim != null && latestClaim.isAfter(today))
                || (previousStart != null && previousStart.isAfter(today))
                || (previousStart == null && previousDuration != 0)
                || (previousStart != null && previousDuration <= 0)) {
            return null;
        }
        LocalDate start = previousStart;
        int duration = previousDuration;
        int crystals = 0;
        if (start == null) {
            start = today;
            duration = 30;
            crystals = 300;
        } else {
            LocalDate expiry = start.plusDays(duration);
            if (!today.isBefore(expiry)) {
                // Preserve the original 30-day cadence. Offline missed periods do not accumulate.
                long missed = java.time.temporal.ChronoUnit.DAYS.between(expiry, today);
                start = expiry.plusDays((missed / 30) * 30);
                duration = 30;
                crystals = 300;
            }
        }
        int remaining = Math.toIntExact(
                java.time.temporal.ChronoUnit.DAYS.between(today, start.plusDays(duration)));
        return new Plan(start, duration, remaining, crystals, today.equals(latestClaim) ? 0 : 90);
    }
}
