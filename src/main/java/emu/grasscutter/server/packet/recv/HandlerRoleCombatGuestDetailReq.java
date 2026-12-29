package emu.grasscutter.server.packet.recv;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.RoleCombatGuestDetailReqOuterClass.RoleCombatGuestDetailReq;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.send.PacketRoleCombatGuestDetailRsp;

/** Level, talents and equipment of the characters friends offer. */
@Opcodes(PacketOpcodes.RoleCombatGuestDetailReq)
public class HandlerRoleCombatGuestDetailReq extends PacketHandler {

    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        var req = RoleCombatGuestDetailReq.parseFrom(payload);
        var rsp = new PacketRoleCombatGuestDetailRsp.Characters();
        var guests = session.getPlayer().getTheaterManager().getGuests();
        for (var friend : req.getFriendListList()) {
            guests.guests(friend.getUid(), friend.getAvatarIdListList())
                    .forEach(a -> rsp.add(friend.getUid(), a));
            if (req.getIsChoice())
                guests.choose(friend.getUid(), friend.getAvatarIdListList());
        }
        session.send(new PacketRoleCombatGuestDetailRsp(rsp, req.getIsChoice()));
    }
}
