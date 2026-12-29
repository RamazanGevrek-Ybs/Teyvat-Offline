package emu.grasscutter.data.excels.theater;

import com.google.gson.annotations.SerializedName;
import emu.grasscutter.data.GameResource;
import emu.grasscutter.data.ResourceType;
import lombok.Getter;

/** What a number of stars gives once per season. */
@Getter
@ResourceType(name = "RoleCombatMedalRewardExcelConfigData.json")
public class RoleCombatMedalRewardData extends GameResource {
    private int rewardGroupId;

    @SerializedName("AMAHHLIFPLP")
    private int stars;

    private int rewardId;

    @Override
    public int getId() {
        return rewardGroupId * 100 + stars;
    }
}
