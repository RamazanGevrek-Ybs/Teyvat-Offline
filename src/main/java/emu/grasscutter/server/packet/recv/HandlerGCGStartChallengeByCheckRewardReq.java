package emu.grasscutter.server.packet.recv;

import emu.grasscutter.game.gcg.GcgSystem;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.GCGDuelMessages.*;
import emu.grasscutter.server.game.GameSession;

@Opcodes(PacketOpcodes.GCGStartChallengeByCheckRewardReq)
public class HandlerGCGStartChallengeByCheckRewardReq extends PacketHandler {
    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        var req = GCGStartChallengeByCheckRewardReq.parseFrom(payload);
        GcgSystem.start(
                session.getPlayer(),
                req.getLevelType(),
                req.getConfigId(),
                req.getLevelId(),
                error -> {
                    var packet = new BasePacket(PacketOpcodes.GCGStartChallengeByCheckRewardRsp);
                    packet.setData(
                            GCGStartChallengeByCheckRewardRsp.newBuilder()
                                    .setRetcode(error)
                                    .setLevelType(req.getLevelType())
                                    .setConfigId(req.getConfigId())
                                    .setLevelId(req.getLevelId()));
                    session.send(packet);
                });
    }
}
