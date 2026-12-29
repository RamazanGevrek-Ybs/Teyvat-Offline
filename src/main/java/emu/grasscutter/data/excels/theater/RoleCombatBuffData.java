package emu.grasscutter.data.excels.theater;

import com.google.gson.annotations.SerializedName;
import emu.grasscutter.data.*;
import lombok.Getter;

/** A blessing that can be drawn between two acts. */
@Getter
@ResourceType(name = "RoleCombatBuffExcelConfigData.json")
public class RoleCombatBuffData extends GameResource {
    @SerializedName("Id")
    private int buffId;

    private int tag;
    private String abilityGroup;

    @Override
    public int getId() {
        return buffId;
    }
}
