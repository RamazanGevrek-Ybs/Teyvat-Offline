package emu.grasscutter.server.packet.recv;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.send.PacketRoleCombatReviewRsp;

/** The page of the past performances. */
@Opcodes(PacketOpcodes.RoleCombatReviewReq)
public class HandlerRoleCombatReviewReq extends PacketHandler {

    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        session.send(
                new PacketRoleCombatReviewRsp(session.getPlayer().getTheaterManager().reviews()));
    }
}
