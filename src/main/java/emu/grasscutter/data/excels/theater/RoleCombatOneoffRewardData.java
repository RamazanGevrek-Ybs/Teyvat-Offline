package emu.grasscutter.data.excels.theater;

import com.google.gson.annotations.SerializedName;
import emu.grasscutter.data.GameResource;
import emu.grasscutter.data.ResourceType;
import lombok.Getter;

/** What an act gives the first time it is won in any season. */
@Getter
@ResourceType(name = "RoleCombatOneoffRewardExcelConfigData.json")
public class RoleCombatOneoffRewardData extends GameResource {
    @SerializedName("roomIndex")
    private int act;

    @SerializedName("KKFGICHDKHA")
    private int rewardId;

    @Override
    public int getId() {
        return act;
    }
}
