package emu.grasscutter.data.excels.theater;

import com.google.gson.annotations.SerializedName;
import emu.grasscutter.data.GameResource;
import emu.grasscutter.data.ResourceType;
import java.util.List;
import lombok.Getter;

/** The fights one act can have: groups of level tags with a weight, and the enemy level. */
@Getter
@ResourceType(name = "RoleCombatFightRuleExcelConfigData.json")
public class RoleCombatFightRuleData extends GameResource {
    private int ruleId;
    private int poolId;
    private int roomIndex;
    private int monsterLevel;

    @SerializedName("AEBFNBKHBGI")
    private List<TagGroup> tagGroups = List.of();

    @Override
    public int getId() {
        return ruleId;
    }

    @Getter
    public static class TagGroup {
        private int weight;
        private List<Integer> tagList = List.of();
    }
}
