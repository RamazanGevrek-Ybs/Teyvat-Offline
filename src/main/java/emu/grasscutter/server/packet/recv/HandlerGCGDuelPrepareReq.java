package emu.grasscutter.server.packet.recv;

import emu.grasscutter.game.gcg.GcgSystem;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.server.game.GameSession;

@Opcodes(PacketOpcodes.GCGDuelPrepareReq)
public class HandlerGCGDuelPrepareReq extends PacketHandler {
    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        GcgSystem.prepare(session.getPlayer());
    }
}
