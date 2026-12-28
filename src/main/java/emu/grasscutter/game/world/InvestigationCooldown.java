package emu.grasscutter.game.world;

import java.util.concurrent.ConcurrentMap;

/** Lookup and expiry of persisted investigation timers. */
final class InvestigationCooldown {
    private InvestigationCooldown() {}

    record Lookup(Long killedAt, boolean removedExpired) {}

    static Lookup lookup(
            ConcurrentMap<Integer, Long> timers, int groupId, long now, long duration) {
        while (true) {
            Long killedAt = timers.get(groupId);
            if (killedAt == null) return new Lookup(null, false);
            if (now - killedAt < duration) return new Lookup(killedAt, false);
            // Only remove the timestamp we inspected. A newly published kill must survive.
            if (timers.remove(groupId, killedAt)) return new Lookup(null, true);
        }
    }
}
