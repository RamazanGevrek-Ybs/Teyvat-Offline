package emu.grasscutter.server.packet.recv;

import emu.grasscutter.game.city.TribalReputationManager;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.ItemParamOuterClass.ItemParam;
import emu.grasscutter.net.proto.RetcodeOuterClass.Retcode;
import emu.grasscutter.net.proto.TakeTribalReputationParentQuestReqOuterClass.TakeTribalReputationParentQuestReq;
import emu.grasscutter.net.proto.TakeTribalReputationParentQuestRspOuterClass.TakeTribalReputationParentQuestRsp;
import emu.grasscutter.server.game.GameSession;

@Opcodes(PacketOpcodes.TakeTribalReputationParentQuestReq)
public class HandlerTakeTribalReputationParentQuestReq extends PacketHandler {
    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        var req = TakeTribalReputationParentQuestReq.parseFrom(payload);
        var reputation = new TribalReputationManager(session.getPlayer());
        var quests = req.getParentQuestListList();
        var items = reputation.takeQuestRewards(req.getTribeId(), quests);
        var rsp =
                TakeTribalReputationParentQuestRsp.newBuilder()
                        .setTribeId(req.getTribeId())
                        .addAllParentQuestList(quests);
        if (items.isEmpty()) rsp.setRetcode(Retcode.RET_FAIL_VALUE);
        for (var item : items) {
            rsp.addItemList(
                    ItemParam.newBuilder().setItemId(item.getItemId()).setCount(item.getCount()));
        }
        var packet = new BasePacket(PacketOpcodes.TakeTribalReputationParentQuestRsp);
        packet.setData(rsp);
        session.send(packet);
    }
}
