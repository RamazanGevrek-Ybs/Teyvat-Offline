package emu.grasscutter.game.quest;

import java.util.*;
import java.util.function.BooleanSupplier;

/**
 * Captures unsupported fixture actions at the actual test handler invocation boundary.
 * A blocked action is not an observed failure of a ready live player, and never proof of success.
 */
final class StoryWalkFixtureActions {
    private static final String TRIAL_GRANT = "QUEST_EXEC_GRANT_TRIAL_AVATAR";
    private static final String BLOCKED = "BLOCKED_FIXTURE";
    private static final String REASON = "STORY_PLAYER_LOGIN_PACKETS_NOT_SENT";

    record Blocked(int mainQuestId, int subQuestId, String action, String status, String reason) {
        Map<String, Object> asMap() {
            var map = new LinkedHashMap<String, Object>();
            map.put("mainQuestId", mainQuestId);
            map.put("subQuestId", subQuestId);
            map.put("action", action);
            map.put("status", status);
            map.put("reason", reason);
            return Collections.unmodifiableMap(map);
        }
    }

    private final List<Blocked> blocked = new ArrayList<>();

    /**
     * On the test-only player we already know TeamManager.addTrialAvatar must reject a grant
     * before login packets are sent. Do not invoke the mutating setup path just to reproduce
     * rejection. Preserve the false result, but record the fixture blocker explicitly.
     */
    boolean attemptTrialGrant(
            boolean fixtureOwner, boolean loginPacketsSent, int mainQuestId, int subQuestId,
            BooleanSupplier originalAction) {
        Objects.requireNonNull(originalAction);
        if (fixtureOwner && !loginPacketsSent) {
            synchronized (blocked) {
                blocked.add(new Blocked(mainQuestId, subQuestId, TRIAL_GRANT, BLOCKED, REASON));
            }
            return false;
        }
        return originalAction.getAsBoolean();
    }

    List<Blocked> snapshot() {
        synchronized (blocked) {
            return List.copyOf(blocked);
        }
    }

    List<Map<String, Object>> evidence() {
        return snapshot().stream().map(Blocked::asMap).toList();
    }

    int count() {
        synchronized (blocked) {
            return blocked.size();
        }
    }
}
