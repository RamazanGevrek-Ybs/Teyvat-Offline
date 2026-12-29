package emu.grasscutter.data.excels.theater;

import com.google.gson.annotations.SerializedName;
import emu.grasscutter.data.GameResource;
import emu.grasscutter.data.ResourceType;
import java.util.List;
import lombok.Getter;

/** An extra target of a fight. */
@Getter
@ResourceType(name = "RoleCombatExtraLevelTargetExcelConfigData.json")
public class RoleCombatExtraLevelTargetData extends GameResource {
    private int id;
    private String type;
    private List<String> descParamList = List.of();

    /** Whether this target gives the star of the act. */
    @SerializedName("BJCNLILNPAP")
    private boolean star;
}
