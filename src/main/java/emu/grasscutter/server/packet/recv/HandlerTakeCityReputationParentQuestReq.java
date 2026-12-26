package emu.grasscutter.server.packet.recv;

import emu.grasscutter.game.city.CityReputationManager;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.ItemParamOuterClass.ItemParam;
import emu.grasscutter.net.proto.RetcodeOuterClass.Retcode;
import emu.grasscutter.net.proto.TakeCityReputationParentQuestReqOuterClass.TakeCityReputationParentQuestReq;
import emu.grasscutter.net.proto.TakeCityReputationParentQuestRspOuterClass.TakeCityReputationParentQuestRsp;
import emu.grasscutter.server.game.GameSession;

@Opcodes(PacketOpcodes.TakeCityReputationParentQuestReq)
public class HandlerTakeCityReputationParentQuestReq extends PacketHandler {
    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        var req = TakeCityReputationParentQuestReq.parseFrom(payload);
        var items = new CityReputationManager(session.getPlayer())
                .takeQuestRewards(req.getCityId(), req.getParentQuestListList());
        var rsp = TakeCityReputationParentQuestRsp.newBuilder().setCityId(req.getCityId()).addAllParentQuestList(req.getParentQuestListList());
        if (items.isEmpty()) rsp.setRetcode(Retcode.RET_FAIL_VALUE);
        for (var item : items) {
            rsp.addItemList(
                    ItemParam.newBuilder().setItemId(item.getItemId()).setCount(item.getCount()));
        }
        var packet = new BasePacket(PacketOpcodes.TakeCityReputationParentQuestRsp);
        packet.setData(rsp);
        session.send(packet);
    }
}
