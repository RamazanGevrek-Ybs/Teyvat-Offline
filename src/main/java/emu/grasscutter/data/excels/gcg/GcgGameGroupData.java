package emu.grasscutter.data.excels.gcg;

import emu.grasscutter.data.*;
import java.util.List;
import lombok.*;
import lombok.experimental.FieldDefaults;

/** Games that are played one after the other, like the lessons at the start. */
@ResourceType(name = "GCGGameGroupExcelConfigData.json")
@FieldDefaults(level = AccessLevel.PRIVATE)
@Getter
public class GcgGameGroupData extends GameResource {
    int id;
    List<Integer> levelList;

    @Override
    public int getId() {
        return this.id;
    }
}
