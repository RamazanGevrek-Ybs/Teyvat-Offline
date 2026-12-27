package emu.grasscutter.server.packet.recv;

import emu.grasscutter.game.home.HomeLimitedShop;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.RetcodeOuterClass.Retcode;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.send.PacketHomeLimitedShopGoodsListRsp;

/** Opens the travelling salesman's shop in the Serenitea Pot. */
@Opcodes(PacketOpcodes.HomeLimitedShopGoodsListReq)
public class HandlerHomeLimitedShopGoodsListReq extends PacketHandler {
    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        var player = session.getPlayer();
        var world = player.getCurHomeWorld();
        session.send(
                world == null
                        ? new PacketHomeLimitedShopGoodsListRsp(
                                Retcode.RET_HOME_LIMITED_SHOP_CLOSE_VALUE)
                        : new PacketHomeLimitedShopGoodsListRsp(
                                HomeLimitedShop.list(world.getHome(), player)));
    }
}
