package emu.grasscutter.server.packet.send;

import emu.grasscutter.game.theater.TheaterRun;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.RetcodeOuterClass.Retcode;
import emu.grasscutter.net.proto.RoleCombatDataOuterClass.RoleCombatLevel;
import emu.grasscutter.net.proto.RoleCombatSurrenderRspOuterClass.RoleCombatSurrenderRsp;

public class PacketRoleCombatSurrenderRsp extends BasePacket {

    /** @param run the run that was given up; null when there was none */
    public PacketRoleCombatSurrenderRsp(TheaterRun run) {
        super(PacketOpcodes.RoleCombatSurrenderRsp);
        var rsp = RoleCombatSurrenderRsp.newBuilder();
        if (run == null) {
            rsp.setRetcode(Retcode.RET_FAIL.getNumber());
        } else {
            rsp.setDifficultyId(run.getDifficultyId()).setWonRoundCount(run.getWonLevels().size());
            run.getWonLevels()
                    .forEach(id ->
                            rsp.addLevelList(
                                    RoleCombatLevel.newBuilder().setLevelId(id).setIsFinish(true)));
        }
        this.setData(rsp.build());
    }
}
