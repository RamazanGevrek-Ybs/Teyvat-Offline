package emu.grasscutter.server.packet.send;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.RoleCombatGuestPageRspOuterClass.RoleCombatGuestPageRsp;

public class PacketRoleCombatGuestPageRsp extends BasePacket {
    public PacketRoleCombatGuestPageRsp(int supportCount) {
        super(PacketOpcodes.RoleCombatGuestPageRsp);
        this.setData(RoleCombatGuestPageRsp.newBuilder().setSupportCount(supportCount));
    }
}
