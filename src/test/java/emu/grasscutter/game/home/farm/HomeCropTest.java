package emu.grasscutter.game.home.farm;

import static org.junit.jupiter.api.Assertions.*;

import emu.grasscutter.data.excels.HomeWorldPlantData;
import emu.grasscutter.game.home.HomeBlockItem;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.net.proto.HomeBlockArrangementInfoOuterClass.HomeBlockArrangementInfo;
import emu.grasscutter.net.proto.HomeBlockFieldDataOuterClass.HomeBlockFieldData;
import emu.grasscutter.net.proto.HomePlantFieldStatusOuterClass.HomePlantFieldStatus;
import emu.grasscutter.utils.JsonUtils;
import org.junit.jupiter.api.Test;

final class HomeCropTest {
    private static final String SWEET_FLOWER =
            "{seedID:130002,fieldID:372501,sproutTime:86400,time:252000,"
                    + "configHomeGather:[{homeGatherID:7002,weight:20},{},{}]}";

    @Test
    void aSeedSproutsAfterADayAndIsReadyAfterSeventyHours() {
        var plant = JsonUtils.decode(SWEET_FLOWER, HomeWorldPlantData.class);
        var crop = new HomeCrop(2001, 5, 0, 130002, 7002, 1000);
        assertEquals(
                HomePlantFieldStatus.HOME_PLANT_FIELD_STATUS_SEED, crop.statusAt(1000, plant));
        assertEquals(
                HomePlantFieldStatus.HOME_PLANT_FIELD_STATUS_SPROUT,
                crop.statusAt(1000 + 86400, plant));
        assertEquals(
                HomePlantFieldStatus.HOME_PLANT_FIELD_STATUS_GATHER,
                crop.statusAt(1000 + 252000, plant));
    }

    @Test
    void emptyHarvestEntriesAreNeverDrawn() {
        var plant = JsonUtils.decode(SWEET_FLOWER, HomeWorldPlantData.class);
        for (int i = 0; i < 20; i++) assertEquals(7002, HomeFarm.drawHarvest(plant));
    }

    @Test
    void theOffsetTurnsWithTheField() {
        var turned = HomeFarm.turned(0, 1, 2, 90);
        assertEquals(2, turned.getX(), 1e-4);
        assertEquals(1, turned.getY(), 1e-4);
        assertEquals(0, turned.getZ(), 1e-4);
    }

    @Test
    void theFieldsOfASavedLayoutAreFound() {
        var block = HomeBlockItem.of().blockId(1).build();
        assertTrue(block.getFields().isEmpty());
        block.update(
                HomeBlockArrangementInfo.newBuilder()
                        .setBlockId(1)
                        .addFieldList(
                                HomeBlockFieldData.newBuilder().setGuid(9).setFurnitureId(372501))
                        .build(),
                (Player) null);
        assertEquals(1, block.getFields().size());
        assertEquals(9, block.getFields().get(0).getGuid());
    }
}
