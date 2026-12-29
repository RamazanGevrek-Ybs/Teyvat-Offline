package emu.grasscutter.server.packet.send;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.RoleCombatDataNotifyOuterClass.RoleCombatDataNotify;
import emu.grasscutter.net.proto.RoleCombatDataOuterClass.RoleCombatData;

public class PacketRoleCombatDataNotify extends BasePacket {

    public PacketRoleCombatDataNotify(RoleCombatData data) {
        super(PacketOpcodes.RoleCombatDataNotify);
        this.setData(RoleCombatDataNotify.newBuilder().setData(data).build());
    }
}
