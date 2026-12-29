package emu.grasscutter.server.packet.recv;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.send.PacketRoleCombatFinalResultRsp;

/** "Continue" on the result page of the last act. */
@Opcodes(PacketOpcodes.RoleCombatFinalResultReq)
public class HandlerRoleCombatFinalResultReq extends PacketHandler {

    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        var result = session.getPlayer().getTheaterManager().finalResult();
        if (result != null) session.send(new PacketRoleCombatFinalResultRsp(result));
    }
}
