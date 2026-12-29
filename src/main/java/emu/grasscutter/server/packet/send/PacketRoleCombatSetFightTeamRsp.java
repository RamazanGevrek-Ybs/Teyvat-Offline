package emu.grasscutter.server.packet.send;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.RetcodeOuterClass.Retcode;
import emu.grasscutter.net.proto.RoleCombatSetFightTeamRspOuterClass.RoleCombatSetFightTeamRsp;

public class PacketRoleCombatSetFightTeamRsp extends BasePacket {

    public PacketRoleCombatSetFightTeamRsp(boolean done) {
        super(PacketOpcodes.RoleCombatSetFightTeamRsp);
        var retcode = done ? Retcode.RET_SUCC : Retcode.RET_FAIL;
        this.setData(
                RoleCombatSetFightTeamRsp.newBuilder().setRetcode(retcode.getNumber()).build());
    }
}
