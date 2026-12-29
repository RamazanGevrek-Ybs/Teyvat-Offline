package emu.grasscutter.server.packet.recv;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.RoleCombatSelectAvatarReqOuterClass.*;
import emu.grasscutter.server.game.GameSession;

/** The troupe is chosen, the run begins. */
@Opcodes(PacketOpcodes.RoleCombatSelectAvatarReq)
public class HandlerRoleCombatSelectAvatarReq extends PacketHandler {

    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        var req = RoleCombatSelectAvatarReq.parseFrom(payload);
        var ids =
                req.getPickListList().stream()
                        .map(RoleCombatAvatarPick::getAvatarId)
                        .filter(id -> id != 0)
                        .toList();
        var trials =
                req.getPickListList().stream()
                        .map(RoleCombatAvatarPick::getTrialConfigId)
                        .filter(id -> id != 0)
                        .toList();
        var guests =
                req.getPickListList().stream()
                        .map(RoleCombatAvatarPick::getRentAvatarId)
                        .filter(id -> id != 0)
                        .toList();
        session.getPlayer().getTheaterManager().start(req.getDifficultyId(), ids, trials, guests);
    }
}
