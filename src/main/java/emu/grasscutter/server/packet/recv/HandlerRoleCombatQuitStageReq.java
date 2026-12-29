package emu.grasscutter.server.packet.recv;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.server.game.GameSession;

/** Leaves the stage; the run stays saved. */
@Opcodes(PacketOpcodes.RoleCombatQuitStageReq)
public class HandlerRoleCombatQuitStageReq extends PacketHandler {

    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        session.getServer().getDungeonSystem().exitDungeon(session.getPlayer());
    }
}
