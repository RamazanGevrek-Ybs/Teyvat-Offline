package emu.grasscutter.server.packet.recv;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.RoleCombatSetFightTeamReqOuterClass.RoleCombatSetFightTeamReq;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.send.PacketRoleCombatSetFightTeamRsp;

/** The characters that play the next act. */
@Opcodes(PacketOpcodes.RoleCombatSetFightTeamReq)
public class HandlerRoleCombatSetFightTeamReq extends PacketHandler {

    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        var req = RoleCombatSetFightTeamReq.parseFrom(payload);
        var theater = session.getPlayer().getTheaterManager();
        boolean ready = theater.setFighters(req.getAvatarIdListList());
        session.send(new PacketRoleCombatSetFightTeamRsp(ready));
        if (ready) theater.startFight();
    }
}
