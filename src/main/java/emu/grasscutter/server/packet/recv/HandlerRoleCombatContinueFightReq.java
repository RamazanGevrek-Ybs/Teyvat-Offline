package emu.grasscutter.server.packet.recv;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.server.game.GameSession;

/** Back to the stage of a run that was left. */
@Opcodes(PacketOpcodes.RoleCombatContinueFightReq)
public class HandlerRoleCombatContinueFightReq extends PacketHandler {

    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        session.getPlayer().getTheaterManager().resume();
    }
}
