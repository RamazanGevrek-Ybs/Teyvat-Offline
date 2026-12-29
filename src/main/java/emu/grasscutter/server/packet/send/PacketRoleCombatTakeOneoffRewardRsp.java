package emu.grasscutter.server.packet.send;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.RetcodeOuterClass.Retcode;
import emu.grasscutter.net.proto.RoleCombatTakeOneoffRewardRspOuterClass.RoleCombatTakeOneoffRewardRsp;
import java.util.List;

public class PacketRoleCombatTakeOneoffRewardRsp extends BasePacket {

    public PacketRoleCombatTakeOneoffRewardRsp(List<Integer> acts, boolean taken) {
        super(PacketOpcodes.RoleCombatTakeOneoffRewardRsp);
        var rsp = RoleCombatTakeOneoffRewardRsp.newBuilder();
        if (taken) rsp.addAllActList(acts);
        else rsp.setRetcode(Retcode.RET_FAIL.getNumber());
        this.setData(rsp.build());
    }
}
