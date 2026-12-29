package emu.grasscutter.server.packet.recv;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.RoleCombatEventDetailReqOuterClass.RoleCombatEventDetailReq;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.send.PacketRoleCombatEventDetailRsp;

/** Opens one of the events between two acts. */
@Opcodes(PacketOpcodes.RoleCombatEventDetailReq)
public class HandlerRoleCombatEventDetailReq extends PacketHandler {

    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        var req = RoleCombatEventDetailReq.parseFrom(payload);
        boolean open = session.getPlayer().getTheaterManager().openEvent(req.getIndex());
        session.send(new PacketRoleCombatEventDetailRsp(open));
    }
}
