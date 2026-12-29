package emu.grasscutter.server.packet.recv;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.RoleCombatSelectEventReqOuterClass.RoleCombatSelectEventReq;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.send.PacketRoleCombatSelectEventRsp;

/** The events between two acts, or new ones. */
@Opcodes(PacketOpcodes.RoleCombatSelectEventReq)
public class HandlerRoleCombatSelectEventReq extends PacketHandler {

    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        var req = RoleCombatSelectEventReq.parseFrom(payload);
        boolean shown = session.getPlayer().getTheaterManager().showEvents(req.getIsReset());
        session.send(new PacketRoleCombatSelectEventRsp(shown));
    }
}
