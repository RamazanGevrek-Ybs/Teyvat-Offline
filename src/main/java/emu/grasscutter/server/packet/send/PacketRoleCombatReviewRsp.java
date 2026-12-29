package emu.grasscutter.server.packet.send;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.RoleCombatReviewRspOuterClass.RoleCombatReviewRsp;

public class PacketRoleCombatReviewRsp extends BasePacket {
    public PacketRoleCombatReviewRsp(RoleCombatReviewRsp reviews) {
        super(PacketOpcodes.RoleCombatReviewRsp);
        this.setData(reviews);
    }
}
