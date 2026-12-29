package emu.grasscutter.data.excels.theater;

import com.google.gson.annotations.SerializedName;
import emu.grasscutter.data.GameResource;
import emu.grasscutter.data.ResourceType;
import lombok.Getter;

/** What one and both Arcana challenges give the first time in any season. */
@Getter
@ResourceType(name = "RoleCombatOneoffTarotLevelRewardExcelConfigData.json")
public class RoleCombatOneoffArcanaRewardData extends GameResource {
    @SerializedName("JIPIEFOHOHK")
    private int count;

    private int rewardId;

    @Override
    public int getId() {
        return count;
    }
}
