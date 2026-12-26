package emu.grasscutter.data.excels;

import com.google.gson.annotations.SerializedName;
import emu.grasscutter.data.*;
import lombok.Getter;

/** A request of a resident. */
@ResourceType(name = "ReputationRequestExcelConfigData.json")
@Getter
public class ReputationRequestData extends GameResource {
    @SerializedName(
            value = "requestId",
            alternate = {"RequestId"})
    private int requestId;

    @SerializedName(
            value = "groupId",
            alternate = {"GroupId"})
    private int groupId;

    /** The first step of the quest. */
    @SerializedName(
            value = "questId",
            alternate = {"QuestId"})
    private int questId;

    private int rewardId;

    @Override
    public int getId() {
        return requestId;
    }
}
