package emu.grasscutter.server.packet.send;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.RoleCombatScheduleDetailNotifyOuterClass.RoleCombatScheduleDetailNotify;
import emu.grasscutter.net.proto.RoleCombatScheduleDetailOuterClass.RoleCombatScheduleDetail;

public class PacketRoleCombatScheduleDetailNotify extends BasePacket {

    public PacketRoleCombatScheduleDetailNotify(RoleCombatScheduleDetail detail) {
        super(PacketOpcodes.RoleCombatScheduleDetailNotify);
        this.setData(RoleCombatScheduleDetailNotify.newBuilder().setDetail(detail).build());
    }
}
