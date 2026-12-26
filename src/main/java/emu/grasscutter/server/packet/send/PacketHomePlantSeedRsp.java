package emu.grasscutter.server.packet.send;

import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.packet.PacketOpcodes;
import emu.grasscutter.net.proto.HomePlantSeedRspOuterClass.HomePlantSeedRsp;

public class PacketHomePlantSeedRsp extends BasePacket {
    public PacketHomePlantSeedRsp(int retcode) {
        super(PacketOpcodes.HomePlantSeedRsp);
        this.setData(HomePlantSeedRsp.newBuilder().setRetcode(retcode).build());
    }
}
