package emu.grasscutter.data.excels.gcg;

import emu.grasscutter.data.*;
import lombok.*;
import lombok.experimental.FieldDefaults;

/** Who out in the world plays cards, and which conversation leads to the game. */
@ResourceType(name = "GCGWorldLevelExcelConfigData.json")
@FieldDefaults(level = AccessLevel.PRIVATE)
@Getter
public class GcgWorldLevelData extends GameResource {
    int id;
    int levelId;
    int npcId;
    int talkId;

    /** The only kind is a main quest that has to be finished; most have none. */
    String unlockCond;

    int unlockParam;

    @Override
    public int getId() {
        return this.id;
    }
}
