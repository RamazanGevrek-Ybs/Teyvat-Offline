package emu.grasscutter.server.packet.send;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.RoleCombatAvatarScoreRspOuterClass.RoleCombatAvatarScoreRsp;
import java.util.Map;

public class PacketRoleCombatAvatarScoreRsp extends BasePacket {
    public PacketRoleCombatAvatarScoreRsp(Map<Integer, Float> scores) {
        super(PacketOpcodes.RoleCombatAvatarScoreRsp);
        this.setData(RoleCombatAvatarScoreRsp.newBuilder().putAllScoreMap(scores));
    }
}
