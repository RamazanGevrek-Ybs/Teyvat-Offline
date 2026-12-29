package emu.grasscutter.game.theater;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

public class TheaterReviewTest {
    private static TheaterReview run(int season, int difficulty, int act, int stars) {
        var review = new TheaterReview();
        review.scheduleId = season;
        review.difficultyId = difficulty;
        review.act = act;
        review.starActs = List.of(1, 2, 3, 4, 5, 6, 7, 8, 9, 10).subList(0, stars);
        return review;
    }

    @Test
    public void keepsTheBestRunOfEverySeason() {
        var record = new TheaterRecord();
        record.setSeason(32);
        record.review(run(32, 130, 0, 0));
        assertTrue(record.getReviews().isEmpty());

        record.review(run(32, 134, 3, 3));
        record.review(run(32, 130, 5, 0));
        assertEquals(5, record.getReviews().get(0).act, "more acts win");
        record.review(run(32, 131, 5, 0));
        assertEquals(131, record.getReviews().get(0).difficultyId, "then the difficulty");
        record.review(run(32, 131, 5, 2));
        record.review(run(32, 131, 5, 1));
        assertEquals(2, record.getReviews().get(0).starActs.size(), "then the stars");
        var newer = run(32, 131, 5, 2);
        record.review(newer);
        assertSame(newer, record.getReviews().get(0), "then the newer run");

        assertTrue(record.drawTarotCard(7));
        record.setSeason(33);
        record.review(run(33, 135, 1, 0));
        assertEquals(2, record.getReviews().size());
        assertEquals(7, record.getReviews().get(0).tarotCard);
        assertEquals(0, record.getReviews().get(1).tarotCard);
    }
}
