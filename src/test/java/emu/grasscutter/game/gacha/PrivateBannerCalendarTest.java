package emu.grasscutter.game.gacha;
import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.Gson;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.config.Configuration;
import emu.grasscutter.utils.FileUtils;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.extension.ExtendWith;
import sun.misc.Unsafe;

@ExtendWith(ServerResourceFixture.class)
class PrivateBannerCalendarTest {
    @TempDir Path tmp;
    private static final Gson GSON=new Gson();
    private static final long START=1798603200L;
    private static byte[] fixture() {
        var rows=new ArrayList<Map<String,Object>>();
        rows.add(Map.of("scheduleId",1,"bannerType","STANDARD","prefabPath","Synthetic"));
        rows.add(Map.of("scheduleId",2,"bannerType","BEGINNER","prefabPath","Synthetic"));
        int id=3;
        for(int i=0;i<18;i++)for(String k:List.of("CHARACTER","WEAPON")){
            long begin=START+i*21L*86400;
            rows.add(Map.of("scheduleId",id++,"bannerType",k,"prefabPath","Synthetic",
                    "rateUpItems4",List.of(1001),"rateUpItems5",List.of(1002),
                    "beginTime",begin,"endTime",begin+21L*86400-1));
        }
        return GSON.toJson(rows).getBytes(StandardCharsets.UTF_8);
    }
    private Path write(byte[] bytes) throws Exception {
        return Files.write(tmp.resolve("private-"+UUID.randomUUID()+".json"),bytes,StandardOpenOption.CREATE_NEW);
    }
    @Test void absoluteCalendarBoundaries() throws Exception {
        var bytes=fixture();var rows=PrivateBannerCalendar.load(write(bytes),PrivateBannerCalendar.sha(bytes),false);
        assertEquals(38,rows.size());
        for(int i=0;i<18;i++){
            final long start=START+i*21L*86400;
            assertEquals(2,rows.stream().filter(b->b.getBeginTime()==start&&b.getEndTime()==start+21L*86400-1).count());
        }
    }
    @Test void startupAnchorAndActivePeriodMustMatch() throws Exception {
        byte[] bytes=fixture();Path path=write(bytes);String sha=PrivateBannerCalendar.sha(bytes);
        assertDoesNotThrow(()->PrivateBannerCalendar.requireReady(path,sha,false,""+START,START));
        assertDoesNotThrow(()->PrivateBannerCalendar.requireReady(path,sha,false,""+START,START+18*21L*86400-1));
        assertThrows(IllegalStateException.class,()->PrivateBannerCalendar.requireReady(path,sha,false,""+START,START-1));
        assertThrows(IllegalStateException.class,()->PrivateBannerCalendar.requireReady(path,sha,false,""+START,START+18*21L*86400));
        assertThrows(IllegalStateException.class,()->PrivateBannerCalendar.requireReady(path,sha,false,""+(START+1),START+1));
        assertThrows(IllegalStateException.class,()->PrivateBannerCalendar.requireReady(path,"0".repeat(64),false,""+START,START));
        assertThrows(IllegalStateException.class,()->PrivateBannerCalendar.requireReady(path,sha,false,null,START));
    }
    @Test void checksumRotationAndSymlinkRefuse() throws Exception {
        var bytes=fixture();var path=write(bytes);var sha=PrivateBannerCalendar.sha(bytes);
        assertThrows(java.io.IOException.class,()->PrivateBannerCalendar.load(path,"0".repeat(64),false));
        assertThrows(java.io.IOException.class,()->PrivateBannerCalendar.load(path,sha,true));
        var link=tmp.resolve("link");Files.createSymbolicLink(link,path);
        assertThrows(java.io.IOException.class,()->PrivateBannerCalendar.load(link,sha,false));
    }
    @Test void structuralCorruptionWithCorrectHashRefuses() throws Exception {
        var bad=new String(fixture(),StandardCharsets.UTF_8).replaceFirst("\\\"scheduleId\\\":3","\\\"scheduleId\\\":2").getBytes(StandardCharsets.UTF_8);
        assertThrows(java.io.IOException.class,()->PrivateBannerCalendar.load(write(bad),PrivateBannerCalendar.sha(bad),false));
        byte[] oversized=new byte[PrivateBannerCalendar.MAX_BYTES+1];
        assertThrows(java.io.IOException.class,()->PrivateBannerCalendar.load(write(oversized),PrivateBannerCalendar.sha(oversized),false));
    }
    @Test void pityAndCategoryGuaranteeSurviveSerializedRoundTripWithoutReset() {
        var info=new PlayerGachaInfo();
        var c=info.getEventCharacterBanner();c.setPity5(73);c.setPity4(8);c.setFailedFeaturedItemPulls(5,1);c.setFailedFeaturedItemPulls(4,1);c.setConsecutiveFeaturedLosses(2);c.setPityPool(5,1,17);c.setTotalPulls(123);
        var w=info.getEventWeaponBanner();w.setPity5(61);w.setFailedFeaturedItemPulls(5,1);w.setFailedChosenItemPulls(1);w.setWishItemId(11501);
        var restore=GSON.fromJson(GSON.toJson(info),PlayerGachaInfo.class);
        var first=GSON.fromJson("{\"bannerType\":\"CHARACTER\"}",GachaBanner.class);
        var second=GSON.fromJson("{\"bannerType\":\"CHARACTER2\"}",GachaBanner.class);
        var weapon=GSON.fromJson("{\"bannerType\":\"WEAPON\",\"rateUpItems5\":[11502,11503]}",GachaBanner.class);
        var r=restore.getBannerInfo(first);
        assertSame(r,restore.getBannerInfo(second));assertNotSame(r,restore.getBannerInfo(weapon));
        assertEquals(73,r.getPity5());assertEquals(8,r.getPity4());assertEquals(1,r.getFailedFeaturedItemPulls(5));assertEquals(1,r.getFailedFeaturedItemPulls(4));assertEquals(2,r.getConsecutiveFeaturedLosses());assertEquals(17,r.getPityPool(5,1));assertEquals(123,r.getTotalPulls());
        var wr=restore.getBannerInfo(weapon);assertEquals(61,wr.getPity5());assertEquals(1,wr.getFailedFeaturedItemPulls(5));
        assertEquals(0,weapon.reconcileEpitomizedPath(wr));assertEquals(0,wr.getFailedChosenItemPulls());assertEquals(61,wr.getPity5());assertEquals(1,wr.getFailedFeaturedItemPulls(5));
    }
}
