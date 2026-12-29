package emu.grasscutter.game.theater;

import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.theater.RoleCombatScheduleData;
import emu.grasscutter.game.inventory.GameItem;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.ActionReason;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;
import java.util.function.IntUnaryOperator;

/** Hands out the rewards for acts and stars. */
final class TheaterRewards {
    private TheaterRewards() {}

    static boolean takeActs(Player player, TheaterRecord record, List<Integer> acts) {
        int group = schedule(record).getRewardGroupId();
        return take(
                player,
                acts,
                record::canTakeAct,
                act ->
                        GameData.getRoleCombatRewardDataMap().values().stream()
                                .filter(
                                        r ->
                                                r.getRewardGroupId() == group
                                                        && r.getAct() == act
                                                        && r.getArcanaLevel() == 0)
                                .mapToInt(r -> r.getRewardId())
                                .findFirst()
                                .orElse(0),
                record.getTakenActs(),
                ActionReason.RoleCombatReward);
    }

    static boolean takeFirstActs(Player player, TheaterRecord record, List<Integer> acts) {
        return take(
                player,
                acts,
                record::canTakeFirstAct,
                act -> {
                    var reward = GameData.getRoleCombatOneoffRewardDataMap().get(act);
                    return reward == null ? 0 : reward.getRewardId();
                },
                record.getTakenFirstActs(),
                ActionReason.RoleCombatOneoffReward);
    }

    /** The rewards for one and for both Arcana challenges in a run with all acts. */
    static boolean takeArcanas(Player player, TheaterRecord record, List<Integer> counts) {
        if (counts.isEmpty()) return false;
        int group = schedule(record).getRewardGroupId();
        return take(
                player,
                counts,
                record::canTakeArcana,
                count ->
                        GameData.getRoleCombatRewardDataMap().values().stream()
                                .filter(
                                        r ->
                                                r.getRewardGroupId() == group
                                                        && r.getArcanaLevel() == count)
                                .mapToInt(r -> r.getRewardId())
                                .findFirst()
                                .orElse(0),
                record.getTakenArcanas(),
                ActionReason.RoleCombatReward);
    }

    static boolean takeFirstArcanas(Player player, TheaterRecord record, List<Integer> counts) {
        return take(
                player,
                counts,
                record::canTakeFirstArcana,
                count -> {
                    var reward = GameData.getRoleCombatOneoffArcanaRewardDataMap().get(count);
                    return reward == null ? 0 : reward.getRewardId();
                },
                record.getTakenFirstArcanas(),
                ActionReason.RoleCombatOneoffReward);
    }

    static boolean takeStars(Player player, TheaterRecord record, List<Integer> stars) {
        int group = schedule(record).getStarRewardGroupId();
        return take(
                player,
                stars,
                record::canTakeStars,
                count ->
                        GameData.getRoleCombatMedalRewardDataMap().values().stream()
                                .filter(
                                        r ->
                                                r.getRewardGroupId() == group
                                                        && r.getStars() == count)
                                .mapToInt(r -> r.getRewardId())
                                .findFirst()
                                .orElse(0),
                record.getTakenStars(),
                ActionReason.RoleCombatMedalReward);
    }

    private static RoleCombatScheduleData schedule(TheaterRecord record) {
        return GameData.getRoleCombatScheduleDataMap().get(record.getScheduleId());
    }

    /** All or nothing: one entry that is not open or was taken before stops the whole request. */
    private static boolean take(
            Player player,
            List<Integer> wanted,
            IntPredicate open,
            IntUnaryOperator rewardOf,
            List<Integer> taken,
            ActionReason reason) {
        var ids = wanted.stream().distinct().toList();
        if (ids.isEmpty() || !ids.stream().allMatch(open::test)) return false;
        var items = new ArrayList<GameItem>();
        for (int id : ids) {
            var reward = GameData.getRewardDataMap().get(rewardOf.applyAsInt(id));
            if (reward == null) return false;
            for (var item : reward.getAllRewardItems())
                items.add(new GameItem(item.getId(), item.getCount()));
        }
        if (!player.getInventory().addItems(items, reason).allAccepted()) return false;
        taken.addAll(ids);
        player.save();
        return true;
    }
}
