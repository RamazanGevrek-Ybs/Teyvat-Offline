package emu.grasscutter.server.packet.recv;

import emu.grasscutter.game.home.HomeScene;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.HomePlantSeedReqOuterClass.HomePlantSeedReq;
import emu.grasscutter.net.proto.RetcodeOuterClass.Retcode;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.send.PacketHomePlantSeedRsp;

@Opcodes(PacketOpcodes.HomePlantSeedReq)
public class HandlerHomePlantSeedReq extends PacketHandler {
    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        var req = HomePlantSeedReq.parseFrom(payload);
        var player = session.getPlayer();
        int retcode = Retcode.RET_HOME_PLAYER_NOT_IN_SELF_HOME_WORLD_VALUE;
        if (player.getScene() instanceof HomeScene scene
                && scene.getWorld().getHost().getUid() == player.getUid()) {
            retcode = scene.getFarm()
                            .sow(player, req.getFieldGuid(), req.getIndex(), req.getSeedIdListList());
        }
        session.send(new PacketHomePlantSeedRsp(retcode));
    }
}
