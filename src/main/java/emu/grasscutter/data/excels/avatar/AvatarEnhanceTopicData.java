package emu.grasscutter.data.excels.avatar;

import com.google.gson.annotations.SerializedName;
import emu.grasscutter.data.*;
import lombok.Getter;

/** A character quest of "Witch's Homework" or "Witch's Revelation". */
@Getter
@ResourceType(name = "AvatarEnhanceTopicExcelConfigData.json")
public class AvatarEnhanceTopicData extends GameResource {
    private int avatarId;

    /** The step that opens the character's quest. */
    private int questId;

    @SerializedName(
            value = "needAvatarLevel",
            alternate = {"HDEHELDCFAB"})
    private int needAvatarLevel;

    /** The feature the quest belongs to, see {@link AvatarEnhanceOverallData}. */
    @SerializedName(
            value = "enhanceType",
            alternate = {"CMLJMLJBBKI"})
    private String enhanceType;

    @Override
    public int getId() {
        return this.avatarId;
    }
}
