package emu.grasscutter.data.excels.theater;

import com.google.gson.annotations.SerializedName;
import emu.grasscutter.data.GameResource;
import emu.grasscutter.data.ResourceType;
import lombok.Getter;

/** What an act gives once per season. */
@Getter
@ResourceType(name = "RoleCombatRewardExcelConfigData.json")
public class RoleCombatRewardData extends GameResource {
    private int rewardGroupId;

    @SerializedName("roomIndex")
    private int act;

    @SerializedName("KKFGICHDKHA")
    private int rewardId;

    /** Not 0: only for a finished Arcana challenge of this level. */
    @SerializedName("HJPDKOAKKFP")
    private int arcanaLevel;

    @Override
    public int getId() {
        return (rewardGroupId * 100 + act) * 10 + arcanaLevel;
    }
}
