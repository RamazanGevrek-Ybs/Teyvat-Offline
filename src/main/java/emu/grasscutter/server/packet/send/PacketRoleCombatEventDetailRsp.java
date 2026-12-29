package emu.grasscutter.server.packet.send;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.RetcodeOuterClass.Retcode;
import emu.grasscutter.net.proto.RoleCombatEventDetailRspOuterClass.RoleCombatEventDetailRsp;

public class PacketRoleCombatEventDetailRsp extends BasePacket {

    public PacketRoleCombatEventDetailRsp(boolean open) {
        super(PacketOpcodes.RoleCombatEventDetailRsp);
        var retcode = open ? Retcode.RET_SUCC : Retcode.RET_FAIL;
        this.setData(
                RoleCombatEventDetailRsp.newBuilder().setRetcode(retcode.getNumber()).build());
    }
}
