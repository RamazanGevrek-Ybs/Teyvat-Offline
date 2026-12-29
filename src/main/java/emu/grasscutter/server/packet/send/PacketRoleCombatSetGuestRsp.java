package emu.grasscutter.server.packet.send;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.RoleCombatSetGuestRspOuterClass.RoleCombatSetGuestRsp;
import java.util.List;

public class PacketRoleCombatSetGuestRsp extends BasePacket {
    public PacketRoleCombatSetGuestRsp(List<Integer> avatarIds) {
        super(PacketOpcodes.RoleCombatSetGuestRsp);
        this.setData(RoleCombatSetGuestRsp.newBuilder().addAllAvatarIdList(avatarIds));
    }
}
