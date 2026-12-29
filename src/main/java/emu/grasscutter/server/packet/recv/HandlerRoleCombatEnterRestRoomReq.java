package emu.grasscutter.server.packet.recv;

import emu.grasscutter.game.dungeons.DomainDungeonHelper;
import emu.grasscutter.game.theater.TheaterManager;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.server.game.GameSession;

/**
 * The door in the library of the Knights of Favonius: leads into the room of the Imaginarium
 * Theater. The request is empty, so point and dungeon are the ones of the door.
 */
@Opcodes(PacketOpcodes.RoleCombatEnterRestRoomReq)
public class HandlerRoleCombatEnterRestRoomReq extends PacketHandler {
    private static final int LIBRARY_DOOR = 2;
    private static final int REST_ROOM_DUNGEON = 156;

    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        var player = session.getPlayer();
        // The result page of an act leads back here as well.
        if (TheaterManager.isStage(player.getSceneId())
                || DomainDungeonHelper.canEnterDungeonFromOpenWorld(
                        player, LIBRARY_DOOR, REST_ROOM_DUNGEON)) {
            session.getServer()
                    .getDungeonSystem()
                    .enterDungeon(player, LIBRARY_DOOR, REST_ROOM_DUNGEON, true);
        }
    }
}
