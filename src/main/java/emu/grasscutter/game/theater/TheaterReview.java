package emu.grasscutter.game.theater;

import dev.morphia.annotations.Entity;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;

/** The best run of one season, for the page of the past performances. */
@Entity
@Getter
public class TheaterReview {
    int scheduleId;
    int difficultyId;
    int act;
    int usedCoin;
    int seconds;

    /** The card drawn in the season, or 0. */
    int tarotCard;

    List<Integer> starActs = new ArrayList<>();
    List<ReviewedArcana> arcanas = new ArrayList<>();
    List<ReviewedMember> members = new ArrayList<>();

    @Entity
    @Getter
    static class ReviewedArcana {
        int levelId;
        int card;
        boolean star;
    }

    @Entity
    @Getter
    static class ReviewedMember {
        int avatarId;
        int element;
        int costume;

        /** One of RoleCombatAvatarType. */
        int type;
    }

    TheaterReview() {}

    TheaterReview(TheaterRun run) {
        this.scheduleId = run.getScheduleId();
        this.difficultyId = run.getDifficultyId();
        this.act = run.getWonLevels().size();
        this.usedCoin = run.getUsedCoin();
        this.seconds = run.totalSeconds();
        this.starActs = run.starActs();
        for (var won : run.wonArcanaList()) {
            var arcana = new ReviewedArcana();
            arcana.levelId = won.getLevelId();
            arcana.card = won.getCard();
            arcana.star = won.isStar();
            this.arcanas.add(arcana);
        }
    }

    /**
     * What the rules on the page say: more acts, then the higher difficulty, then more stars; the
     * newer run when all are equal.
     */
    boolean replaces(TheaterReview old) {
        int fights = Integer.compare(this.fights(), old.fights());
        if (fights != 0) return fights > 0;
        if (this.difficultyId != old.difficultyId) return this.difficultyId > old.difficultyId;
        return this.stars() >= old.stars();
    }

    private int fights() {
        return this.act + this.arcanas.size();
    }

    private long stars() {
        return this.starActs.size() + this.arcanas.stream().filter(ReviewedArcana::isStar).count();
    }
}
