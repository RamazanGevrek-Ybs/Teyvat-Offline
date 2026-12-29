package emu.grasscutter.server.packet.recv;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.send.PacketRoleCombatGuestRecordRsp;

/** Which friends the own characters have helped. */
@Opcodes(PacketOpcodes.RoleCombatGuestRecordReq)
public class HandlerRoleCombatGuestRecordReq extends PacketHandler {

    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        session.send(
                new PacketRoleCombatGuestRecordRsp(
                        session.getPlayer().getTheaterManager().getGuests().supports()));
    }
}
