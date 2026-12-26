package emu.grasscutter.game.ability.actions;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class ActionKillSelfTest {
    @Test
    void anObjectOnlyDissolvesInTheStateItsConditionNames() {
        List<Object> destroyed =
                List.of(Map.of("$type", "ByTargetGadgetState", "gadgetState", 202.0));
        assertFalse(ActionKillSelf.stateAllows(destroyed, 0));
        assertTrue(ActionKillSelf.stateAllows(destroyed, 202));
        List<Object> untouched = List.of(Map.of("$type", "ByTargetGadgetState"));
        assertTrue(ActionKillSelf.stateAllows(untouched, 0));
        assertFalse(ActionKillSelf.stateAllows(untouched, 201));
    }

    @Test
    void otherConditionsStayWithTheClient() {
        assertTrue(ActionKillSelf.stateAllows(null, 0));
        assertTrue(ActionKillSelf.stateAllows(List.of(Map.of("$type", "ByAttackTags")), 0));
    }
}
