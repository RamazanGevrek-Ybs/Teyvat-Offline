package emu.grasscutter.server.packet.send;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.RetcodeOuterClass.Retcode;
import emu.grasscutter.net.proto.RoleCombatRedrawCardRspOuterClass.RoleCombatRedrawCardRsp;

public class PacketRoleCombatRedrawCardRsp extends BasePacket {

    public PacketRoleCombatRedrawCardRsp(boolean drawn) {
        super(PacketOpcodes.RoleCombatRedrawCardRsp);
        var retcode = drawn ? Retcode.RET_SUCC : Retcode.RET_FAIL;
        this.setData(
                RoleCombatRedrawCardRsp.newBuilder().setRetcode(retcode.getNumber()).build());
    }
}
