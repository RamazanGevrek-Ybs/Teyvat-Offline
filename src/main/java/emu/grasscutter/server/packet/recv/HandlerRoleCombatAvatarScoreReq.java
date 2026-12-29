package emu.grasscutter.server.packet.recv;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.send.PacketRoleCombatAvatarScoreRsp;

/** "Automatic choice" on the page of the main cast. */
@Opcodes(PacketOpcodes.RoleCombatAvatarScoreReq)
public class HandlerRoleCombatAvatarScoreReq extends PacketHandler {

    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        session.send(
                new PacketRoleCombatAvatarScoreRsp(
                        session.getPlayer().getTheaterManager().avatarScores()));
    }
}
