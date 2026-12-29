package emu.grasscutter.server.packet.recv;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.server.game.GameSession;

/** "Start again" on the result page of a won act. */
@Opcodes(PacketOpcodes.RoleCombatRestartActReq)
public class HandlerRoleCombatRestartActReq extends PacketHandler {

    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        session.getPlayer().getTheaterManager().restartAct();
    }
}
