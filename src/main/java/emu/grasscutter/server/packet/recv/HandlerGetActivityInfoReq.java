package emu.grasscutter.server.packet.recv;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.GetActivityInfoReqOuterClass;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.send.PacketGetActivityInfoRsp;
import java.util.HashSet;
import emu.grasscutter.server.born.BornIntroGate;

@Opcodes(PacketOpcodes.GetActivityInfoReq)
public class HandlerGetActivityInfoReq extends PacketHandler {
    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        var req = GetActivityInfoReqOuterClass.GetActivityInfoReq.parseFrom(payload);

        var player = session.getPlayer();
        if (player == null) return;
        var ids = new HashSet<>(req.getActivityIdListList());
        if (player.getActivityManager() == null
                && BornIntroGate.deferActivityInfoUntilLoginComplete(session, ids)) return;
        session.send(new PacketGetActivityInfoRsp(ids, player.getActivityManager()));
    }
}
