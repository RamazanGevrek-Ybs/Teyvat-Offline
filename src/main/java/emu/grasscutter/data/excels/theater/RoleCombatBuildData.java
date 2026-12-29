package emu.grasscutter.data.excels.theater;

import com.google.gson.annotations.SerializedName;
import emu.grasscutter.data.GameResource;
import emu.grasscutter.data.ResourceType;
import java.util.List;
import lombok.Getter;

/** A brilliant blessing that can be taken. */
@Getter
@ResourceType(name = "RoleCombatBuildExcelConfigData.json")
public class RoleCombatBuildData extends GameResource {
    @SerializedName("Id")
    private int buildId;

    private String abilityGroup = "";

    /** Values that switch its effects on the team, as "name:value,name:value". */
    @SerializedName("LDIDJFKKGOD")
    private String values = "";

    @Override
    public int getId() {
        return buildId;
    }

    /** It has no effect of its own but makes the first steps of all blessings stronger. */
    public boolean isEnhancement() {
        return this.values.isEmpty();
    }
}
