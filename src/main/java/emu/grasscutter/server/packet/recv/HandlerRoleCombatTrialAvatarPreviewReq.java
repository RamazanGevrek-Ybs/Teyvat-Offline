package emu.grasscutter.server.packet.recv;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.send.PacketRoleCombatTrialAvatarPreviewRsp;

/** The page shows the lent opening characters with their equipment. */
@Opcodes(PacketOpcodes.RoleCombatTrialAvatarPreviewReq)
public class HandlerRoleCombatTrialAvatarPreviewReq extends PacketHandler {

    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        session.send(
                new PacketRoleCombatTrialAvatarPreviewRsp(
                        session.getPlayer().getTheaterManager().trialPreviews()));
    }
}
