package emu.grasscutter.game.expedition;

import emu.grasscutter.config.NaturalProfilePolicy;
import emu.grasscutter.game.inventory.GameItem;
import emu.grasscutter.utils.Utils;
import lombok.Getter;

public class ExpeditionRewardData {
    @Getter private int itemId;
    @Getter private int minCount;
    @Getter private int maxCount;

    /** Existing convenience multiplier for ordinary QA/default servers. */
    private static final int REWARD_MULTIPLIER = 3;

    public GameItem getReward() {
        int count = Utils.randomRange(minCount, maxCount);
        if (!NaturalProfilePolicy.enabled()) count = Math.multiplyExact(count, REWARD_MULTIPLIER);
        return new GameItem(itemId, count);
    }
}
