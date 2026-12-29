package emu.grasscutter.data.excels.theater;

import com.google.gson.annotations.SerializedName;
import emu.grasscutter.data.*;
import java.util.List;
import lombok.Getter;

/** One effect of a mystery. */
@Getter
@ResourceType(name = "RoleCombatChanceEffectExcelConfigData.json")
public class RoleCombatChanceEffectData extends GameResource {
    private int effectId;
    private String effectType = "";

    @SerializedName("GLDNHKGDNNN")
    private String timing = "";

    @SerializedName("KCIMHGLOMEJ")
    private List<String> params = List.of();

    @Override
    public int getId() {
        return effectId;
    }

    /** What the effect is bound to, such as the effect that has marked a character. */
    @SerializedName("MGFCPOHIHDA")
    private List<String> conditions = List.of();

    /** Whether it only counts when the marked character fights. */
    public boolean needsMarked() {
        return !this.conditions.isEmpty() && this.conditions.get(0).startsWith("110");
    }

    public boolean isLasting() {
        return this.timing.endsWith("_LASTING");
    }

    /** A number of the effect; 0 when it has none at this place. */
    public int param(int index) {
        if (index >= this.params.size()) return 0;
        try {
            return Integer.parseInt(this.params.get(index));
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
