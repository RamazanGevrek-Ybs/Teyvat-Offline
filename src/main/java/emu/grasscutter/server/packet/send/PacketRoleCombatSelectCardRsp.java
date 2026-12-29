package emu.grasscutter.server.packet.send;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.RetcodeOuterClass.Retcode;
import emu.grasscutter.net.proto.RoleCombatDataOuterClass.RoleCombatCard;
import emu.grasscutter.net.proto.RoleCombatSelectCardRspOuterClass.RoleCombatSelectCardRsp;

public class PacketRoleCombatSelectCardRsp extends BasePacket {

    /** @param card the card that was taken; null when the choice was not possible */
    public PacketRoleCombatSelectCardRsp(RoleCombatCard card) {
        super(PacketOpcodes.RoleCombatSelectCardRsp);
        var rsp = RoleCombatSelectCardRsp.newBuilder();
        if (card == null) rsp.setRetcode(Retcode.RET_FAIL.getNumber());
        else rsp.setCard(card);
        this.setData(rsp.build());
    }
}
