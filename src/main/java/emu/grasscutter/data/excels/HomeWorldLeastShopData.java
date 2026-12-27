package emu.grasscutter.data.excels;

import emu.grasscutter.data.GameResource;
import emu.grasscutter.data.ResourceType;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.experimental.FieldDefaults;

/** How many goods of a pool the travelling salesman of the Serenitea Pot offers per trust rank. */
@ResourceType(name = "HomeWorldLeastShopExcelConfigData.json")
@FieldDefaults(level = AccessLevel.PRIVATE)
@Getter
public class HomeWorldLeastShopData extends GameResource {
    int level;
    int poolID;
    int count;

    @Override
    public int getId() {
        return this.level * 100 + this.poolID;
    }
}
