package emu.grasscutter.game.theater;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class TheaterMedalMigrationTest {
    private static final int UID = 10201;

    @Test void defaultNeverResetsEvenHistoricalValue() {
        assertFalse(TheaterMedalMigration.shouldReset(List.of(), UID, 10000, new TheaterRecord(), null));
        assertFalse(TheaterMedalMigration.shouldReset(null, UID, 10000, new TheaterRecord(), null));
    }

    @Test void explicitlyReviewedUidWithExactLegacyValueAndNoHistoryIsEligible() {
        assertTrue(TheaterMedalMigration.shouldReset(List.of(UID), UID, 10000, new TheaterRecord(), null));
    }

    @Test void otherUidOrNonHistoricalAmountIsPreserved() {
        assertFalse(TheaterMedalMigration.shouldReset(List.of(UID + 1), UID, 10000, new TheaterRecord(), null));
        for (int balance : new int[]{0, 1, 9999, 10001}) {
            assertFalse(TheaterMedalMigration.shouldReset(List.of(UID), UID, balance, new TheaterRecord(), null));
        }
    }

    @Test void alreadyResetCannotRepeat() {
        var record = new TheaterRecord();
        record.setMedalsReset(true);
        assertFalse(TheaterMedalMigration.shouldReset(List.of(UID), UID, 10000, record, null));
    }

    @Test void existingTheaterProgressOrRunOrMissingRecordRefusesReset() {
        var record = new TheaterRecord();
        record.setSeason(32);
        assertFalse(TheaterMedalMigration.shouldReset(List.of(UID), UID, 10000, record, null));
        var fresh = new TheaterRecord();
        fresh.getTakenFirstActs().add(1);
        assertFalse(TheaterMedalMigration.shouldReset(List.of(UID), UID, 10000, fresh, null));
        var run = new TheaterRun(32, 1, 3, 0, 0, List.of(1), List.of());
        assertFalse(TheaterMedalMigration.shouldReset(List.of(UID), UID, 10000, new TheaterRecord(), run));
        assertFalse(TheaterMedalMigration.shouldReset(List.of(UID), UID, 10000, null, null));
    }
}
