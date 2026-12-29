package emu.grasscutter.game.entity;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.Gson;
import emu.grasscutter.data.binout.routes.ScenePointArray;
import emu.grasscutter.game.entity.gadget.platform.PointArrayRoute;
import emu.grasscutter.game.world.Position;
import emu.grasscutter.scripts.data.SceneGadget;
import org.junit.jupiter.api.Test;
import org.luaj.vm2.LuaTable;

/** Real ScriptLib point-array command with upstream's constructor-free platform fixture. */
final class PlatformPointArrayInitialRouteTest {
    private static final int GADGET=174002;
    private static ConfigRouteDeadlineTest.Fixture fixture() throws Exception {
        var f=new ConfigRouteDeadlineTest.Fixture(200);
        f.scene.array=new Gson().fromJson(
                "{\"pointArrayId\":41,\"platformPointList\":[{\"pointId\":2,\"position\":{\"x\":8,\"y\":4,\"z\":5},\"velocity\":5,\"isReachEvent\":true}]}",
                ScenePointArray.class);
        f.gadget.getPosition().set(3,4,5);
        var meta=new SceneGadget();
        meta.is_use_point_array=true;
        // start_route defaults to true on authored point-array placeholders.
        assertTrue(meta.start_route);
        var placeholder=new PointArrayRoute(meta);
        assertTrue(placeholder.isStarted());
        assertTrue(placeholder.getPoints().isEmpty());
        f.gadget.setRouteConfig(placeholder);
        return f;
    }
    @Test void emptyStartedPlaceholderUsesExactExistingPositionClone() throws Exception {
        var f=fixture();
        var pos=f.gadget.currentPlatformPosition();
        assertNotNull(pos);
        assertEquals(3, pos.getX());
        assertEquals(4, pos.getY());
        assertEquals(5, pos.getZ());
        assertNotSame(f.gadget.getPosition(),pos);
        pos.set(99,99,99);
        assertEquals(3,f.gadget.getPosition().getX());
    }
    @Test void realScriptCommandFirstVelocityLegUsesExistingPosition() throws Exception {
        var f=fixture();
        assertEquals(0,f.lib.SetPlatformPointArray(GADGET,41,new int[]{2},new LuaTable()));
        var route=assertInstanceOf(PointArrayRoute.class,f.gadget.getRouteConfig());
        assertEquals(1000,route.arrivalMillis(0));
        var info=f.gadget.getPlatformInfo().build();
        assertEquals(3,info.getRoute().getRoutePoints(0).getPosition().getX());
        assertEquals(4,info.getRoute().getRoutePoints(0).getPosition().getY());
        assertEquals(5,info.getRoute().getRoutePoints(0).getPosition().getZ());
        f.scene.now=route.getStartSceneTime()+500;
        assertEquals(5.5f,f.gadget.currentPlatformPosition().getX(),0.001);
        assertEquals(3,f.gadget.getPosition().getX());
    }
    @Test void noAuthoritativePositionRejectsWithoutRouteMutationOrPackets() throws Exception {
        var f=fixture();
        var old=f.gadget.getRouteConfig();
        ConfigRouteDeadlineTest.field(f.gadget,"position",null);
        assertNull(f.gadget.currentPlatformPosition());
        assertEquals(4,f.lib.SetPlatformPointArray(GADGET,41,new int[]{2},new LuaTable()));
        assertSame(old,f.gadget.getRouteConfig());
        assertTrue(f.scene.packets.isEmpty());
        assertTrue(f.scene.manager.events.isEmpty());
    }
    @Test void nonmovingPlaceholderUsesSameExistingPosition() throws Exception {
        var f=fixture();
        f.gadget.getRouteConfig().setStarted(false);
        assertEquals(3,f.gadget.currentPlatformPosition().getX());
        assertEquals(4,f.gadget.currentPlatformPosition().getY());
        assertEquals(5,f.gadget.currentPlatformPosition().getZ());
    }
}
