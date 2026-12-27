package emu.grasscutter.game.home;

import static org.junit.jupiter.api.Assertions.*;

import emu.grasscutter.data.excels.HomeWorldLeastShopData;
import emu.grasscutter.data.excels.HomeWorldLimitShopData;
import emu.grasscutter.utils.JsonUtils;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

final class HomeLimitedShopTest {
    private static ZonedDateTime at(int day, int hour) {
        // December 2026: the 21st is a Monday.
        return ZonedDateTime.of(2026, 12, day, hour, 0, 0, 0, ZoneOffset.UTC);
    }

    private static void assertWeek(int day, int hour, int openDay) {
        assertArrayEquals(
                new long[] {at(openDay, 4).toEpochSecond(), at(openDay + 7, 4).toEpochSecond()},
                HomeLimitedShop.times(at(day, hour)));
    }

    @Test
    void theShopIsOpenAllWeekAndChangesOnMondayAtFour() {
        assertWeek(23, 12, 21); // Wednesday
        assertWeek(27, 23, 21); // Sunday
        assertWeek(21, 3, 14);
        assertWeek(21, 4, 21);
    }

    private static final List<HomeWorldLimitShopData> GOODS =
            IntStream.rangeClosed(1, 20)
                    .mapToObj(id ->
                            JsonUtils.decode(
                                    "{goodsId:%d,itemID:%d,poolID:1,weight:1,buyLimit:1,cond:[%s],costItems:[{id:204,count:100},{},{}]}"
                                            .formatted(
                                                    id,
                                                    1000 + id,
                                                    id > 10
                                                            ? "{condition:HOMEWORLD_LIMIT_SHOP_COND_TYPE_QUEST_FINISH,conditionParam:[201310]}"
                                                            : "{}"),
                                    HomeWorldLimitShopData.class))
                    .toList();
    private static final List<HomeWorldLeastShopData> COUNTS =
            List.of(
                    JsonUtils.decode("{level:1,poolID:1,count:2}", HomeWorldLeastShopData.class),
                    JsonUtils.decode("{level:2,poolID:1,count:3}", HomeWorldLeastShopData.class));

    private static List<Integer> draw(int level, long seed, boolean questDone) {
        return HomeLimitedShop.draw(GOODS, COUNTS, level, seed, quest -> questDone).stream()
                .map(HomeWorldLimitShopData::getGoodsId)
                .toList();
    }

    @Test
    void theGoodsStayTheSameWithinAWeekAndGrowWithTheTrustRank() {
        var low = draw(1, 77, true);
        assertEquals(2, low.size());
        assertEquals(low, draw(1, 77, true));
        assertEquals(low, draw(2, 77, true).subList(0, 2));
        assertEquals(3, draw(99, 77, true).size());
        assertTrue(IntStream.range(0, 20).anyMatch(week -> !draw(1, week, true).equals(low)));
    }

    @Test
    void goodsOfAnUnfinishedQuestAreNotOffered() {
        for (int week = 0; week < 50; week++)
            assertTrue(draw(2, week, false).stream().allMatch(id -> id <= 10));
        assertEquals(1, GOODS.getFirst().getCosts().size());
    }

    @Test
    void theSalesmanHasHisOwnPlace() {
        var realm =
                JsonUtils.decode(
                        "{djinPos:{x:1,y:2,z:3},homeBlockLists:[{blockId:1},{blockId:2,weekendDjinnInfoList:[{pos:{x:563,y:444,z:279},rot:{y:-50}}]}]}",
                        emu.grasscutter.data.binout.HomeworldDefaultSaveData.class);
        assertEquals(563, realm.getSalesmanPlace().getPos().getX());
        assertEquals(-50, realm.getSalesmanPlace().getRot().getY());
    }
}
