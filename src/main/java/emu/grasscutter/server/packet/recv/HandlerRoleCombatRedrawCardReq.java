package emu.grasscutter.server.packet.recv;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.send.PacketRoleCombatRedrawCardRsp;

/** Other cards for the open event. */
@Opcodes(PacketOpcodes.RoleCombatRedrawCardReq)
public class HandlerRoleCombatRedrawCardReq extends PacketHandler {

    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        boolean drawn = session.getPlayer().getTheaterManager().redrawCards();
        session.send(new PacketRoleCombatRedrawCardRsp(drawn));
    }
}
