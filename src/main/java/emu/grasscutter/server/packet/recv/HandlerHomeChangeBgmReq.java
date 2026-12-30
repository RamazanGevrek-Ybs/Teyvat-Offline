package emu.grasscutter.server.packet.recv;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.HomeChangeBgmReqOuterClass;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.send.*;

@Opcodes(PacketOpcodes.HomeChangeBgmReq)
public class HandlerHomeChangeBgmReq extends PacketHandler {
    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        var req = HomeChangeBgmReqOuterClass.HomeChangeBgmReq.parseFrom(payload);

        int homeBgmId = req.getBgmId();
        var home = session.getPlayer().getHome();

        if (emu.grasscutter.config.NaturalProfilePolicy.enabled()) {
            var player = session.getPlayer();
            if (!(player.getWorld() instanceof emu.grasscutter.game.home.HomeWorld world)
                    || world != player.getCurHomeWorld()) {
                session.send(new PacketHomeChangeBgmRsp(
                        emu.grasscutter.net.proto.RetcodeOuterClass.Retcode.RET_HOME_PLAYER_NOT_IN_HOME_WORLD_VALUE));
                return;
            }
            if (world.getHost().getUid() != player.getUid()) {
                session.send(new PacketHomeChangeBgmRsp(
                        emu.grasscutter.net.proto.RetcodeOuterClass.Retcode.RET_HOME_PLAYER_NOT_IN_SELF_HOME_WORLD_VALUE));
                return;
            }
            int ret = emu.grasscutter.game.home.NaturalHomeBgmAuthority.validate(home, homeBgmId);
            if (ret != emu.grasscutter.net.proto.RetcodeOuterClass.Retcode.RET_SUCC_VALUE) {
                session.send(new PacketHomeChangeBgmRsp(ret));
                return;
            }
        }

        home.getHomeSceneItem(session.getPlayer().getSceneId()).setHomeBgmId(homeBgmId);
        home.save();

        session.getPlayer().getScene().broadcastPacket(new PacketHomeChangeBgmNotify(homeBgmId));
        session.send(new PacketHomeChangeBgmRsp());
    }
}
