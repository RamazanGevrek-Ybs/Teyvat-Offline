package emu.grasscutter.game.gacha;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.Gson;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.config.Configuration;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.ItemData;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import sun.misc.Unsafe;

@ExtendWith(ServerResourceFixture.class)
class NaturalBannerActivePoolTest {
    @Test void activeCharacterAndWeaponRequiredWithCompleteItemMetadata() throws Exception {
        var f=Unsafe.class.getDeclaredField("theUnsafe");f.setAccessible(true);
        var system=(GachaSystem)((Unsafe)f.get(null)).allocateInstance(GachaSystem.class);
        var field=GachaSystem.class.getDeclaredField("gachaBanners");field.setAccessible(true);
        field.set(system,new Int2ObjectOpenHashMap<GachaBanner>());
        var rotation=Configuration.GAME_OPTIONS.bannerRotation;
        boolean was=rotation.enabled;rotation.enabled=false;
        var map=GameData.getItemDataMap();
        var before=new java.util.HashMap<Integer,ItemData>();
        try {
            for(int id:new int[]{223,190001,190004,190005,190014,190015})
                before.put(id,map.put(id,new Gson().fromJson("{\"id\":"+id+"}",ItemData.class)));
            var template="""
                {"bannerType":"%s","scheduleId":%d,"beginTime":100,"endTime":200,
                 "costItemId":223,"costItemId10":223,"rateUpItems4":[190004],"rateUpItems5":[190005],
                 "fallbackItems3":[190001],"fallbackItems4Pool1":[190014],"fallbackItems4Pool2":[190014],
                 "fallbackItems5Pool1":[190015],"fallbackItems5Pool2":[]}
                """;
            for(var type:new String[]{"CHARACTER","WEAPON"}){
                int id=type.equals("WEAPON")?900002:900001;
                var b=new Gson().fromJson(template.formatted(type,id),GachaBanner.class);
                b.onLoad();system.getGachaBanners().put(id,b);
            }
            assertDoesNotThrow(()->system.requireActiveNaturalBannerPools(100));
            assertDoesNotThrow(()->system.requireActiveNaturalBannerPools(200));
            assertThrows(IllegalStateException.class,()->system.requireActiveNaturalBannerPools(201));
            var saved=map.remove(190005);
            assertThrows(IllegalStateException.class,()->system.requireActiveNaturalBannerPools(150));
            map.put(190005,saved);system.getGachaBanners().remove(900002);
            assertThrows(IllegalStateException.class,()->system.requireActiveNaturalBannerPools(150));
        } finally {
            rotation.enabled=was;
            before.forEach((id,value)-> {if(value==null) map.remove((int)id);else map.put((int)id,value);});
        }
    }
}
