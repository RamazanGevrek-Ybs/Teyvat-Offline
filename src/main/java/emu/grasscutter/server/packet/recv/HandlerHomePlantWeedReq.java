package emu.grasscutter.server.packet.recv;

import emu.grasscutter.game.home.HomeScene;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.HomePlantWeedReqOuterClass.HomePlantWeedReq;
import emu.grasscutter.net.proto.RetcodeOuterClass.Retcode;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.send.PacketHomePlantWeedRsp;

@Opcodes(PacketOpcodes.HomePlantWeedReq)
public class HandlerHomePlantWeedReq extends PacketHandler {
    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        var req = HomePlantWeedReq.parseFrom(payload);
        var player = session.getPlayer();
        int retcode = Retcode.RET_HOME_PLAYER_NOT_IN_SELF_HOME_WORLD_VALUE;
        if (player.getScene() instanceof HomeScene scene
                && scene.getWorld().getHost().getUid() == player.getUid()) {
            retcode = scene.getFarm().weed(req.getFieldGuid(), req.getIndex());
        }
        session.send(new PacketHomePlantWeedRsp(retcode));
    }
}
