package emu.grasscutter.server.packet.send;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.RoleCombatFriendAvatarRspOuterClass.RoleCombatFriendAvatarRsp;
import java.util.List;

public class PacketRoleCombatFriendAvatarRsp extends BasePacket {
    public PacketRoleCombatFriendAvatarRsp(List<RoleCombatFriendAvatarRsp.Friend> friends) {
        super(PacketOpcodes.RoleCombatFriendAvatarRsp);
        this.setData(RoleCombatFriendAvatarRsp.newBuilder().addAllFriendList(friends));
    }
}
