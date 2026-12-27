package emu.grasscutter.data.excels.gcg;

import emu.grasscutter.data.GameResource;
import emu.grasscutter.data.ResourceType;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.experimental.FieldDefaults;

/** The character cards of the card game. */
@ResourceType(name = "GCGCharExcelConfigData.json")
@FieldDefaults(level = AccessLevel.PRIVATE)
@Getter
public class GcgCharData extends GameResource {
    int id;
    int hp;
    int maxEnergy;
    List<Integer> skillList;
    /** Element, weapon and origin, by their names. */
    List<String> tagList;

    @Override
    public int getId() {
        return this.id;
    }
}
