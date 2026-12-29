package emu.grasscutter.server.packet.recv;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.send.PacketRoleCombatFriendAvatarRsp;

/** The characters friends offer as guests. */
@Opcodes(PacketOpcodes.RoleCombatFriendAvatarReq)
public class HandlerRoleCombatFriendAvatarReq extends PacketHandler {

    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        session.send(
                new PacketRoleCombatFriendAvatarRsp(
                        session.getPlayer().getTheaterManager().getGuests().friends()));
    }
}
