package emu.grasscutter.server.packet.recv;

import emu.grasscutter.game.city.TribalReputationManager;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.GetCityTribalReputationInfoReqOuterClass.GetCityTribalReputationInfoReq;
import emu.grasscutter.server.game.GameSession;

@Opcodes(PacketOpcodes.GetCityTribalReputationInfoReq)
public class HandlerGetCityTribalReputationInfoReq extends PacketHandler {
    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        var req = GetCityTribalReputationInfoReq.parseFrom(payload);
        var reputation = new TribalReputationManager(session.getPlayer());
        reputation.sendCityInfo(req.getCityId());
    }
}
