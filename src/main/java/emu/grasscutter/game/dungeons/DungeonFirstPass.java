package emu.grasscutter.game.dungeons;

import emu.grasscutter.Grasscutter;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.common.ItemParamData;
import emu.grasscutter.game.inventory.GameItem;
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
        if (items.isEmpty() || !player.getPlayerProgress().claimDungeonFirstPass(dungeonId)) return;
        // An item this version does not know must not stop the settlement of the domain.
        var known =
                items.stream()
                        .filter(item -> GameData.getItemDataMap().containsKey(item.getId()))
                        .map(GameItem::new)
                        .toList();
        player.getInventory().addItems(known, ActionReason.DungeonFirstPass);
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
