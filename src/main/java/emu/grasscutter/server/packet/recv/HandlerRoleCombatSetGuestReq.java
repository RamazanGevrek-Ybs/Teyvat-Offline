package emu.grasscutter.server.packet.recv;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.RoleCombatSetGuestReqOuterClass.RoleCombatSetGuestReq;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.send.PacketRoleCombatSetGuestRsp;

/** The characters friends can invite were chosen. */
@Opcodes(PacketOpcodes.RoleCombatSetGuestReq)
public class HandlerRoleCombatSetGuestReq extends PacketHandler {

    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        var req = RoleCombatSetGuestReq.parseFrom(payload);
        session.send(
                new PacketRoleCombatSetGuestRsp(
                        session.getPlayer().getTheaterManager().getGuests()
                                .offer(req.getAvatarIdListList())));
    }
}
