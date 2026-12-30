package emu.grasscutter.game.dungeons.challenge.trigger;

import emu.grasscutter.game.dungeons.challenge.WorldChallenge;
import emu.grasscutter.game.entity.EntityGadget;
import emu.grasscutter.server.packet.send.PacketChallengeDataNotify;

public class GuardTrigger extends ChallengeTrigger {
    private final int entityToProtectCFGId;
    private int lastSendPercent = 100;

    public GuardTrigger(int entityToProtectCFGId) {
        this.entityToProtectCFGId = entityToProtectCFGId;
    }

    public void onBegin(WorldChallenge challenge) {
        challenge.setGuardEntity(
                challenge
                        .getScene()
                        .getEntityByConfigId(entityToProtectCFGId, challenge.getGroup().id));
        lastSendPercent = challenge.getGuardEntityHpPercent();
        challenge
                .getScene()
                .broadcastPacket(new PacketChallengeDataNotify(challenge, 2, lastSendPercent));
    }

    @Override
    public void onGadgetDamage(WorldChallenge challenge, EntityGadget gadget) {
        if (gadget.getConfigId() != entityToProtectCFGId
                || gadget.getGroupId() != challenge.getGroup().id
                || gadget.getScene() != challenge.getScene()
                || challenge.getScene().getEntityById(gadget.getId()) != gadget) {
            return;
        }
        if (challenge.getGuardEntity() == null) {
            // A challenge may begin before its protected gadget has spawned. A real damage
            // callback can bind only the unique live gadget with the authored group/config.
            long matches = challenge.getScene().getEntities().values().stream()
                    .filter(entity -> entity.getGroupId() == challenge.getGroup().id
                            && entity.getConfigId() == entityToProtectCFGId)
                    .count();
            if (matches != 1) return;
            challenge.setGuardEntity(gadget);
        }
        // Never switch an already bound guard to a different entity with a reused config ID.
        if (challenge.getGuardEntity() != gadget) return;
        var percent = challenge.getGuardEntityHpPercent();

        if (percent != lastSendPercent) {
            challenge
                    .getScene()
                    .broadcastPacket(new PacketChallengeDataNotify(challenge, 2, percent));
            lastSendPercent = percent;
        }

        if (percent <= 0) {
            challenge.fail();
        }
    }
}
