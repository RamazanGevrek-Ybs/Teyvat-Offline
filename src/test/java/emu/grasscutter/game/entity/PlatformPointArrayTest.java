package emu.grasscutter.game.entity;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.Gson;
import emu.grasscutter.data.binout.routes.ScenePointArray;
import emu.grasscutter.game.entity.gadget.platform.PointArrayRoute;
import emu.grasscutter.net.packet.PacketOpcodes;
import emu.grasscutter.net.proto.MovingPlatformTypeOuterClass.MovingPlatformType;
import emu.grasscutter.scripts.constants.EventType;
import emu.grasscutter.scripts.data.ScriptArgs;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.luaj.vm2.LuaTable;
import org.luaj.vm2.LuaValue;

class PlatformPointArrayTest {
    private static final int GADGET = 174002;

    /** Point 2 is 10 m away at 5 m/s, point 3 only turns for a second, point 4 is 5 m further. */
    private static ConfigRouteDeadlineTest.Fixture fixture() throws Exception {
        var f = new ConfigRouteDeadlineTest.Fixture(200);
        f.scene.array =
                new Gson()
                        .fromJson(
                                """
                                {"pointArrayId":41,"platformPointList":[
                                {"pointId":1,"position":{"x":0,"y":0,"z":0},"rotation":{"x":0,"y":0,"z":0},
                                 "velocity":5,"time":0,"isReachEvent":true,"arriveRange":2},
                                {"pointId":3,"position":{"x":10,"y":0,"z":0},"rotation":{"x":0,"y":180,"z":0},
                                 "velocity":0,"time":1,"isReachEvent":false,"arriveRange":2},
                                {"pointId":2,"position":{"x":10,"y":0,"z":0},"rotation":{"x":0,"y":90,"z":0},
                                 "velocity":5,"time":0,"isReachEvent":true,"arriveRange":2},
                                {"pointId":4,"position":{"x":10,"y":5,"z":0},"rotation":{"x":0,"y":0,"z":0},
                                 "velocity":5,"time":0,"isReachEvent":true,"arriveRange":2}]}
                                """,
                                ScenePointArray.class);
        return f;
    }

    private static List<ScriptArgs> arrivals(ConfigRouteDeadlineTest.Fixture f) {
        return f.scene.manager.events.stream()
                .filter(e -> e.type == EventType.EVENT_PLATFORM_ARRIVAL)
                .toList();
    }

    @Test
    void gadgetGoesThroughThePointsAndReportsThoseThatAskForIt() throws Exception {
        var f = fixture();
        assertEquals(
                0, f.lib.SetPlatformPointArray(GADGET, 41, new int[] {2, 3, 4}, new LuaTable()));
        var route = assertInstanceOf(PointArrayRoute.class, f.gadget.getRouteConfig());
        assertTrue(route.isStarted());
        var info = f.gadget.getPlatformInfo().build();
        assertEquals(
                MovingPlatformType.MovingPlatformType_MOVING_PLATFORM_ROUTE,
                info.getMovingPlatformType());
        // Where it starts, then the three points.
        assertEquals(4, info.getRoute().getRoutePointsCount());
        assertEquals(5f, info.getRoute().getRoutePoints(1).getVelocity());
        assertEquals(1f, info.getRoute().getRoutePoints(2).getTime());
        assertEquals(180f, info.getRoute().getRoutePoints(2).getRotation().getY());

        int begin = route.getStartSceneTime();
        f.scene.now = begin + 1000;
        f.polls(1);
        assertTrue(arrivals(f).isEmpty());
        assertEquals(5f, f.gadget.currentPlatformPosition().getX(), 0.01f);

        f.scene.now = begin + 2000;
        f.polls(1);
        assertEquals(1, arrivals(f).size());
        var first = arrivals(f).get(0);
        assertEquals(GADGET, first.param1);
        assertEquals(41, first.param2);
        assertEquals(2, first.param3);
        assertEquals(10f, f.gadget.getPosition().getX());
        var reached = f.reachEvents();
        assertEquals(41, reached.get(reached.size() - 1).param2);
        assertEquals(2, reached.get(reached.size() - 1).param3);

        f.scene.now = begin + 4000;
        f.polls(2);
        assertEquals(2, arrivals(f).size());
        assertEquals(4, arrivals(f).get(1).param3);
        assertFalse(route.isStarted());
        assertEquals(5f, f.gadget.getPosition().getY());
        assertEquals(
                1,
                f.scene.packets.stream()
                        .filter(p -> p.getOpcode() == PacketOpcodes.PlatformStopRouteNotify)
                        .count());
        // Someone who comes later finds it standing there, without the old way.
        assertFalse(f.gadget.getPlatformInfo().build().hasRoute());
        f.scene.now += 100000;
        f.polls(3);
        assertEquals(2, arrivals(f).size());
    }

