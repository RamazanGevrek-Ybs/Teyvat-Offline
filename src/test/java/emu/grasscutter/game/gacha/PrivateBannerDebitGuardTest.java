package emu.grasscutter.game.gacha;
import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.Gson;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.config.Configuration;
import emu.grasscutter.data.common.ItemParamData;
import emu.grasscutter.game.inventory.Inventory;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.net.packet.BasePacket;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import sun.misc.Unsafe;
@ExtendWith(ServerResourceFixture.class)
class PrivateBannerDebitGuardTest {
    static final class CounterInventory extends Inventory {
        int payCalls=0;
        CounterInventory(Player p){super(p);}
        @Override public boolean payItem(ItemParamData item){payCalls++;return false;}
    }
    static final class FixturePlayer extends Player {
        final CounterInventory counter=new CounterInventory(this);
        int sent;
        @Override public Inventory getInventory(){return counter;}
        @Override public void sendPacket(BasePacket p){sent++;}
    }
    @Test void missingItemDataRejectsBeforeDebitOrPityMutation() throws Exception {
        Assumptions.assumeTrue(System.getenv("TEYVAT_PRIVATE_BANNER_SHA256")!=null);
        var f=Unsafe.class.getDeclaredField("theUnsafe");f.setAccessible(true);
        var system=(GachaSystem)((Unsafe)f.get(null)).allocateInstance(GachaSystem.class);
        var field=GachaSystem.class.getDeclaredField("gachaBanners");field.setAccessible(true);field.set(system,new Int2ObjectOpenHashMap<GachaBanner>());
        var banner=new Gson().fromJson("{\"bannerType\":\"CHARACTER\",\"scheduleId\":900001,\"beginTime\":1,\"endTime\":2147483646,\"rateUpItems4\":[199998],\"rateUpItems5\":[199999]}",GachaBanner.class);
        banner.onLoad();system.getGachaBanners().put(900001,banner);
        var p=new FixturePlayer();var state=p.getGachaInfo().getEventCharacterBanner();state.setPity5(27);state.setFailedFeaturedItemPulls(5,1);
        var rotation=Configuration.GAME_OPTIONS.bannerRotation;boolean old=rotation.enabled;rotation.enabled=false;
        try {system.doPulls(p,900001,1);} finally {rotation.enabled=old;}
        assertEquals(0,p.counter.payCalls);assertEquals(27,state.getPity5());assertEquals(1,state.getFailedFeaturedItemPulls(5));assertEquals(0,state.getTotalPulls());assertEquals(1,p.sent);
    }
    @Test void completeSyntheticPoolsReachExistingPaymentBoundary() throws Exception {
        Assumptions.assumeTrue(System.getenv("TEYVAT_PRIVATE_BANNER_SHA256")!=null);
        var f=Unsafe.class.getDeclaredField("theUnsafe");f.setAccessible(true);
        var system=(GachaSystem)((Unsafe)f.get(null)).allocateInstance(GachaSystem.class);
        var field=GachaSystem.class.getDeclaredField("gachaBanners");field.setAccessible(true);field.set(system,new Int2ObjectOpenHashMap<GachaBanner>());
        var banner=new Gson().fromJson("""
            {"bannerType":"CHARACTER","scheduleId":900002,"beginTime":1,"endTime":2147483646,
             "costItemId":223,"rateUpItems4":[190004],"rateUpItems5":[190005],
             "fallbackItems3":[190001],"fallbackItems4Pool1":[190014],"fallbackItems4Pool2":[],
             "fallbackItems5Pool1":[190015],"fallbackItems5Pool2":[]}
            """,GachaBanner.class);
        banner.onLoad();system.getGachaBanners().put(900002,banner);
        var map=emu.grasscutter.data.GameData.getItemDataMap();
        var before=new java.util.HashMap<Integer,emu.grasscutter.data.excels.ItemData>();
        for(int id:new int[]{223,190004,190005,190001,190014,190015}){
            before.put(id,map.put(id,new Gson().fromJson("{\"id\":"+id+"}",emu.grasscutter.data.excels.ItemData.class)));
        }
        var p=new FixturePlayer();var state=p.getGachaInfo().getEventCharacterBanner();state.setPity5(27);state.setFailedFeaturedItemPulls(5,1);
        var rotation=Configuration.GAME_OPTIONS.bannerRotation;boolean old=rotation.enabled;rotation.enabled=false;
        try {
            system.doPulls(p,900002,1);
            assertEquals(1,p.counter.payCalls); // Counter refuses actual payment; no paid pull.
            assertEquals(27,state.getPity5());assertEquals(1,state.getFailedFeaturedItemPulls(5));
            assertEquals(0,state.getTotalPulls());assertEquals(1,p.sent);
        } finally {
            rotation.enabled=old;
            before.forEach((id,value)->{if(value==null)map.remove((int)id);else map.put((int)id,value);});
        }
    }
}
