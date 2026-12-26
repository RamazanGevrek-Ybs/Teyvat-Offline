package emu.grasscutter.data.excels.avatar;

import com.google.gson.annotations.SerializedName;
import emu.grasscutter.data.*;
import lombok.Getter;

/** The features "Witch's Homework" and "Witch's Revelation" and the quest step that opens each. */
@Getter
@ResourceType(name = "AvatarEnhanceOverallExcelConfigData.json")
public class AvatarEnhanceOverallData extends GameResource {
    private int guideQuestId;

    @SerializedName(
            value = "enhanceType",
            alternate = {"CMLJMLJBBKI"})
    private String enhanceType;

    @Override
    public int getId() {
        return this.guideQuestId;
    }
}
