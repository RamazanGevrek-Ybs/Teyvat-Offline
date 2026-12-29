package emu.grasscutter.server.packet.recv;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.RoleCombatSelectCardReqOuterClass.RoleCombatSelectCardReq;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.send.PacketRoleCombatSelectCardRsp;

/** Takes a card of the open event. */
@Opcodes(PacketOpcodes.RoleCombatSelectCardReq)
public class HandlerRoleCombatSelectCardReq extends PacketHandler {

    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        var req = RoleCombatSelectCardReq.parseFrom(payload);
        var card = session.getPlayer().getTheaterManager().takeCard(req.getIndex());
        session.send(new PacketRoleCombatSelectCardRsp(card));
    }
}
