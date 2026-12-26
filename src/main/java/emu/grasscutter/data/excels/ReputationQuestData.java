package emu.grasscutter.data.excels;

import com.google.gson.annotations.SerializedName;
import emu.grasscutter.data.*;
import lombok.Getter;

/** A quest line the city rewards with reputation points. */
@ResourceType(name = "ReputationQuestExcelConfigData.json")
@Getter
public class ReputationQuestData extends GameResource {
    @SerializedName(
            value = "parentQuestId",
            alternate = {"ParentQuestId"})
    private int parentQuestId;

    private int cityId;
    private int rewardId;

    @Override
    public int getId() {
        return parentQuestId;
    }
}
