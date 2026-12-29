package emu.grasscutter.server.packet.send;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.RoleCombatActResultOuterClass.RoleCombatActResult;
import emu.grasscutter.net.proto.RoleCombatFinalResultRspOuterClass.RoleCombatFinalResultRsp;

public class PacketRoleCombatFinalResultRsp extends BasePacket {

    public PacketRoleCombatFinalResultRsp(RoleCombatActResult result) {
        super(PacketOpcodes.RoleCombatFinalResultRsp);
        this.setData(RoleCombatFinalResultRsp.newBuilder().setResult(result).build());
    }
}
