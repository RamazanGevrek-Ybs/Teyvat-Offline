package emu.grasscutter.game.quest;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class StoryWalkBatchOwnershipPolicyTest {
    private static final String A = "qabat000000000001";
    private static final String B = "qabat000000000002";
    private static final String ID_A = "synthetic-a";
    private static final String ID_B = "synthetic-b";

    private static StoryWalkBatchOwnershipPolicy.Inventory empty() {
        return new StoryWalkBatchOwnershipPolicy.Inventory(Map.of(), Map.of(), 0);
    }
    private static StoryWalkBatchOwnershipPolicy.Inventory one() {
        return new StoryWalkBatchOwnershipPolicy.Inventory(
                Map.of(ID_A, A), Map.of(10001, ID_A), 0);
    }

    @Test void twoSequentialExactSyntheticIdentitiesAllowedAndThirdDenied() {
        var ledger = new StoryWalkBatchOwnershipPolicy();
        ledger.begin("one", empty());
        ledger.complete(ID_A, A, 10001, one());
        ledger.begin("two", one());
        ledger.complete(ID_B, B, 10002, new StoryWalkBatchOwnershipPolicy.Inventory(
                Map.of(ID_A, A, ID_B, B), Map.of(10001, ID_A, 10002, ID_B), 0));
        assertEquals(2, ledger.completedCount());
        assertThrows(IllegalStateException.class, () -> ledger.begin("three", empty()));
    }

    @Test void freshBatchRefusesPreexistingAccountPlayerOrActiveSession() {
        var ledger = new StoryWalkBatchOwnershipPolicy();
        assertThrows(IllegalStateException.class, () -> ledger.begin("one", one()));
        assertThrows(IllegalStateException.class, () -> ledger.begin("one",
                new StoryWalkBatchOwnershipPolicy.Inventory(Map.of(ID_A, A), Map.of(), 0)));
        assertThrows(IllegalStateException.class, () -> ledger.begin("one",
                new StoryWalkBatchOwnershipPolicy.Inventory(Map.of(), Map.of(10001, ID_A), 0)));
        assertThrows(IllegalStateException.class, () -> ledger.begin("one",
                new StoryWalkBatchOwnershipPolicy.Inventory(Map.of(), Map.of(), 1)));
    }

    @Test void secondBoundaryRefusesForeignOrRemappedIdentitiesEvenAtSameCounts() {
        var ledger = new StoryWalkBatchOwnershipPolicy();
        ledger.begin("one", empty());
        ledger.complete(ID_A, A, 10001, one());
        assertThrows(IllegalStateException.class, () -> ledger.begin("two",
                new StoryWalkBatchOwnershipPolicy.Inventory(
                        Map.of(ID_B, B), Map.of(10002, ID_B), 0)));
        assertThrows(IllegalStateException.class, () -> ledger.begin("two",
                new StoryWalkBatchOwnershipPolicy.Inventory(
                        Map.of(ID_A, A), Map.of(10001, ID_B), 0)));
        assertThrows(IllegalStateException.class, () -> ledger.begin("two",
                new StoryWalkBatchOwnershipPolicy.Inventory(
                        Map.of(ID_A, B), Map.of(10001, ID_A), 0)));
    }

    @Test void overlappingScenarioAndDuplicateIdentityOrNameDenied() {
        var ledger = new StoryWalkBatchOwnershipPolicy();
        ledger.begin("one", empty());
        assertThrows(IllegalStateException.class, () -> ledger.begin("two", empty()));
        ledger.complete(ID_A, A, 10001, one());
        assertThrows(IllegalStateException.class, () -> ledger.begin("one", one()));
        ledger.begin("two", one());
        assertThrows(IllegalStateException.class, () -> ledger.complete(ID_A, B, 10002, one()));
        assertThrows(IllegalStateException.class, () -> ledger.complete(ID_B, B, 10001, one()));
    }

    @Test void incompleteLogoutOrUnexpectedDbInventoryCannotCompleteAndPoisonBlocksNext() {
        var ledger = new StoryWalkBatchOwnershipPolicy();
        ledger.begin("one", empty());
        assertThrows(IllegalStateException.class, () -> ledger.complete(ID_A, A, 10001,
                new StoryWalkBatchOwnershipPolicy.Inventory(Map.of(ID_A, A), Map.of(10001, ID_A), 1)));
        assertThrows(IllegalStateException.class, () -> ledger.complete(ID_A, A, 10001, empty()));
        ledger.poison();
        assertThrows(IllegalStateException.class, () -> ledger.complete(ID_A, A, 10001, one()));
        assertThrows(IllegalStateException.class, () -> ledger.begin("two", empty()));
    }
}
