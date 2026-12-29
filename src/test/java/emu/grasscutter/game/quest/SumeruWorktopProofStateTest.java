package emu.grasscutter.game.quest;

import static org.junit.jupiter.api.Assertions.*;

import emu.grasscutter.scripts.constants.EventType;
import emu.grasscutter.scripts.data.ScriptArgs;
import java.lang.reflect.Field;
import org.junit.jupiter.api.Test;

class SumeruWorktopProofStateTest {
    private static GameMainQuest main(int id) throws Exception {
        var result = new GameMainQuest();
        set(result, "parentQuestId", id);
        return result;
    }

    private static void set(GameMainQuest main, String name, Object value) throws Exception {
        Field f = GameMainQuest.class.getDeclaredField(name);
        f.setAccessible(true);
        f.set(main, value);
    }

    @Test
    void twoIndependentNativeProofBitsAndOneReplayClaim() throws Exception {
        var main = main(3022);
        long attempt = main.sumeruWorktopAttempt();
        assertEquals(0, attempt);
        assertEquals(0, main.sumeruWorktopProofMask());
        assertFalse(main.claimSumeruWorktopReplay(attempt));
        assertFalse(main.recordSumeruWorktopProof(attempt, 3));
        assertTrue(main.recordSumeruWorktopProof(attempt, 1));
        assertFalse(main.recordSumeruWorktopProof(attempt, 1));
        assertFalse(main.claimSumeruWorktopReplay(attempt));
        assertTrue(main.recordSumeruWorktopProof(attempt, 2));
        assertEquals(3, main.sumeruWorktopProofMask());
        assertTrue(main.claimSumeruWorktopReplay(attempt));
        assertFalse(main.claimSumeruWorktopReplay(attempt));
    }

    @Test
    void explicitResetInvalidatesStaleNativeAdmissionAndReplay() throws Exception {
        var main = main(3022);
        long old = main.sumeruWorktopAttempt();
        var admission = new SumeruWorktopProgressCompatibility.Admission(main, old, 1, 2017);
        var args = new ScriptArgs(220162002, EventType.EVENT_SELECT_OPTION, 2017, 64)
                .setSumeruWorktopAdmission(admission);
        assertSame(admission, args.getSumeruWorktopAdmission());
        assertEquals(2017, args.getParam1());
        assertEquals(64, args.getParam2());
        assertNull(new ScriptArgs(3, EventType.EVENT_GROUP_LOAD).getSumeruWorktopAdmission());

        assertTrue(main.recordSumeruWorktopProof(old, 1));
        main.invalidateSumeruWorktopProof();
        long next = main.sumeruWorktopAttempt();
        assertEquals(old + 1, next);
        assertEquals(0, main.sumeruWorktopProofMask());
        assertFalse(main.recordSumeruWorktopProof(admission.attempt(), 2));
        assertFalse(main.claimSumeruWorktopReplay(old));
        assertTrue(main.recordSumeruWorktopProof(next, 2));
        assertEquals(2, main.sumeruWorktopProofMask());
        assertTrue(main.recordSumeruWorktopProof(next, 1));
        assertTrue(main.claimSumeruWorktopReplay(next));
        assertFalse(main.claimSumeruWorktopReplay(next));
    }

    @Test
    void wrongParentAndCorruptedPersistedProofFailClosed() throws Exception {
        var other = main(3023);
        assertFalse(other.recordSumeruWorktopProof(0, 1));
        assertFalse(other.claimSumeruWorktopReplay(0));
        other.invalidateSumeruWorktopProof();
        assertEquals(0, other.sumeruWorktopAttempt());

        var corrupted = main(3022);
        set(corrupted, "sumeruWorktopProofMask", 7);
        assertEquals(0, corrupted.sumeruWorktopProofMask());
        assertFalse(corrupted.recordSumeruWorktopProof(0, 1));
        assertFalse(corrupted.claimSumeruWorktopReplay(0));
        corrupted.invalidateSumeruWorktopProof();
        assertEquals(0, corrupted.sumeruWorktopProofMask());
        assertTrue(corrupted.recordSumeruWorktopProof(1, 1));

        var overflow = main(3022);
        set(overflow, "sumeruWorktopAttempt", Long.MAX_VALUE);
        overflow.invalidateSumeruWorktopProof();
        assertEquals(-1, overflow.sumeruWorktopAttempt());
        assertFalse(overflow.recordSumeruWorktopProof(-1, 1));
    }

    @Test
    void persistedMaskModelDoesNotPersistReplayClaim() throws Exception {
        var main = main(3022);
        set(main, "sumeruWorktopAttempt", 5L);
        set(main, "sumeruWorktopProofMask", 3);
        assertTrue(main.claimSumeruWorktopReplay(5));
        // Model a restored entity's persisted fields only; not a Mongo round-trip.
        var restored = main(3022);
        set(restored, "sumeruWorktopAttempt", 5L);
        set(restored, "sumeruWorktopProofMask", 3);
        assertEquals(3, restored.sumeruWorktopProofMask());
        assertTrue(restored.claimSumeruWorktopReplay(5));
        assertFalse(restored.claimSumeruWorktopReplay(5));
    }

    @Test
    void eachActionRequiresItsOwnNativeEffects() {
        assertEquals(1, SumeruWorktopProgressCompatibility.actionBit(2017));
        assertEquals(2, SumeruWorktopProgressCompatibility.actionBit(2018));
        assertEquals(0, SumeruWorktopProgressCompatibility.actionBit(2020));
        assertTrue(SumeruWorktopProgressCompatibility.ownEffects(1, true, true, true, 1));
        assertFalse(SumeruWorktopProgressCompatibility.ownEffects(0, true, true, true, 1));
        assertFalse(SumeruWorktopProgressCompatibility.ownEffects(1, false, true, true, 1));
        assertFalse(SumeruWorktopProgressCompatibility.ownEffects(1, true, false, true, 1));
        assertFalse(SumeruWorktopProgressCompatibility.ownEffects(1, true, true, false, 1));
        assertFalse(SumeruWorktopProgressCompatibility.ownEffects(1, true, true, true, 0));
    }
}
