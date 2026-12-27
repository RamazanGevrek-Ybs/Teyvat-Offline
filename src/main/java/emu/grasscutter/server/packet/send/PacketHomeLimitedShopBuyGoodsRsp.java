package emu.grasscutter.server.packet.send;

import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.packet.PacketOpcodes;
import emu.grasscutter.net.proto.HomeLimitedShopBuyGoodsRspOuterClass.HomeLimitedShopBuyGoodsRsp;
import emu.grasscutter.net.proto.HomeLimitedShopGoodsOuterClass.HomeLimitedShopGoods;
import java.util.List;

public class PacketHomeLimitedShopBuyGoodsRsp extends BasePacket {
    public PacketHomeLimitedShopBuyGoodsRsp(List<HomeLimitedShopGoods> goods, int goodsId, int count) {
        super(PacketOpcodes.HomeLimitedShopBuyGoodsRsp);
        var proto =
                HomeLimitedShopBuyGoodsRsp.newBuilder().addAllGoodsList(goods).setBuyCount(count);
        goods.stream()
                .filter(offer -> offer.getGoodsId() == goodsId)
                .findFirst()
                .ifPresent(proto::setGoods);
        this.setData(proto.build());
    }

    public PacketHomeLimitedShopBuyGoodsRsp(int retcode) {
        super(PacketOpcodes.HomeLimitedShopBuyGoodsRsp);
        this.setData(HomeLimitedShopBuyGoodsRsp.newBuilder().setRetcode(retcode).build());
    }
}
