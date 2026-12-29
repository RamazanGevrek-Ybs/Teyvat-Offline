package emu.grasscutter.data.excels.theater;

import com.google.gson.annotations.SerializedName;
import emu.grasscutter.data.GameResource;
import emu.grasscutter.data.ResourceType;
import java.util.List;
import lombok.Getter;

/** One fight of the Imaginarium Theater. */
@Getter
@ResourceType(name = "RoleCombatLevelExcelConfigData.json")
public class RoleCombatLevelData extends GameResource {
    @SerializedName("Id")
    private int levelId;

    private int tag;
    private int monsterPreviewId;

    /** What the act is worth. */
    private int coin;

    /** What kind of fight it is: all enemies, a boss, a target to protect... */
    private int kind;

    /** Effects of the stage. */
    @SerializedName("IDMGODPJNMN")
    private List<Integer> effectIds = List.of();

    /** Extra targets, each worth more Fantastical Flowers. */
    @SerializedName("OCONLEMFJBI")
    private List<Integer> targetIds = List.of();

    @Override
    public int getId() {
        return levelId;
    }
}
