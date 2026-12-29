package emu.grasscutter.server.packet.send;

import emu.grasscutter.game.avatar.Avatar;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.RoleCombatTrialAvatarPreviewRspOuterClass.RoleCombatTrialAvatarPreviewRsp;
import java.util.List;

public class PacketRoleCombatTrialAvatarPreviewRsp extends BasePacket {
    public PacketRoleCombatTrialAvatarPreviewRsp(List<Avatar> avatars) {
        super(PacketOpcodes.RoleCombatTrialAvatarPreviewRsp);
        var rsp = RoleCombatTrialAvatarPreviewRsp.newBuilder();
        avatars.forEach(a -> rsp.addAvatarInfoList(a.toProto()));
        this.setData(rsp);
    }
}
