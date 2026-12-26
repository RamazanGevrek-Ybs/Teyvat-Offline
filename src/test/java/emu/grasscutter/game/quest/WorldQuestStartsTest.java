package emu.grasscutter.game.quest;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import org.junit.jupiter.api.Test;

public final class WorldQuestStartsTest {
    private static final List<WorldQuestStarts.Start> STARTS =
            List.of(
                    new WorldQuestStarts.Start(7068401, List.of(new int[] {2500409, 3})),
                    new WorldQuestStarts.Start(7418401, List.of(new int[] {2500409, 3})),
                    new WorldQuestStarts.Start(7400101, List.of(new int[] {7300107, 4})));

    private static List<String> events(Map<Integer, Integer> states, Set<Integer> started) {
        return WorldQuestStarts.events(
                        STARTS, step -> states.getOrDefault(step, 0), started::contains)
                .stream()
                .map(Arrays::toString)
                .toList();
    }

    @Test
    void aStepThatLiesInThePastIsReportedOnce() {
        assertEquals(List.of("[2500409, 3]"), events(Map.of(2500409, 3), Set.of()));
    }

    @Test
    void onlyTheNamedStateCounts() {
        assertEquals(List.of(), events(Map.of(2500409, 2, 7300107, 3), Set.of()));
        assertEquals(List.of("[7300107, 4]"), events(Map.of(7300107, 4), Set.of()));
    }

    @Test
    void questsThatRanAreLeftAlone() {
        assertEquals(List.of(), events(Map.of(2500409, 3), Set.of(7068401, 7418401)));
    }
}
