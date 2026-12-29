package emu.grasscutter.data.excels.theater;

import com.google.gson.annotations.SerializedName;
import emu.grasscutter.data.*;
import java.util.List;
import lombok.Getter;

/** A mystery that can be drawn between two acts. */
@Getter
@ResourceType(name = "RoleCombatChanceExcelConfigData.json")
public class RoleCombatChanceData extends GameResource {
    @SerializedName("Id")
    private int chanceId;

    private int tag;
    private List<Integer> effectList = List.of();

    @Override
    public int getId() {
        return chanceId;
    }
}
