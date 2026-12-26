package emu.grasscutter.data.excels;

import emu.grasscutter.data.GameResource;
import emu.grasscutter.data.ResourceType;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.experimental.FieldDefaults;

/** A seed, the field it grows in, how long it takes and what can be picked from it. */
@ResourceType(name = "HomeWorldPlantExcelConfigData.json")
@FieldDefaults(level = AccessLevel.PRIVATE)
@Getter
public class HomeWorldPlantData extends GameResource {
    int seedID;
    int fieldID;
    int sproutGadgetID;
    int sproutTime;
    int time;
    List<Harvest> configHomeGather;

    @Override
    public int getId() {
        return this.seedID;
    }

    public List<Harvest> getHarvests() {
        return configHomeGather == null
                ? List.of()
                : configHomeGather.stream().filter(h -> h.homeGatherID > 0).toList();
    }

    @FieldDefaults(level = AccessLevel.PRIVATE)
    @Getter
    public static class Harvest {
        int homeGatherID;
        int weight;
        int bundleID;
    }
}
