package emu.grasscutter.data.excels.gcg;

import emu.grasscutter.data.GameResource;
import emu.grasscutter.data.ResourceType;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.experimental.FieldDefaults;

/** The fixed decks of the card game, mostly those of the opponents. */
@ResourceType(name = "GCGDeckExcelConfigData.json")
@FieldDefaults(level = AccessLevel.PRIVATE)
@Getter
public class GcgDeckData extends GameResource {
    int id;
    List<Integer> characterList;
    List<Integer> cardList;

    @Override
    public int getId() {
        return this.id;
    }
}
