package emu.grasscutter.data.excels.gcg;

import emu.grasscutter.data.*;
import lombok.*;
import lombok.experimental.FieldDefaults;

/** Which game belongs to which quest step. */
@ResourceType(name = "GCGQuestLevelExcelConfigData.json")
@FieldDefaults(level = AccessLevel.PRIVATE)
@Getter
public class GcgQuestLevelData extends GameResource {
    int questId;
    int levelId;

    @Override
    public int getId() {
        return this.questId;
    }
}
