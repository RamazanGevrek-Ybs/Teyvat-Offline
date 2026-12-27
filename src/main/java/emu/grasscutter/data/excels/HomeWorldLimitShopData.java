package emu.grasscutter.data.excels;

import emu.grasscutter.data.GameResource;
import emu.grasscutter.data.ResourceType;
import emu.grasscutter.data.common.ItemParamData;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.experimental.FieldDefaults;

/** Goods of the travelling salesman of the Serenitea Pot. */
@ResourceType(name = "HomeWorldLimitShopExcelConfigData.json")
@FieldDefaults(level = AccessLevel.PRIVATE)
@Getter
public class HomeWorldLimitShopData extends GameResource {
    int goodsId;
    int itemID;
    int poolID;
    int weight;
    int buyLimit;
    List<ItemParamData> costItems;
    List<Condition> cond;

    @Override
    public int getId() {
        return this.goodsId;
    }

    public List<ItemParamData> getCosts() {
        return costItems == null
                ? List.of()
                : costItems.stream().filter(cost -> cost.getId() > 0).toList();
    }

    /** The quests (sub ids) that have to be finished for this offer. */
    public List<Integer> getNeededQuests() {
        if (cond == null) return List.of();
        return cond.stream()
                .filter(c -> "HOMEWORLD_LIMIT_SHOP_COND_TYPE_QUEST_FINISH".equals(c.condition))
                .flatMap(c -> c.conditionParam.stream())
                .filter(quest -> quest > 0)
                .toList();
    }

    @FieldDefaults(level = AccessLevel.PRIVATE)
    private static class Condition {
        String condition;
        List<Integer> conditionParam = List.of();
    }
}
