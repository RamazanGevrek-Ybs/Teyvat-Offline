package emu.grasscutter.server.packet.recv;

import emu.grasscutter.game.city.CityReputationManager;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.AcceptCityReputationRequestReqOuterClass.AcceptCityReputationRequestReq;
import emu.grasscutter.server.game.GameSession;

@Opcodes(PacketOpcodes.AcceptCityReputationRequestReq)
public class HandlerAcceptCityReputationRequestReq extends PacketHandler {
    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        var req = AcceptCityReputationRequestReq.parseFrom(payload);
        new CityReputationManager(session.getPlayer())
                .acceptOrCancel(req.getCityId(), req.getRequestId(), PacketOpcodes.AcceptCityReputationRequestReq);
    }
}
