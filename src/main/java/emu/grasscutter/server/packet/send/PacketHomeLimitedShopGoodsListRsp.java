package emu.grasscutter.server.packet.send;

import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.packet.PacketOpcodes;
import emu.grasscutter.net.proto.HomeLimitedShopGoodsListRspOuterClass.HomeLimitedShopGoodsListRsp;
import emu.grasscutter.net.proto.HomeLimitedShopGoodsOuterClass.HomeLimitedShopGoods;
import emu.grasscutter.net.proto.HomeLimitedShopOuterClass.HomeLimitedShop;
import java.util.List;

public class PacketHomeLimitedShopGoodsListRsp extends BasePacket {
    public PacketHomeLimitedShopGoodsListRsp(List<HomeLimitedShopGoods> goods) {
        super(PacketOpcodes.HomeLimitedShopGoodsListRsp);
        this.setData(
                HomeLimitedShopGoodsListRsp.newBuilder()
                        .setShop(HomeLimitedShop.newBuilder().addAllGoodsList(goods))
                        .build());
    }

    public PacketHomeLimitedShopGoodsListRsp(int retcode) {
        super(PacketOpcodes.HomeLimitedShopGoodsListRsp);
        this.setData(HomeLimitedShopGoodsListRsp.newBuilder().setRetcode(retcode).build());
    }
}
