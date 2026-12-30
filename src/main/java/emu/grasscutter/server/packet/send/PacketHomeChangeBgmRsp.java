package emu.grasscutter.server.packet.send;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.HomeChangeBgmRspOuterClass;

public class PacketHomeChangeBgmRsp extends BasePacket {
    public PacketHomeChangeBgmRsp() {
        this(0);
    }

    public PacketHomeChangeBgmRsp(int retcode) {
        super(PacketOpcodes.HomeChangeBgmRsp);

        var rsp = HomeChangeBgmRspOuterClass.HomeChangeBgmRsp.newBuilder().setRetcode(retcode).build();

        this.setData(rsp);
    }
}