    @Test
    void newWayRetiresTheConfigRunAndTheWayBefore() throws Exception {
        var f = fixture();
        assertTrue(f.gadget.startPlatform());
        var tasks = f.ids();
        assertFalse(tasks.isEmpty());
        f.scene.packets.clear();
        f.scene.manager.events.clear();
        assertEquals(0, f.lib.SetPlatformPointArray(GADGET, 41, new int[] {2}, new LuaTable()));
        for (int id : tasks) assertNull(f.scene.scheduler.getTask(id));
        assertTrue(
                f.scene.packets.stream()
                        .anyMatch(p -> p.getOpcode() == PacketOpcodes.PlatformChangeRouteNotify));
        var old = (PointArrayRoute) f.gadget.getRouteConfig();

        // Half way it is sent back: it turns where it is, and point 2 is never reached.
        f.scene.now = old.getStartSceneTime() + 1000;
        assertEquals(0, f.lib.SetPlatformPointArray(GADGET, 41, new int[] {1}, new LuaTable()));
        var back = (PointArrayRoute) f.gadget.getRouteConfig();
        assertEquals(1000, back.arrivalMillis(0));
        f.scene.now += 10000;
        f.polls(5);
        assertEquals(1, arrivals(f).size());
        assertEquals(1, arrivals(f).get(0).param3);
    }

    @Test
    void stoppedGadgetStaysWhereItIsAndGoesOn() throws Exception {
        var f = fixture();
        f.lib.SetPlatformPointArray(GADGET, 41, new int[] {2}, new LuaTable());
        assertEquals(41, f.lib.GetPlatformPointArray(GADGET).get(1).toint());
        f.scene.now = f.gadget.getRouteConfig().getStartSceneTime() + 1000;
        assertTrue(f.gadget.stopPlatform());
        assertEquals(5f, f.gadget.getPosition().getX(), 0.01f);
        assertEquals(0, f.lib.GetPlatformPointArray(GADGET).get(1).toint());
        f.scene.now += 60000;
        f.polls(3);
        assertTrue(arrivals(f).isEmpty());

        assertTrue(f.gadget.startPlatform());
        f.scene.now = f.gadget.getRouteConfig().getStartSceneTime() + 1000;
        f.polls(1);
        assertEquals(1, arrivals(f).size());
    }

    @Test
    void loopStartsAgain() throws Exception {
        var f = fixture();
        var options = new LuaTable();
        options.set("route_type", LuaValue.valueOf(2));
        f.lib.SetPlatformPointArray(GADGET, 41, new int[] {1, 2}, options);
        int begin = f.gadget.getRouteConfig().getStartSceneTime();
        f.scene.now = begin + 6000;
        f.polls(1);
        assertEquals(List.of(1, 2, 1, 2), arrivals(f).stream().map(a -> a.param3).toList());
        assertTrue(f.gadget.getRouteConfig().isStarted());
    }

    @Test
    void unknownArrayOrPointLeavesTheGadgetAlone() throws Exception {
        var f = fixture();
        var before = f.gadget.getRouteConfig();
        assertEquals(3, f.lib.SetPlatformPointArray(GADGET, 42, new int[] {1}, new LuaTable()));
        assertEquals(4, f.lib.SetPlatformPointArray(GADGET, 41, new int[] {9}, new LuaTable()));
        assertSame(before, f.gadget.getRouteConfig());
        assertEquals(0f, f.gadget.getPosition().getX());
    }
}
