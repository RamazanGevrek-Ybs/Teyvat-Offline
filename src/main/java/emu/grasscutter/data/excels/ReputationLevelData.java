package emu.grasscutter.data.excels;

import emu.grasscutter.data.*;
import lombok.Getter;

@ResourceType(name = "ReputationLevelExcelConfigData.json")
@Getter
public class ReputationLevelData extends GameResource {
    private int cityId;
    private int level;
    /** Points from this level to the next; 0 on the last level. */
    private int nextLevelExp;

    private int rewardId;
    /** The requests offered on this level, and how many of them each week. */
    private int requestGroupId;

    private int requestNum;
    /** How many requests a player may accept each week, all cities together. */
    private int requestAcceptNum;

    @Override
    public int getId() {
        return (cityId << 8) + level;
    }
}
