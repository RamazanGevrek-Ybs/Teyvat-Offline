package emu.grasscutter.server.packet.send;

import emu.grasscutter.game.avatar.Avatar;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.RoleCombatGuestDetailRspOuterClass.RoleCombatGuestDetailRsp;

public class PacketRoleCombatGuestDetailRsp extends BasePacket {
    public PacketRoleCombatGuestDetailRsp(Characters characters, boolean choice) {
        super(PacketOpcodes.RoleCombatGuestDetailRsp);
        this.setData(characters.rsp.setIsChoice(choice));
    }

    /** The characters with their owners. */
    public static final class Characters {
        private final RoleCombatGuestDetailRsp.Builder rsp = RoleCombatGuestDetailRsp.newBuilder();

        public void add(int uid, Avatar avatar) {
            this.rsp.addUidList(uid).addAvatarInfoList(avatar.toShowAvatarInfoProto());
        }
    }
}
