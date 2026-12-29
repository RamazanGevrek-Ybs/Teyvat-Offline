package emu.grasscutter.game.theater;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.Gson;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.theater.*;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.*;

class TheaterEventsTest {
    private static final Gson GSON = new Gson();

    @BeforeEach
    void data() {
        this.clear();
        for (int id = 1; id <= 5; id++)
            GameData.getRoleCombatBuffDataMap()
                    .put(id, GSON.fromJson("{\"Id\":" + id + ",\"tag\":1}", RoleCombatBuffData.class));
        GameData.getRoleCombatBuffDataMap()
                .put(9, GSON.fromJson("{\"Id\":9,\"tag\":2}", RoleCombatBuffData.class));
    }

    @AfterEach
    void clear() {
        GameData.getRoleCombatBuffDataMap().clear();
        GameData.getRoleCombatBuildTagDataMap().clear();
        GameData.getRoleCombatChanceDataMap().clear();
        GameData.getRoleCombatChanceEffectDataMap().clear();
    }

    private static void mystery(int id, String type, String timing, String params) {
        GameData.getRoleCombatChanceDataMap()
                .put(
                        id,
                        GSON.fromJson(
                                "{\"Id\":" + id + ",\"effectList\":[" + id + "]}",
                                RoleCombatChanceData.class));
        GameData.getRoleCombatChanceEffectDataMap()
                .put(
                        id,
                        GSON.fromJson(
                                "{\"effectId\":%d,\"effectType\":\"%s\",\"GLDNHKGDNNN\":\"%s\",\"KCIMHGLOMEJ\":[%s]}"
                                        .formatted(id, type, timing, params),
                                RoleCombatChanceEffectData.class));
    }

    private static TheaterRun run(int coin) {
        return run(3, coin);
    }

    private static TheaterRun run(int season, int coin) {
        var run = new TheaterRun(season, 1, 3, coin, 1, List.of(1, 2, 3, 4), List.of(7, 8, 9));
        run.setLevelId(10);
        run.winAct(0, true, 60, Map.of());
        run.nextAct();
        return run;
    }

    private static TheaterEvents events(TheaterRun run) {
        return new TheaterEvents(run, 2, List.of(1), id -> 2, new Random(1));
    }

    private static int find(TheaterRun run, int kind) {
        for (int i = 0; i < run.getEvents().size(); i++)
            if (run.getEvents().get(i).getKind() == kind) return i;
        return -1;
    }

    @Test
    void theFightComesFirstAndEndsTheChoice() {
        var run = run(100);
        assertFalse(run.setFighters(List.of(1)));
        events(run).draw();
        assertEquals(TheaterEvents.FIGHT, run.getEvents().get(0).getKind());
        run.endChoosing();
        assertTrue(run.getEvents().isEmpty());
        assertTrue(run.setFighters(List.of(1)));
    }

    @Test
    void aCompanionCostsFlowersAndJoins() {
        var run = run(100);
        var events = events(run);
        events.draw();
        assertTrue(events.open(find(run, TheaterEvents.COMPANION)));
        int subKind = run.opened().getSubKind();
        assertEquals(subKind == TheaterEvents.INVITATION ? 0 : 20, run.getCoin());
        assertEquals(
                subKind == TheaterEvents.INVITATION ? 3 : 2, run.opened().getCards().size());
        assertFalse(events.redraw());
        assertNull(events.take(3));
        var card = events.take(0);
        assertEquals(2, run.waiting().size());
        assertTrue(run.member(card[1]).isJoined());
        // New events, but not enough flowers for another one.
        assertEquals(-1, run.getOpenEvent());
        assertFalse(events.open(find(run, TheaterEvents.COMPANION)));
    }

