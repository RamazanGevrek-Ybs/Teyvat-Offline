package emu.grasscutter.data.excels;

import emu.grasscutter.data.GameResource;
import emu.grasscutter.data.ResourceType;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.experimental.FieldDefaults;

/** A field of the Serenitea Pot and how many plants it holds. */
@ResourceType(name = "HomeWorldFarmFieldExcelConfigData.json")
@FieldDefaults(level = AccessLevel.PRIVATE)
@Getter
public class HomeWorldFarmFieldData extends GameResource {
    int fieldItemID;
    int fieldSlotNum;

    @Override
    public int getId() {
        return this.fieldItemID;
    }
}
