package emu.grasscutter.server.packet.recv;

import emu.grasscutter.game.city.TribalReputationManager;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.GetTribalReputationInfoReqOuterClass.GetTribalReputationInfoReq;
import emu.grasscutter.net.proto.GetTribalReputationInfoRspOuterClass.GetTribalReputationInfoRsp;
import emu.grasscutter.net.proto.RetcodeOuterClass.Retcode;
import emu.grasscutter.server.game.GameSession;

@Opcodes(PacketOpcodes.GetTribalReputationInfoReq)
public class HandlerGetTribalReputationInfoReq extends PacketHandler {
    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        var req = GetTribalReputationInfoReq.parseFrom(payload);
        var reputation = new TribalReputationManager(session.getPlayer());
        var rsp = GetTribalReputationInfoRsp.newBuilder();
        if (TribalReputationManager.hasReputation(req.getTribeId()))
            rsp.setTribalReputationInfo(reputation.info(req.getTribeId()));
        else rsp.setRetcode(Retcode.RET_FAIL_VALUE);
        var packet = new BasePacket(PacketOpcodes.GetTribalReputationInfoRsp);
        packet.setData(rsp);
        session.send(packet);
    }
}
