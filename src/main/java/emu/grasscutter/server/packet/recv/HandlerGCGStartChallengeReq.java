package emu.grasscutter.server.packet.recv;

import emu.grasscutter.game.gcg.GcgSystem;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.GCGDuelMessages.*;
import emu.grasscutter.server.game.GameSession;

@Opcodes(PacketOpcodes.GCGStartChallengeReq)
public class HandlerGCGStartChallengeReq extends PacketHandler {
    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        var req = GCGStartChallengeReq.parseFrom(payload);
        GcgSystem.start(
                session.getPlayer(),
                req.getLevelType(),
                req.getConfigId(),
                req.getLevelId(),
                error -> {
                    var packet = new BasePacket(PacketOpcodes.GCGStartChallengeRsp);
                    packet.setData(
                            GCGStartChallengeRsp.newBuilder()
                                    .setRetcode(error)
                                    .setLevelType(req.getLevelType())
                                    .setConfigId(req.getConfigId())
                                    .setLevelId(req.getLevelId()));
                    session.send(packet);
                });
    }
}
