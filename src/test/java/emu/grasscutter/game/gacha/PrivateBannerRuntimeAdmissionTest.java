package emu.grasscutter.game.gacha;
import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.config.Configuration;
import emu.grasscutter.utils.FileUtils;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.nio.file.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import sun.misc.Unsafe;
@ExtendWith(ServerResourceFixture.class)
class PrivateBannerRuntimeAdmissionTest {
    @Test void actualGachaLoadUsesPrivateTableAndKeepsOnInvalidReload() throws Exception {
        String pin=System.getenv("TEYVAT_PRIVATE_BANNER_SHA256");
        Assumptions.assumeTrue(pin!=null && pin.matches("[a-f0-9]{64}"));
        var path=FileUtils.getDataUserPath("Banners.private.json");
        assertTrue(Files.isRegularFile(path));
        var f=Unsafe.class.getDeclaredField("theUnsafe");f.setAccessible(true);
        var system=(GachaSystem)((Unsafe)f.get(null)).allocateInstance(GachaSystem.class);
        var field=GachaSystem.class.getDeclaredField("gachaBanners");field.setAccessible(true);field.set(system,new Int2ObjectOpenHashMap<GachaBanner>());
        var rotation=Configuration.GAME_OPTIONS.bannerRotation;boolean old=rotation.enabled;rotation.enabled=false;
        try {
            system.load();
            assertEquals(40,system.getGachaBanners().size());
            var saved=Files.readAllBytes(path);
            try {
                Files.writeString(path,"[]",StandardOpenOption.TRUNCATE_EXISTING);
                system.load();
                assertEquals(40,system.getGachaBanners().size());
            } finally {Files.write(path,saved,StandardOpenOption.TRUNCATE_EXISTING);}
        } finally {rotation.enabled=old;}
    }
}
