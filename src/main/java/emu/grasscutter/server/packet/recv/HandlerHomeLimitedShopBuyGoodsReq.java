package emu.grasscutter.server.packet.recv;

import emu.grasscutter.game.home.HomeLimitedShop;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.HomeLimitedShopBuyGoodsReqOuterClass.HomeLimitedShopBuyGoodsReq;
import emu.grasscutter.net.proto.RetcodeOuterClass.Retcode;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.send.PacketHomeLimitedShopBuyGoodsRsp;

@Opcodes(PacketOpcodes.HomeLimitedShopBuyGoodsReq)
public class HandlerHomeLimitedShopBuyGoodsReq extends PacketHandler {
    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        var req = HomeLimitedShopBuyGoodsReq.parseFrom(payload);
        var player = session.getPlayer();
        var world = player.getCurHomeWorld();
        if (world == null) {
            session.send(
                    new PacketHomeLimitedShopBuyGoodsRsp(
                            Retcode.RET_HOME_LIMITED_SHOP_CLOSE_VALUE));
            return;
        }
        int goodsId = req.getGoods().getGoodsId();
        int retcode = HomeLimitedShop.buy(world.getHome(), player, goodsId, req.getBuyCount());
        session.send(
                retcode == Retcode.RET_SUCC_VALUE
                        ? new PacketHomeLimitedShopBuyGoodsRsp(
                                HomeLimitedShop.list(world.getHome(), player),
                                goodsId,
                                req.getBuyCount())
                        : new PacketHomeLimitedShopBuyGoodsRsp(retcode));
    }
}
