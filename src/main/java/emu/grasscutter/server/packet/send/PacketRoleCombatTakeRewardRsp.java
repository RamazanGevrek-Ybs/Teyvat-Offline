package emu.grasscutter.server.packet.send;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.RetcodeOuterClass.Retcode;
import emu.grasscutter.net.proto.RoleCombatTakeRewardRspOuterClass.RoleCombatTakeRewardRsp;
import java.util.List;

public class PacketRoleCombatTakeRewardRsp extends BasePacket {

    public PacketRoleCombatTakeRewardRsp(List<Integer> acts, boolean taken) {
        super(PacketOpcodes.RoleCombatTakeRewardRsp);
        var rsp = RoleCombatTakeRewardRsp.newBuilder();
        if (taken) rsp.addAllActList(acts);
        else rsp.setRetcode(Retcode.RET_FAIL.getNumber());
        this.setData(rsp.build());
    }
}
