package emu.grasscutter.server.packet.send;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.RetcodeOuterClass.Retcode;
import emu.grasscutter.net.proto.RoleCombatSelectEventRspOuterClass.RoleCombatSelectEventRsp;

public class PacketRoleCombatSelectEventRsp extends BasePacket {

    public PacketRoleCombatSelectEventRsp(boolean shown) {
        super(PacketOpcodes.RoleCombatSelectEventRsp);
        var retcode = shown ? Retcode.RET_SUCC : Retcode.RET_FAIL;
        this.setData(
                RoleCombatSelectEventRsp.newBuilder().setRetcode(retcode.getNumber()).build());
    }
}
