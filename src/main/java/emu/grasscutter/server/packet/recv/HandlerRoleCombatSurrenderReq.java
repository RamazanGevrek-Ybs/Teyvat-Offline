package emu.grasscutter.server.packet.recv;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.send.PacketRoleCombatSurrenderRsp;

/** Ends the run for good. */
@Opcodes(PacketOpcodes.RoleCombatSurrenderReq)
public class HandlerRoleCombatSurrenderReq extends PacketHandler {

    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        var run = session.getPlayer().getTheaterManager().giveUp();
        session.send(new PacketRoleCombatSurrenderRsp(run));
    }
}
