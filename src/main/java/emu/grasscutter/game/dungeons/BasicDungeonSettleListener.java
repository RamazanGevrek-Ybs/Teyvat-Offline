package emu.grasscutter.game.dungeons;

import emu.grasscutter.game.dungeons.dungeon_results.BaseDungeonResult;
import emu.grasscutter.game.theater.TheaterManager;
import emu.grasscutter.server.packet.send.PacketDungeonSettleNotify;
import emu.grasscutter.utils.logging.SilentErrors;

public class BasicDungeonSettleListener implements DungeonSettleListener {

    @Override
    public void onDungeonSettle(
            DungeonManager dungeonManager, BaseDungeonResult.DungeonEndReason endReason) {
        var scene = dungeonManager.getScene();
        var dungeonData = dungeonManager.getDungeonData();
        var time = scene.getSceneTimeSeconds() - dungeonManager.getStartSceneTime();
        // TODO time taken and chests handling
        DungeonEndStats stats =
                new DungeonEndStats(scene.getKilledMonsterCount(), time, 0, endReason);

        BaseDungeonResult result =
                TheaterManager.isStage(scene.getId())
                                && endReason == BaseDungeonResult.DungeonEndReason.COMPLETED
                                && !scene.getPlayers().isEmpty()
                        ? scene.getPlayers()
                                .get(0)
                                .getTheaterManager()
                                .settleAct(dungeonData, stats)
                        : null;
        if (result == null) result = new BaseDungeonResult(dungeonData, stats);
        scene.broadcastPacket(new PacketDungeonSettleNotify(result));
        if (endReason == BaseDungeonResult.DungeonEndReason.COMPLETED) {
            try {
                WeeklyBossModelCleanup.sweepAfterSettle(scene);
            } catch (Throwable ignored) {
                SilentErrors.note(ignored);
            }
            try {
                DvalinSettleTransitionHelper.onDungeonSettleSuccess(scene);
            } catch (Throwable ignored) {
                SilentErrors.note(ignored);
            }
        }
    }
}
