package emu.grasscutter.data.excels;

import com.google.gson.annotations.SerializedName;
import emu.grasscutter.data.*;
import lombok.Getter;

/** A quest line a tribe rewards with reputation points. */
@ResourceType(name = "TribalReputationQuestExcelConfigData.json")
@Getter
public class TribalReputationQuestData extends GameResource {
    private int parentQuestId;

    @SerializedName(
            value = "tribeId",
            alternate = {"level"})
    private int tribeId;

    private int rewardId;

    @Override
    public int getId() {
        return parentQuestId;
    }
}
