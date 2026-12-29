package emu.grasscutter.data.excels.theater;

import com.google.gson.annotations.SerializedName;
import emu.grasscutter.data.GameResource;
import emu.grasscutter.data.ResourceType;
import java.util.List;
import lombok.Getter;

/** One season of the Imaginarium Theater: its difficulties and its line-up of characters. */
@Getter
@ResourceType(name = "RoleCombatScheduleExcelConfigData.json")
public class RoleCombatScheduleData extends GameResource {
    private int scheduleId;
    private int avatarConfigId;
    private int rewardGroupId;

    /** The rewards for stars; the seasons before June 2025 have none. */
    @SerializedName("MJPINCCIDPD")
    private int starRewardGroupId;

    /** How often a player's characters can help friends in the season. */
    @SerializedName("OIPGHDKLBGO")
    private int supportLimit;

    private List<Integer> difficultyIdList = List.of();
    private String beginTimeStr;

    @Override
    public int getId() {
        return scheduleId;
    }
}
