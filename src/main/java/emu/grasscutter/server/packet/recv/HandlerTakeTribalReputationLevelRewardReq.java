package emu.grasscutter.server.packet.recv;

import emu.grasscutter.game.city.TribalReputationManager;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.RetcodeOuterClass.Retcode;
import emu.grasscutter.net.proto.TakeTribalReputationLevelRewardReqOuterClass.TakeTribalReputationLevelRewardReq;
import emu.grasscutter.net.proto.TakeTribalReputationLevelRewardRspOuterClass.TakeTribalReputationLevelRewardRsp;
import emu.grasscutter.server.game.GameSession;

@Opcodes(PacketOpcodes.TakeTribalReputationLevelRewardReq)
public class HandlerTakeTribalReputationLevelRewardReq extends PacketHandler {
    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        var req = TakeTribalReputationLevelRewardReq.parseFrom(payload);
        var reputation = new TribalReputationManager(session.getPlayer());
        var rsp =
                TakeTribalReputationLevelRewardRsp.newBuilder()
                        .setTribeId(req.getTribeId())
                        .setLevel(req.getLevel());
        if (!reputation.takeLevelReward(req.getTribeId(), req.getLevel()))
            rsp.setRetcode(Retcode.RET_FAIL_VALUE);
        var packet = new BasePacket(PacketOpcodes.TakeTribalReputationLevelRewardRsp);
        packet.setData(rsp);
        session.send(packet);
    }
}
