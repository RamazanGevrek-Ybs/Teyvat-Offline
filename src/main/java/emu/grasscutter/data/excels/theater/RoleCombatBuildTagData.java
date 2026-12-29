package emu.grasscutter.data.excels.theater;

import com.google.gson.annotations.SerializedName;
import emu.grasscutter.data.GameResource;
import emu.grasscutter.data.ResourceType;
import java.util.List;
import lombok.Getter;

/** One step of a brilliant blessing, as an event offers it: one of its blessings can be taken. */
@Getter
@ResourceType(name = "RoleCombatBuildTagExcelConfigData.json")
public class RoleCombatBuildTagData extends GameResource {
    @SerializedName("Id")
    private int tagId;

    /** Which blessing it is, and its step from 1 to 4. */
    @SerializedName("CDAAOKEDKDC")
    private int group;

    @SerializedName("JAINCFLPAOJ")
    private int step;

    @SerializedName("FHBHFKBGDJH")
    private List<Integer> buildIds = List.of();

    /** The last step depends on the way that was taken in the second one. */
    @SerializedName("OEIKNOCJNBG")
    private List<Integer> neededBuildIds = List.of();

    @SerializedName("EBNJHKPNEDC")
    private int cost;

    @Override
    public int getId() {
        return tagId;
    }
}