    @Test
    void blessingsComeFromTheSeasonAndOnlyOnce() {
        var run = run(300);
        var events = events(run);
        events.draw();
        for (int left = 5; left > 0; left--) {
            assertTrue(events.open(find(run, TheaterEvents.BLESSING)));
            assertEquals(Math.min(3, left), run.opened().getCards().size());
            events.take(0);
        }
        assertEquals(List.of(1, 2, 3, 4, 5), run.getBlessings().stream().sorted().toList());
        assertEquals(-1, find(run, TheaterEvents.BLESSING));
    }

    @Test
    void theFirstMysteryOfAnActIsFree() {
        mystery(1, "AFTER_SELECT_CARD_ADD_COIN", "", "\"60\"");
        mystery(2, "LEVEL_END_ADD_COIN", "X_LASTING", "\"25\"");
        mystery(3, "SOMETHING_ELSE", "", "\"1\"");
        var run = run(0);
        var events = events(run);
        events.draw();
        int index = find(run, TheaterEvents.MYSTERY);
        assertEquals(0, run.getEvents().get(index).getCost());
        assertTrue(events.open(index));
        assertEquals(List.of(1, 2), run.opened().getCards().stream().sorted().toList());
        events.take(run.opened().getCards().indexOf(1));
        assertEquals(60, run.getCoin());
        index = find(run, TheaterEvents.MYSTERY);
        assertEquals(40, run.getEvents().get(index).getCost());
        assertTrue(events.open(index));
        events.take(0);
        assertEquals(20, run.getCoin());
        assertEquals(105, events.actCoins(60, 20));
        assertEquals(-1, find(run, TheaterEvents.MYSTERY));
    }

    private static void step(int id, int group, int step, String builds, String needed) {
        GameData.getRoleCombatBuildTagDataMap()
                .put(
                        id,
                        GSON.fromJson(
                                "{\"Id\":%d,\"CDAAOKEDKDC\":%d,\"JAINCFLPAOJ\":%d,\"FHBHFKBGDJH\":[%s],\"OEIKNOCJNBG\":[%s],\"EBNJHKPNEDC\":60}"
                                        .formatted(id, group, step, builds, needed),
                                RoleCombatBuildTagData.class));
    }

    @Test
    void brilliantBlessingsAreTakenStepByStep() {
        step(1, 1, 1, "1", "");
        step(2, 1, 2, "2,3", "");
        step(3, 1, 3, "4", "");
        step(4, 1, 4, "5,6", "2");
        step(5, 1, 4, "7,8", "3");
        step(9, 7, 1, "9", "");
        var run = run(5, 240);
        var events = events(run);
        events.draw();
        assertEquals(-1, find(run, TheaterEvents.BLESSING));
        for (int cards : List.of(1, 2, 1, 2)) {
            assertTrue(events.open(find(run, TheaterEvents.BUILD)));
            assertEquals(cards, run.opened().getCards().size());
            int three = run.opened().getCards().indexOf(3);
            events.take(Math.max(0, three));
        }
        assertEquals(List.of(1, 2, 3, 5), run.getBuildTags());
        assertTrue(run.getBuilds().containsAll(List.of(1, 3, 4)));
        assertEquals(4, run.getBlessingLevel());
        assertEquals(4, events.buildStep(1));
        assertEquals(0, run.getCoin());
        assertEquals(-1, find(run, TheaterEvents.BUILD));
    }

    @Test
    void mysteriesChangeThePrice() {
        mystery(108, "REFRESH_CHANGE_CARD_EVENT_CASE_COST", "X_LASTING", "\"5\",\"-10\"");
        step(1, 1, 1, "1", "");
        var run = run(5, 0);
        var events = events(run);
        events.draw();
        events.open(find(run, TheaterEvents.MYSTERY));
        events.take(0);
        assertEquals(50, run.getEvents().get(find(run, TheaterEvents.BUILD)).getCost());
    }

    @Test
    void theEventsCanBeResetWhileNoneIsOpen() {
        var run = run(100);
        var events = events(run);
        events.draw();
        events.open(find(run, TheaterEvents.BLESSING));
        assertFalse(run.useReset());
        events.take(0);
        assertTrue(run.useReset());
        assertFalse(run.useReset());
    }
}
