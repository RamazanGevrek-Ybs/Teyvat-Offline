package emu.grasscutter.game.dungeons.challenge.trigger;

import emu.grasscutter.game.dungeons.challenge.WorldChallenge;
import emu.grasscutter.scripts.data.SceneTrigger;
import emu.grasscutter.server.packet.send.PacketChallengeDataNotify;
import lombok.AllArgsConstructor;

@AllArgsConstructor
public class TriggerGroupTriggerTrigger extends ChallengeTrigger {
    /** For a challenge whose text does not show the count. */
    public static final int HIDDEN = 0;

    String triggerTag;
    int paramIndex;
    int alreadyDone;

    public TriggerGroupTriggerTrigger(String triggerTag) {
        this(triggerTag, 2, 0);
    }

    @Override
    public void onBegin(WorldChallenge challenge) {
        challenge.getScore().set(alreadyDone);
        show(challenge, alreadyDone);
    }

    @Override
    public void onGroupTrigger(WorldChallenge challenge, SceneTrigger trigger) {
        if (!triggerTag.equals(trigger.getTag())) {
            return;
        }

        var newScore = challenge.increaseScore();
        show(challenge, newScore);
        if (newScore >= challenge.getGoal()) {
            challenge.done();
        }
    }

    private void show(WorldChallenge challenge, int count) {
        if (paramIndex == HIDDEN) return;
        challenge
                .getScene()
                .broadcastPacket(new PacketChallengeDataNotify(challenge, paramIndex, count));
    }
}
