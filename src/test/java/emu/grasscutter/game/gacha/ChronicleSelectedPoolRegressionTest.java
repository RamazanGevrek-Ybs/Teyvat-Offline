package emu.grasscutter.game.gacha;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.Gson;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.server.game.GameServer;
import java.lang.reflect.Method;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import sun.misc.Unsafe;

/** A selected Chronicle path must constrain the five-star item category and guarantee. */
@ExtendWith(ServerResourceFixture.class)
class ChronicleSelectedPoolRegressionTest {
    private static final class FixedRollSystem extends GachaSystem {
        boolean lose;
        FixedRollSystem(GameServer server) { super(server); }
        @Override public int randomRange(int min, int max) { return lose ? max : min; }
    }

    private static FixedRollSystem system(boolean lose) throws Exception {
        var f = Unsafe.class.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        var system = (FixedRollSystem) ((Unsafe) f.get(null)).allocateInstance(FixedRollSystem.class);
        system.lose = lose;
        return system;
    }

    private static GachaBanner banner() {
        var banner = new Gson().fromJson("""
                {"scheduleId":6666,"bannerType":"CHRONICLE","prefabPath":"test",
                 "rateUpItems5":[1003,4125,11501,14501],"eventChance5":50}
                """, GachaBanner.class);
        banner.onLoad();
        return banner;
    }

    private static int pull(FixedRollSystem system, GachaBanner banner, PlayerGachaBannerInfo info) throws Exception {
        Method m = GachaSystem.class.getDeclaredMethod("doRarePull", int[].class, int[].class,
                int[].class, int.class, GachaBanner.class, PlayerGachaBannerInfo.class);
        m.setAccessible(true);
        Object result = m.invoke(system, banner.getRateUpItems5(), banner.getFallbackItems5Pool1(),
                banner.getFallbackItems5Pool2(), 5, banner, info);
        Method item = result.getClass().getDeclaredMethod("itemId");
        item.setAccessible(true);
        return (int) item.invoke(result);
    }

    @Test void selectedCharacterWinIsTheChosenCharacter() throws Exception {
        var info = new PlayerGachaBannerInfo(); info.setWishItemId(4125);
        assertEquals(4125, pull(system(false), banner(), info));
        assertEquals(0, info.getFailedChosenItemPulls());
    }

    @Test void lossStaysInCharacterPoolThenGuaranteeResets() throws Exception {
        var info = new PlayerGachaBannerInfo(); info.setWishItemId(4125);
        var banner = banner();
        assertEquals(1003, pull(system(true), banner, info));
        assertEquals(1, info.getFailedChosenItemPulls());
        assertEquals(4125, pull(system(true), banner, info));
        assertEquals(0, info.getFailedChosenItemPulls());
    }

    @Test void weaponLossStaysInDisplayedWeaponPoolThenGuaranteeResets() throws Exception {
        var info = new PlayerGachaBannerInfo(); info.setWishItemId(11501);
        var banner = banner();
        assertEquals(14501, pull(system(true), banner, info));
        assertEquals(1, info.getFailedChosenItemPulls());
        assertEquals(11501, pull(system(true), banner, info));
        assertEquals(0, info.getFailedChosenItemPulls());
    }
}
