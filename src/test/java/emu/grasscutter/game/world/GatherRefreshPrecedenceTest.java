package emu.grasscutter.game.world;

import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.GatherData;
import emu.grasscutter.game.entity.EntityGadget;
import emu.grasscutter.utils.JsonUtils;
import java.util.*;
import org.junit.jupiter.api.*;

final class GatherRefreshPrecedenceTest {
    private static final int GADGET=990501, ITEM=990502, P1=990503, P2=990504;
    private final Map<Integer,GatherData> old=new HashMap<>();
    private int first,second;
    @BeforeEach void setup(){
        var map=GameData.getGatherDataMap();
        old.putAll(map);map.clear();
        map.put(P1,row(P1,0,0,0));map.put(P2,row(P2,0,0,0));
        var order=map.keySet().iterator();first=order.nextInt();second=order.nextInt();
    }
    @AfterEach void cleanup(){var map=GameData.getGatherDataMap();map.clear();map.putAll(old);}
    private static GatherData row(int point,int gadget,int item,int refresh) {
        return JsonUtils.decode("{pointType:"+point+",gadgetId:"+gadget+",itemId:"+item+",refreshId:"+refresh+"}",GatherData.class);
    }
    private void put(int key,int gadget,int item,int refresh) {
        GameData.getGatherDataMap().put(key,row(key,gadget,item,refresh));
    }
    private EntityGadget entity(int point)throws Exception{
        var field=sun.misc.Unsafe.class.getDeclaredField("theUnsafe");field.setAccessible(true);
        var result=(EntityGadget)((sun.misc.Unsafe)field.get(null)).allocateInstance(EntityGadget.class);
        var getter=EntityGadget.class.getDeclaredField("gadgetId");getter.setAccessible(true);getter.setInt(result,GADGET);
        result.setPointType(point);return result;
    }
    private int resolve(int point,int item)throws Exception {
        return OpenWorldSpawnHelper.resolveGatherRefreshId(entity(point),item);
    }
    @Test void exactGadgetBeatsEarlierValidItemFallback()throws Exception {
        put(first,GADGET+9,ITEM,999932);put(second,GADGET,ITEM+1,999930);
        assertEquals(999900,resolve(0,ITEM));
    }
    @Test void exactPointRemainsHighestPriority()throws Exception {
        put(first,GADGET,ITEM,999932);put(second,GADGET+9,ITEM,999920);
        assertEquals(999921,resolve(second,ITEM));
    }
    @Test void firstItemFallbackRemainsWhenNoExactGadget()throws Exception {
        put(first,GADGET+8,ITEM,999932);put(second,GADGET+9,ITEM,999930);
        assertEquals(999932,resolve(0,ITEM));
    }
    @Test void invalidRefreshDoesNotMaskValidItemFallback()throws Exception {
        put(first,GADGET,ITEM,0);put(second,GADGET+9,ITEM,999930);
        assertEquals(999900,resolve(0,ITEM));
    }
    @Test void noMetadataRetainsExistingHeuristicAndNullEntityFallback()throws Exception {
        put(first,GADGET+8,ITEM+8,999932);put(second,GADGET+9,ITEM+9,999930);
        assertEquals(999921,resolve(0,101002));
        assertEquals(999932,OpenWorldSpawnHelper.resolveGatherRefreshId(null,101003));
    }
}
