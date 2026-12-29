package emu.grasscutter.server.packet.send;

import emu.grasscutter.game.player.ProfilePictureHelper;
import emu.grasscutter.game.theater.TheaterSupport;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.RoleCombatGuestRecordRspOuterClass.RoleCombatGuestRecordRsp;
import java.util.List;

public class PacketRoleCombatGuestRecordRsp extends BasePacket {
    public PacketRoleCombatGuestRecordRsp(List<TheaterSupport> supports) {
        super(PacketOpcodes.RoleCombatGuestRecordRsp);
        var rsp = RoleCombatGuestRecordRsp.newBuilder();
        for (var support : supports)
            rsp.addRecordList(
                    RoleCombatGuestRecordRsp.Record.newBuilder()
                            .setUid(support.getUid())
                            .setNickname(support.getNickname())
                            .setProfilePicture(ProfilePictureHelper.toProto(support.getHeadImage()))
                            .setAvatarId(support.getAvatarId())
                            .setCostumeId(support.getCostume())
                            .setRound(support.getAct())
                            .setDifficultyId(support.getDifficultyId())
                            .setStarCount(support.getStars())
                            .setTime(support.getTime()));
        this.setData(rsp);
    }
}
