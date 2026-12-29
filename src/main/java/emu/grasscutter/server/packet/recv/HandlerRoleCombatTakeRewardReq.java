package emu.grasscutter.server.packet.recv;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.RoleCombatTakeRewardReqOuterClass.RoleCombatTakeRewardReq;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.send.PacketRoleCombatTakeRewardRsp;

/** Takes the rewards of this season for acts. */
@Opcodes(PacketOpcodes.RoleCombatTakeRewardReq)
public class HandlerRoleCombatTakeRewardReq extends PacketHandler {

    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        var req = RoleCombatTakeRewardReq.parseFrom(payload);
        var acts = req.getActListList();
        boolean taken = session.getPlayer().getTheaterManager().takeActRewards(acts, req.getExtraListList());
        session.send(new PacketRoleCombatTakeRewardRsp(acts, taken));
    }
}
