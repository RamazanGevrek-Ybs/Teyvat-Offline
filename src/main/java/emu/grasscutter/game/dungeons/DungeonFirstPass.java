package emu.grasscutter.game.dungeons;

import emu.grasscutter.Grasscutter;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.common.ItemParamData;
import emu.grasscutter.game.inventory.GameItem;
import emu.grasscutter.game.inventory.InventoryAddPolicy;
import emu.grasscutter.game.inventory.InventoryGrantBuilder;
import java.util.ArrayList;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.ActionReason;
import java.util.Arrays;
import java.util.List;

/** What a one-time domain, such as Eagle's Gate, gives for its first completion. */
public final class DungeonFirstPass {
    private DungeonFirstPass() {}

    /** The items with the amounts of the game data; empty for a domain without such a reward. */
    static List<ItemParamData> rewards(int dungeonId) {
        var dungeon = GameData.getDungeonDataMap().get(dungeonId);
        if (dungeon == null || dungeon.getFirstPassRewardPreviewID() <= 0) return List.of();
        var preview =
                GameData.getRewardPreviewDataMap().get(dungeon.getFirstPassRewardPreviewID());
        if (preview == null || preview.getPreviewItems() == null) return List.of();

        return Arrays.stream(preview.getPreviewItems())
                .filter(item -> item.getId() > 0 && item.getCount() > 0)
                .toList();
    }

    /** Gives the reward of a completed domain, once per player. */
    public static void grant(Player player, int dungeonId) {
        var items = rewards(dungeonId);
        if (items.isEmpty()) return;
        var rewards = new ArrayList<GameItem>();
        try {
            for (var item : items) {
                rewards.addAll(
                        InventoryGrantBuilder.create(
                                GameData.getItemDataMap().get(item.getId()), item.getCount(), 1));
            }
        } catch (IllegalArgumentException invalidReward) {
            // Do not consume a first-pass entitlement when its full metadata is unavailable.
            return;
        }
        var receipt =
                player.getInventory().addItems(
                        rewards,
                        ActionReason.DungeonFirstPass,
                        InventoryAddPolicy.ALL_OR_NOTHING,
                        () -> player.getPlayerProgress().claimDungeonFirstPass(dungeonId),
                        () -> {});
        // Admission rejects before the claim callback; an ambiguous failure after that
        // callback remains claimed, just as other receipted grants do.
        if (!receipt.allAccepted()) return;
        Grasscutter.getLogger()
                .debug("First completion of domain {} rewarded uid={}", dungeonId, player.getUid());
    }

    /** Domains completed before the server knew these rewards. */
    public static void grantMissed(Player player) {
        for (int dungeonId : List.copyOf(player.getPlayerProgress().getCompletedDungeons())) {
            grant(player, dungeonId);
        }
    }
}
