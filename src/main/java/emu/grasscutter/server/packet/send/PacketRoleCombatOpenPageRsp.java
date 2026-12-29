package emu.grasscutter.server.packet.send;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.RetcodeOuterClass.Retcode;
import emu.grasscutter.net.proto.RoleCombatDataOuterClass.RoleCombatData;
import emu.grasscutter.net.proto.RoleCombatOpenPageRspOuterClass.RoleCombatOpenPageRsp;
import emu.grasscutter.net.proto.RoleCombatScheduleDetailOuterClass.RoleCombatScheduleDetail;

public class PacketRoleCombatOpenPageRsp extends BasePacket {

    /** @param detail the season; null when there is none */
    public PacketRoleCombatOpenPageRsp(RoleCombatScheduleDetail detail, RoleCombatData data) {
        super(PacketOpcodes.RoleCombatOpenPageRsp);

        var rsp = RoleCombatOpenPageRsp.newBuilder();
        if (detail == null) rsp.setRetcode(Retcode.RET_SVR_ERROR_VALUE);
        else rsp.setCombatDetail(detail).setData(data);
        this.setData(rsp.build());
    }
}
