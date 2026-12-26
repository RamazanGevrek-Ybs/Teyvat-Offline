package emu.grasscutter.server.packet.recv;

import emu.grasscutter.game.city.CityReputationManager;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.ItemParamOuterClass.ItemParam;
import emu.grasscutter.net.proto.RetcodeOuterClass.Retcode;
import emu.grasscutter.net.proto.TakeCityReputationLevelRewardReqOuterClass.TakeCityReputationLevelRewardReq;
import emu.grasscutter.net.proto.TakeCityReputationLevelRewardRspOuterClass.TakeCityReputationLevelRewardRsp;
import emu.grasscutter.server.game.GameSession;

@Opcodes(PacketOpcodes.TakeCityReputationLevelRewardReq)
public class HandlerTakeCityReputationLevelRewardReq extends PacketHandler {
    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        var req = TakeCityReputationLevelRewardReq.parseFrom(payload);
        var items = new CityReputationManager(session.getPlayer())
                .takeLevelReward(req.getCityId(), req.getLevel());
        var rsp = TakeCityReputationLevelRewardRsp.newBuilder().setCityId(req.getCityId()).setLevel(req.getLevel());
        if (items.isEmpty()) rsp.setRetcode(Retcode.RET_FAIL_VALUE);
        for (var item : items) {
            rsp.addItemList(
                    ItemParam.newBuilder().setItemId(item.getItemId()).setCount(item.getCount()));
        }
        var packet = new BasePacket(PacketOpcodes.TakeCityReputationLevelRewardRsp);
        packet.setData(rsp);
        session.send(packet);
    }
}
