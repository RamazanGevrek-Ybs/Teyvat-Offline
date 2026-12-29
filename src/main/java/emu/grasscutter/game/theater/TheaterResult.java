package emu.grasscutter.game.theater;

import emu.grasscutter.data.excels.dungeon.DungeonData;
import emu.grasscutter.game.dungeons.DungeonEndStats;
import emu.grasscutter.game.dungeons.dungeon_results.BaseDungeonResult;
import emu.grasscutter.net.proto.DungeonSettleNotifyOuterClass.DungeonSettleNotify;
import emu.grasscutter.net.proto.RoleCombatSettleInfo._RoleCombatSettleInfo;

/** The result page of an act. */
public final class TheaterResult extends BaseDungeonResult {
    private final _RoleCombatSettleInfo info;

    public TheaterResult(DungeonData dungeon, DungeonEndStats stats, _RoleCombatSettleInfo info) {
        super(dungeon, stats);
        this.info = info;
    }

    @Override
    protected void onProto(DungeonSettleNotify.Builder builder) {
        builder.setUseTime(this.info.getUseTime()).setRoleCombatSettleInfo(this.info);
    }
}
