package emu.grasscutter.server.packet.recv;

import emu.grasscutter.game.theater.TheaterManager;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.send.PacketRoleCombatOpenPageRsp;

/** The entrance page of the Imaginarium Theater. */
@Opcodes(PacketOpcodes.RoleCombatOpenPageReq)
public class HandlerRoleCombatOpenPageReq extends PacketHandler {

    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        var player = session.getPlayer();
        var season = TheaterManager.season();
        boolean firstTime =
                season != null && player.getTheaterSeasonSeen() != season.scheduleId();
        if (firstTime) player.setTheaterSeasonSeen(season.scheduleId());
        var theater = player.getTheaterManager();
        session.send(new PacketRoleCombatOpenPageRsp(theater.detail(firstTime), theater.data()));
    }
}
