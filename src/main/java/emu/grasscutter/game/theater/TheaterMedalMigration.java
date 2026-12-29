package emu.grasscutter.game.theater;

import java.util.List;

/** Conservative, individually authorized migration from the historical 10053 value. */
final class TheaterMedalMigration {
    private TheaterMedalMigration() {}

    static boolean shouldReset(List<Integer> reviewedUids, int uid, int balance,
                               TheaterRecord record, TheaterRun activeRun) {
        return reviewedUids != null && uid > 0 && reviewedUids.contains(uid)
                && balance == 10000 && activeRun == null && record != null
                && !record.isMedalsReset() && record.getScheduleId() == 0
                && record.getBestAct() == 0 && record.getBestActEver() == 0
                && record.getBestArcanas() == 0 && record.getBestArcanasEver() == 0
                && record.getSeasonTarotCard() == 0
                && record.getStarActs() != null && record.getStarActs().isEmpty()
                && record.getTakenActs() != null && record.getTakenActs().isEmpty()
                && record.getTakenStars() != null && record.getTakenStars().isEmpty()
                && record.getTakenArcanas() != null && record.getTakenArcanas().isEmpty()
                && record.getTakenFirstActs() != null && record.getTakenFirstActs().isEmpty()
                && record.getTakenFirstArcanas() != null && record.getTakenFirstArcanas().isEmpty()
                && record.getTarotCards() != null && record.getTarotCards().isEmpty()
                && record.getFinishedLevels() != null && record.getFinishedLevels().isEmpty()
                && record.getGuestAvatars() != null && record.getGuestAvatars().isEmpty()
                && record.getInvitedFrom() != null && record.getInvitedFrom().isEmpty()
                && record.getSupports() != null && record.getSupports().isEmpty()
                && record.getReviews() != null && record.getReviews().isEmpty();
    }
}
