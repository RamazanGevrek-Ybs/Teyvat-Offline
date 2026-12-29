package emu.grasscutter.game.theater;

import dev.morphia.annotations.Entity;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import lombok.Getter;
import lombok.Setter;

/** What a player has reached in the theater and which rewards were taken, saved with the player. */
@Entity
@Getter
public class TheaterRecord {
    private int scheduleId;
    /** Whether the medals an older version gave by mistake are gone. */
    @Setter private boolean medalsReset;
    private int bestAct;
    /** The acts whose star was won in the run with the most stars. */
    private List<Integer> starActs = new ArrayList<>();
    private List<Integer> takenActs = new ArrayList<>();
    private List<Integer> takenStars = new ArrayList<>();

    /** The most Arcana challenges won in a finished run of this season. */
    private int bestArcanas;

    private List<Integer> takenArcanas = new ArrayList<>();

    /** Over all seasons. */
    private int bestActEver;

    private List<Integer> takenFirstActs = new ArrayList<>();
    private int bestArcanasEver;
    private List<Integer> takenFirstArcanas = new ArrayList<>();

    /** The Lunar Arcana cards the player has, and how many of each. */
    private Map<Integer, Integer> tarotCards = new TreeMap<>();

    /** The card of this season, 0 before it was drawn. */
    private int seasonTarotCard;

    /** Difficulty levels, 1 to 5, that were finished in any season. */
    private List<Integer> finishedLevels = new ArrayList<>();

    /** The characters friends can invite, up to seven; empty: those of the showcase. */
    @Setter private List<Integer> guestAvatars = new ArrayList<>();

    /** The friends whose character was invited in this season. */
    private List<Integer> invitedFrom = new ArrayList<>();

    /** Whom the own characters have helped in this season. */
    @Setter private List<TheaterSupport> supports = new ArrayList<>();

    /** The best run of every season. */
    private List<TheaterReview> reviews = new ArrayList<>();

    void review(TheaterReview review) {
        if (review.act == 0) return;
        var old =
                this.reviews.stream()
                        .filter(r -> r.scheduleId == review.scheduleId)
                        .findFirst()
                        .orElse(null);
        if (old != null && !review.replaces(old)) return;
        review.tarotCard = this.seasonTarotCard;
        this.reviews.remove(old);
        this.reviews.add(review);
    }

    List<TheaterSupport> supports(int scheduleId) {
        return this.supports.stream().filter(s -> s.getScheduleId() == scheduleId).toList();
    }

    /** Another season starts from nothing; the first-time rewards stay. */
    void setSeason(int scheduleId) {
        if (this.scheduleId == scheduleId) return;
        this.scheduleId = scheduleId;
        this.bestAct = 0;
        this.starActs = new ArrayList<>();
        this.takenActs = new ArrayList<>();
        this.takenStars = new ArrayList<>();
        this.bestArcanas = 0;
        this.takenArcanas = new ArrayList<>();
        this.seasonTarotCard = 0;
        this.invitedFrom = new ArrayList<>();
    }

    /** Counts a run that is over. */
    void add(TheaterRun run, int difficultyLevel) {
        this.setSeason(run.getScheduleId());
        int acts = run.getWonLevels().size();
        this.bestAct = Math.max(this.bestAct, acts);
        this.bestActEver = Math.max(this.bestActEver, acts);
        if (run.isFinished() && !this.finishedLevels.contains(difficultyLevel))
            this.finishedLevels.add(difficultyLevel);
        if (run.isFinished()) {
            this.bestArcanas = Math.max(this.bestArcanas, run.wonArcanas());
            this.bestArcanasEver = Math.max(this.bestArcanasEver, run.wonArcanas());
        }
        if (run.starActs().size() > this.starActs.size()) this.starActs = run.starActs();
    }

    /** One card a season; false when this season's was drawn before. */
    boolean drawTarotCard(int card) {
        if (this.seasonTarotCard != 0) return false;
        this.seasonTarotCard = card;
        this.reviews.stream()
                .filter(r -> r.scheduleId == this.scheduleId)
                .forEach(r -> r.tarotCard = card);
        this.tarotCards.merge(card, 1, Integer::sum);
        return true;
    }

    boolean canTakeAct(int act) {
        return act > 0 && act <= this.bestAct && !this.takenActs.contains(act);
    }

    boolean canTakeFirstAct(int act) {
        return act > 0 && act <= this.bestActEver && !this.takenFirstActs.contains(act);
    }

    boolean canTakeArcana(int count) {
        return count > 0 && count <= this.bestArcanas && !this.takenArcanas.contains(count);
    }

    boolean canTakeFirstArcana(int count) {
        return count > 0
                && count <= this.bestArcanasEver
                && !this.takenFirstArcanas.contains(count);
    }

    boolean canTakeStars(int stars) {
        return stars > 0 && stars <= this.starActs.size() && !this.takenStars.contains(stars);
    }
}
