package emu.grasscutter.game.world;

import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.Test;

class InvestigationCooldownTest {
    @Test
    void expirationMustNotEraseAConcurrentNewKill() {
        var timers = new ConcurrentHashMap<Integer, Long>() {
            private boolean refreshed;
            @Override
            public Long get(Object key) {
                Long observed = super.get(key);
                if (!refreshed) {
                    refreshed = true;
                    // A second kill publishes a fresh timestamp after the expiry lookup read.
                    put((Integer) key, 1000L);
                }
                return observed;
            }
        };
        timers.put(123, 100L);
        var result = InvestigationCooldown.lookup(timers, 123, 1000L, 500L);
        assertEquals(1000L, timers.get(123));
        assertEquals(1000L, result.killedAt());
        assertFalse(result.removedExpired());
    }

    @Test
    void expiredAtBoundaryIsRemovedButFreshAndMissingBehaveNormally() {
        var timers = new ConcurrentHashMap<Integer, Long>();
        timers.put(1, 500L);
        timers.put(2, 501L);
        assertEquals(new InvestigationCooldown.Lookup(null, true),
                InvestigationCooldown.lookup(timers, 1, 1000L, 500L));
        assertFalse(timers.containsKey(1));
        assertEquals(new InvestigationCooldown.Lookup(501L, false),
                InvestigationCooldown.lookup(timers, 2, 1000L, 500L));
        assertEquals(new InvestigationCooldown.Lookup(null, false),
                InvestigationCooldown.lookup(timers, 3, 1000L, 500L));
    }
}
