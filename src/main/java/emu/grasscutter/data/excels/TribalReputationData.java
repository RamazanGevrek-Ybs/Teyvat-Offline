package emu.grasscutter.data.excels;

import com.google.gson.annotations.SerializedName;
import emu.grasscutter.data.*;
import lombok.Getter;

/** A tribe of Natlan with a reputation. The resource pack calls the tribe's number "level". */
@ResourceType(name = "TribalReputationExcelConfigData.json")
@Getter
public class TribalReputationData extends GameResource {
    @SerializedName(
            value = "tribeId",
            alternate = {"level"})
    private int tribeId;

    private int cityId;
    /** The item that stands for reputation points; rewards give them as this item. */
    private int virtualItemId;

    @Override
    public int getId() {
        return tribeId;
    }
}
