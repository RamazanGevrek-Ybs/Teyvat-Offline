package emu.grasscutter.game.dungeons.challenge.trigger;

import static org.junit.jupiter.api.Assertions.*;

import com.google.protobuf.ByteString;
import org.junit.jupiter.api.Test;

final class FrozenLimitTriggerTest {
    @Test
    void theLimitItselfIsStillAllowed() {
        var trigger = new FrozenLimitTrigger(5);
        assertFalse(trigger.exceeded(5));
        assertTrue(trigger.exceeded(6));
    }

    @Test
    void onlyTheFrozenReactionCounts() {
        // Recorded from the client: slowed by Cryo (11), then the same report as Frozen (8).
        assertFalse(FrozenLimitTrigger.isFrozen(report(11)));
        assertTrue(FrozenLimitTrigger.isFrozen(report(8)));
        assertFalse(FrozenLimitTrigger.isFrozen(ByteString.EMPTY));
        assertFalse(FrozenLimitTrigger.isFrozen(ByteString.copyFrom(new byte[] {0x48})));
    }

    private static ByteString report(int reaction) {
        return ByteString.copyFrom(new byte[] {0x38, 5, 0x48, (byte) reaction, 0x50, 1});
    }
}
