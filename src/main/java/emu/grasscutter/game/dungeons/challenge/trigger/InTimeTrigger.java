package emu.grasscutter.game.dungeons.challenge.trigger;

import emu.grasscutter.game.dungeons.challenge.WorldChallenge;
import emu.grasscutter.server.packet.send.PacketChallengeDataNotify;

public class InTimeTrigger extends ChallengeTrigger {
    /** The number the challenge's own text gives the remaining time, such as the 2 in "#2#s". */
    private final int paramIndex;

    public InTimeTrigger() {
        this(2);
    }

    public InTimeTrigger(int paramIndex) {
        this.paramIndex = paramIndex;
    }

    @Override
    public void onBegin(WorldChallenge challenge) {
        // Show time remaining UI. Value is an absolute scene-time deadline:
        // remaining = value - currentSceneTime. Use startedAt (just set in start()) so mid-half /
        // long-lived scenes cannot display "9:27 left -> 0:27" from a bare duration.
        var scene = challenge.getScene();
        int deadline = challenge.getStartedAt() + challenge.getTimeLimit();
        scene.broadcastPacket(new PacketChallengeDataNotify(challenge, paramIndex, deadline));
    }

    /** Evaluate the same server deadline before an objective event can finish or extend a run. */
    static boolean admitsObjective(WorldChallenge challenge) {
        if (!challenge.inProgress()) return false;
        if (challenge.getTimeLimit() > 0) {
            for (var trigger : challenge.getChallengeTriggers()) {
                if (trigger instanceof InTimeTrigger) {
                    trigger.onCheckTimeout(challenge);
                    if (!challenge.inProgress()) return false;
                }
            }
        }
        return true;
    }

    @Override
    public void onCheckTimeout(WorldChallenge challenge) {
        var current = challenge.getScene().getSceneTimeSeconds();
        if (current - challenge.getStartedAt() > challenge.getTimeLimit()) {
            challenge.fail();
        }
    }
}
