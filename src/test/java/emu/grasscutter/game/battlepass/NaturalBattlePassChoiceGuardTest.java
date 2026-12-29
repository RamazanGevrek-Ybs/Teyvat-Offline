package emu.grasscutter.game.battlepass;
import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.Gson;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.ItemData;
import emu.grasscutter.game.inventory.GameItem;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
@ExtendWith(ServerResourceFixture.class)
class NaturalBattlePassChoiceGuardTest {
    static final Gson GSON=new Gson();
    @BeforeEach void requireNatural(){Assumptions.assumeTrue("1".equals(System.getenv("TEYVAT_PERMANENT_F2P")));}
    @Test void actualChoiceDoesNotExtrapolateToExistingAdjacentWeapon() {
        var map=GameData.getItemDataMap();var before=new HashMap<Integer,ItemData>();
        for(int id:new int[]{999801,999802,999803})before.put(id,map.put(id,GSON.fromJson("{\"id\":"+id+",\"itemType\":\"ITEM_WEAPON\"}",ItemData.class)));
        try{
            var chest=GSON.fromJson("""
                    {"id":999811,"itemType":"ITEM_MATERIAL","materialType":"MATERIAL_SELECTABLE_CHEST",
                     "itemUse":[{"useOp":"ITEM_USE_ADD_SELECT_ITEM","useParam":["999801,999802"]}]}
                    """,ItemData.class);
            assertEquals(List.of(999802),BattlePassSelectChestHelper.resolveItems(chest,2,1).stream().map(GameItem::getItemId).toList());
            assertTrue(BattlePassSelectChestHelper.resolveItems(chest,3,1).isEmpty());
        }finally{before.forEach((id,v)->{if(v==null)map.remove((int)id);else map.put((int)id,v);});}
    }
}
