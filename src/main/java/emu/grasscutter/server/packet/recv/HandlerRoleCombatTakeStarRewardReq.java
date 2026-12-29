package emu.grasscutter.server.packet.recv;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.RoleCombatTakeStarRewardReqOuterClass.RoleCombatTakeStarRewardReq;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.send.PacketRoleCombatTakeRewardRsp;

/** Takes the rewards of this season for stars. */
@Opcodes(PacketOpcodes.RoleCombatTakeStarRewardReq)
public class HandlerRoleCombatTakeStarRewardReq extends PacketHandler {

    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        var stars = RoleCombatTakeStarRewardReq.parseFrom(payload).getStarListList();
        boolean taken = session.getPlayer().getTheaterManager().takeStarRewards(stars);
        // Its own answer is not known; the page also accepts this one.
        session.send(new PacketRoleCombatTakeRewardRsp(stars, taken));
    }
}
