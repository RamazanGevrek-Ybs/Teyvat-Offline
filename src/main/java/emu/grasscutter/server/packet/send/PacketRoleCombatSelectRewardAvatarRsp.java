package emu.grasscutter.server.packet.send;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.RetcodeOuterClass.Retcode;
import emu.grasscutter.net.proto.RoleCombatSelectRewardAvatarRspOuterClass.RoleCombatSelectRewardAvatarRsp;

public class PacketRoleCombatSelectRewardAvatarRsp extends BasePacket {

    /** @param guid the character that joined; 0 when the choice was not possible */
    public PacketRoleCombatSelectRewardAvatarRsp(long guid) {
        super(PacketOpcodes.RoleCombatSelectRewardAvatarRsp);
        var retcode = guid == 0 ? Retcode.RET_FAIL : Retcode.RET_SUCC;
        this.setData(
                RoleCombatSelectRewardAvatarRsp.newBuilder()
                        .setRetcode(retcode.getNumber())
                        .setAvatarGuid(guid)
                        .build());
    }
}
