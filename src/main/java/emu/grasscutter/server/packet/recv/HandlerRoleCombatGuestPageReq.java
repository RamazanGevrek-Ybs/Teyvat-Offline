package emu.grasscutter.server.packet.recv;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.send.PacketRoleCombatGuestPageRsp;

/** The page where a player chooses the characters friends can invite. */
@Opcodes(PacketOpcodes.RoleCombatGuestPageReq)
public class HandlerRoleCombatGuestPageReq extends PacketHandler {

    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        session.send(
                new PacketRoleCombatGuestPageRsp(
                        session.getPlayer().getTheaterManager().getGuests().supports().size()));
    }
}
