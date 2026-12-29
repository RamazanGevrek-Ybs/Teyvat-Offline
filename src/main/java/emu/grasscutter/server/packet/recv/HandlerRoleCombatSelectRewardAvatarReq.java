package emu.grasscutter.server.packet.recv;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.RoleCombatSelectRewardAvatarReqOuterClass.RoleCombatSelectRewardAvatarReq;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.send.PacketRoleCombatSelectRewardAvatarRsp;

/** The character of the main cast that joins the troupe after an act. */
@Opcodes(PacketOpcodes.RoleCombatSelectRewardAvatarReq)
public class HandlerRoleCombatSelectRewardAvatarReq extends PacketHandler {

    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        var req = RoleCombatSelectRewardAvatarReq.parseFrom(payload);
        long guid = session.getPlayer().getTheaterManager().join(req.getIndex());
        session.send(new PacketRoleCombatSelectRewardAvatarRsp(guid));
    }
}
