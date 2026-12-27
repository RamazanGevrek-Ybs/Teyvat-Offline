package emu.grasscutter.server.packet.recv;

import emu.grasscutter.game.gcg.GcgSystem;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.GCGDuelMessages.*;
import emu.grasscutter.server.game.GameSession;

@Opcodes(PacketOpcodes.GCGSettleOptionReq)
public class HandlerGCGSettleOptionReq extends PacketHandler {
    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        var option = GCGSettleOptionReq.parseFrom(payload).getOption();
        int error = GcgSystem.choose(session.getPlayer(), option);
        var packet = new BasePacket(PacketOpcodes.GCGSettleOptionRsp);
        packet.setData(GCGSettleOptionRsp.newBuilder().setOption(option).setRetcode(error));
        session.send(packet);
        if (error == 0) GcgSystem.follow(session.getPlayer(), option);
    }
}
