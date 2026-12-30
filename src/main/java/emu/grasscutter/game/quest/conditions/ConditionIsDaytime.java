package emu.grasscutter.game.quest.conditions;

import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.quest.QuestValueCond;
import emu.grasscutter.game.quest.enums.QuestCond;

@QuestValueCond(QuestCond.QUEST_COND_IS_DAYTIME)
public class ConditionIsDaytime extends BaseCondition {
    /** Shared existing 6..18 inclusive hour policy; the authored boundary remains unverified. */
    public static boolean isDaytimeHour(long absoluteHour) {
        long hour = Math.floorMod(absoluteHour, 24);
        return hour >= 6 && hour <= 18;
    }


    @Override
    public boolean execute(
            Player owner,
            QuestData questData,
            QuestData.QuestAcceptCondition condition,
            String paramStr,
            int... params) {
        var expected = condition == null ? null : condition.getParam();
        var world = owner == null ? null : owner.getWorld();
        if (world == null || expected == null || expected.length == 0
                || (expected[0] != 0 && expected[0] != 1)) return false;
        return isDaytimeHour(world.getGameTimeHours()) == (expected[0] == 1);
    }
}
