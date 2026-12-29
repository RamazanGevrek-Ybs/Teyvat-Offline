package emu.grasscutter.server.packet.recv;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.RoleCombatTakeOneoffRewardReqOuterClass.RoleCombatTakeOneoffRewardReq;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.send.PacketRoleCombatTakeOneoffRewardRsp;

/** Takes the rewards for acts that were won for the first time. */
@Opcodes(PacketOpcodes.RoleCombatTakeOneoffRewardReq)
public class HandlerRoleCombatTakeOneoffRewardReq extends PacketHandler {

    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        var req = RoleCombatTakeOneoffRewardReq.parseFrom(payload);
        var acts = req.getActListList();
        boolean taken = session.getPlayer().getTheaterManager().takeFirstActRewards(acts, req.getExtraListList());
        session.send(new PacketRoleCombatTakeOneoffRewardRsp(acts, taken));
    }
}
