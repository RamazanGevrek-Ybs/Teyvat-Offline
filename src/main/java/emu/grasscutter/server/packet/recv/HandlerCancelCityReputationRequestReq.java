package emu.grasscutter.server.packet.recv;

import emu.grasscutter.game.city.CityReputationManager;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.CancelCityReputationRequestReqOuterClass.CancelCityReputationRequestReq;
import emu.grasscutter.server.game.GameSession;

@Opcodes(PacketOpcodes.CancelCityReputationRequestReq)
public class HandlerCancelCityReputationRequestReq extends PacketHandler {
    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        var req = CancelCityReputationRequestReq.parseFrom(payload);
        new CityReputationManager(session.getPlayer())
                .acceptOrCancel(req.getCityId(), req.getRequestId(), PacketOpcodes.CancelCityReputationRequestReq);
    }
}
