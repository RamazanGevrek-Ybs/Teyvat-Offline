package emu.grasscutter.game.gcg;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;

/** Plays whole card games with the starting deck. */
final class GcgRulesTest {
    private static final GcgRules.Deck STARTER =
            new GcgRules.Deck(
                    List.of(1301, 1303, 1203),
                    List.of(
                            311302, 311302, 213011, 213011, 312302, 312302, 312301, 312301, 312201,
                            312201, 332007, 332007, 322001, 322001, 322007, 322007, 322010, 322010,
                            332008, 332008, 321003, 321003, 321006, 321006, 332001, 332001, 333006,
                            333006, 331301, 331301),
                    false);

    private static class Table implements GcgRules.Listener {
        final CompletableFuture<Integer> end = new CompletableFuture<>();
        final CompletableFuture<GcgMatch> match = new CompletableFuture<>();
        final Set<String> requests = ConcurrentHashMap.newKeySet();
        volatile int notified;

        @Override
        public void onNotify(int side, JsonObject data) {
            notified++;
        }

        @Override
        public void onRequest(int side, JsonObject request) {
            requests.add(request.get("$case").getAsString());
            match.thenAccept(m -> m.answer(side, null));
        }

        @Override
        public void onEnd(int winner) {
            end.complete(winner);
        }

        @Override
        public void onFailed(String error) {
            end.completeExceptionally(new AssertionError(error));
        }
    }

    private static GcgMatch start(Table table, int seed) throws Exception {
        var match =
                GcgRules.start(STARTER, STARTER, seed, List.of(0), GcgRules.Skill.HARD, GcgRules.Mode.DUEL, table)
                        .get(60, TimeUnit.SECONDS);
        table.match.complete(match);
        return match;
    }

    @Test
    void rulesAreForThisGameVersion() throws Exception {
        assertEquals("v7.3.0", GcgRules.version().get(60, TimeUnit.SECONDS));
    }

    @Test
    void wholeGamesRunToTheirEnd() throws Exception {
        for (int seed = 1; seed <= 5; seed++) {
            var table = new Table();
            start(table, seed);
            int winner = table.end.get(30, TimeUnit.SECONDS);
            assertTrue(winner == 0 || winner == 1, "winner " + winner);
            assertTrue(table.notified > 50, "changes " + table.notified);
            assertTrue(
                    table.requests.containsAll(
                            List.of("switchHands", "chooseActive", "rerollDice", "action")),
                    table.requests.toString());
        }
    }

    /** A table where the player never answers. */
    private static class Silent extends Table {
        @Override
        public void onRequest(int side, JsonObject request) {}
    }

    @Test
    void givingUpLosesTheGame() throws Exception {
        var table = new Silent();
        start(table, 8).giveUp(0);
        assertEquals(1, table.end.get(30, TimeUnit.SECONDS));
    }

    @Test
    void theServerCanTakeOverInTheMiddle() throws Exception {
        var table = new Silent();
        start(table, 9).setAuto(0, true);
        assertNotNull(table.end.get(30, TimeUnit.SECONDS));
    }
}
