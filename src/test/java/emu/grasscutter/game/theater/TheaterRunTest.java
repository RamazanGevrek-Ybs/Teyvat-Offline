package emu.grasscutter.game.theater;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.Gson;
import emu.grasscutter.data.excels.theater.RoleCombatFightRuleData;
import emu.grasscutter.data.excels.theater.RoleCombatLevelData;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class TheaterRunTest {
    private static final Gson GSON = new Gson();

    private static TheaterRun run() {
        var run = new TheaterRun(3, 1, 3, 0, 0, List.of(1, 2, 3, 4, 5, 6), List.of(7, 8));
        run.setLevelId(10);
        return run;
    }

    @Test
    void onlyJoinedCharactersFight() {
        assertTrue(run().setFighters(List.of(1, 2, 3, 4)));
        assertFalse(run().setFighters(List.of(1, 7)));
        assertFalse(run().setFighters(List.of(1, 1)));
        assertFalse(run().setFighters(List.of(1, 2, 3, 4, 5)));
        assertFalse(run().setFighters(List.of()));
    }

    @Test
    void charactersPlayTwoActs() {
        var run = run();
        for (int act = 1; act <= TheaterRun.VIGOR; act++) {
            assertEquals(act, run.getAct());
            assertTrue(run.setFighters(List.of(1, 2, 3, 4)));
            run.winAct(100, true, 60, Map.of());
            run.nextAct();
            run.endChoosing();
        }
        assertFalse(run.setFighters(List.of(1)));
        assertTrue(run.setFighters(List.of(5, 6)));
        assertFalse(run.isFinished());
        run.winAct(100, true, 60, Map.of());
        assertTrue(run.isFinished());
        assertEquals(3, run.getWonLevels().size());
    }

    @Test
    void offeredCharactersJoinAfterAnAct() {
        var run = run();
        run.winAct(100, true, 60, Map.of());
        assertFalse(run.setFighters(List.of(1)));
        run.offer(3, n -> 0);
        assertEquals(List.of(7, 8), run.getCandidates());
        assertFalse(run.join(1));
        assertTrue(run.join(8));
        assertFalse(run.join(7));
        run.nextAct();
        run.endChoosing();
        assertTrue(run.setFighters(List.of(1, 8)));
        assertFalse(run.setFighters(List.of(7)));
    }

    @Test
    void aWonActCanBePlayedAgain() {
        var run = run();
        assertFalse(run.restartAct());
        run.setFighters(List.of(1, 2, 3, 4));
        run.winAct(100, true, 60, Map.of());
        run.offer(3, n -> 0);
        assertTrue(run.restartAct());
        assertFalse(run.restartAct());
        assertEquals(0, run.getCoin());
        assertEquals(1, run.getAct());
        assertEquals(List.of(), run.getWonLevels());
        assertEquals(List.of(), run.getCandidates());
        for (int act = 1; act <= TheaterRun.VIGOR; act++) {
            assertTrue(run.setFighters(List.of(1, 2, 3, 4)));
            run.winAct(100, true, 60, Map.of());
            run.nextAct();
            run.endChoosing();
        }
        assertEquals(200, run.getCoin());
    }

    @Test
    void anActCanBePlayedAgainAfterMovingOn() {
        var run = run();
        run.setLevelId(12);
        run.setMarked(3);
        run.getActEffects().add(5);
        run.setFighters(List.of(1, 2, 3, 4));
        run.winAct(100, true, 60, Map.of());
        run.moveOn();
        run.setLevelId(13);
        assertEquals(2, run.getAct());
        assertTrue(run.isShowingEvents());
        assertEquals(12, run.playedLevelId());
        assertTrue(run.restartAct());
        assertEquals(1, run.getAct());
        assertEquals(12, run.getLevelId());
        assertEquals(3, run.getMarked());
        assertEquals(List.of(5), run.getActEffects());
        assertEquals(0, run.getCoin());
        assertEquals(0, run.member(1).getUsed());
        assertFalse(run.isShowingEvents());
        assertFalse(run.restartAct());

        run.setFighters(List.of(1, 2, 3, 4));
        run.winAct(100, true, 60, Map.of());
        run.moveOn();
        run.endChoosing();
        assertFalse(run.restartAct());
    }

    @Test
    void drawsByWeightAndSkipsEmptyGroups() {
        var rule =
                GSON.fromJson(
                        "{\"AEBFNBKHBGI\":[{\"weight\":9000,\"tagList\":[11]},{},"
                                + "{\"weight\":1000,\"tagList\":[110]}]}",
                        RoleCombatFightRuleData.class);
        var levels =
                List.of(
                        GSON.fromJson("{\"Id\":21,\"tag\":110}", RoleCombatLevelData.class),
                        GSON.fromJson("{\"Id\":13,\"tag\":11}", RoleCombatLevelData.class),
                        GSON.fromJson("{\"Id\":10,\"tag\":11}", RoleCombatLevelData.class));
        assertEquals(10, TheaterRun.drawLevel(rule, levels, n -> 0));
        assertEquals(13, TheaterRun.drawLevel(rule, levels, n -> n == 10000 ? 8999 : 1));
        assertEquals(21, TheaterRun.drawLevel(rule, levels, n -> n == 10000 ? 9000 : 0));
    }

    @Test
    void anArcanaChallengeIsPlayedBesideTheActs() {
        var run = run();
        var arcana = new TheaterRun.Arcana(961, 0, 95, 7);
        run.setArcanas(List.of(arcana));
        assertFalse(run.startArcana(arcana));
        run.winAct(100, true, 60, Map.of());
        run.nextAct();
        run.setEvents(List.of(new TheaterRun.Event(1, 0, 0, 0, 1)));
        assertEquals(List.of(arcana), run.openArcanas());

        assertTrue(run.startArcana(arcana));
        assertEquals(961, run.playedLevelId());
        run.endArcana();
        assertEquals(10, run.playedLevelId());

        assertTrue(run.startArcana(arcana));
        assertTrue(run.setFighters(List.of(1, 2)));
        run.winAct(50, true, 60, Map.of());
        assertTrue(run.restartAct());
        assertEquals(961, run.playedLevelId());
        assertTrue(run.setFighters(List.of(1, 2)));
        run.winAct(50, true, 60, Map.of());
        run.endArcana();
        assertEquals(1, run.wonArcanas());
        assertTrue(run.openArcanas().isEmpty());
        assertTrue(run.isChoosing());
        assertEquals(1, run.getEvents().size());
        assertEquals(2, run.getAct());
        assertEquals(1, run.getWonLevels().size());
        assertEquals(1, run.member(1).getUsed());
    }

    @Test
    void anArcanaChallengeWaitsForUsedVigor() {
        var run = run();
        run.setArcanas(List.of(new TheaterRun.Arcana(961, 8, 95, 7)));
        for (int act = 1; act <= TheaterRun.VIGOR; act++) {
            assertTrue(run.openArcanas().isEmpty());
            run.setFighters(List.of(1, 2, 3, 4));
            run.winAct(100, true, 60, Map.of());
            run.nextAct();
            run.endChoosing();
        }
        assertEquals(1, run.openArcanas().size());
    }

    @Test
    void theCreditsAddUpAllFights() {
        var run = run();
        var strong = new TheaterScore();
        strong.dealt = 500;
        strong.kills = 2;
        run.setFighters(List.of(1, 2));
        run.winAct(100, true, 60, Map.of(1, strong));
        assertTrue(run.restartAct());
        assertTrue(run.allCasts().isEmpty());
        run.setFighters(List.of(1, 2));
        run.winAct(100, true, 60, Map.of(2, strong));
        run.nextAct();
        run.endChoosing();
        run.setFighters(List.of(3, 2));
        run.winAct(100, true, 40, Map.of(2, strong));
        assertEquals(Map.entry(2, 1000), run.best(TheaterRun.Cast::getDealt));
        assertEquals(Map.entry(2, 4), run.best(TheaterRun.Cast::getKills));
        assertNull(run.best(TheaterRun.Cast::getTaken));
    }
}
