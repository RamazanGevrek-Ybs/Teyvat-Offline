package emu.grasscutter.game.entity;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.Gson;
import emu.grasscutter.data.binout.routes.ScenePointArray;
import emu.grasscutter.game.entity.gadget.platform.ConfigRoute;
import emu.grasscutter.game.entity.gadget.platform.PointArrayRoute;
import emu.grasscutter.net.packet.PacketOpcodes;
import emu.grasscutter.net.proto.PlatformChangeRouteNotifyOuterClass.PlatformChangeRouteNotify;
import emu.grasscutter.net.proto.MovingPlatformTypeOuterClass.MovingPlatformType;
import emu.grasscutter.scripts.constants.EventType;
import emu.grasscutter.server.scheduler.ServerTask;
import org.junit.jupiter.api.Test;
import org.luaj.vm2.LuaTable;

/** Actual ScriptLib, EntityGadget, native route packet and scheduler; fixture positions are synthetic. */
class ConfigRouteSwitchPublicationTest {
    static final int GADGET=174002, OLD=300300282, NEXT=300300283;
    static PlatformChangeRouteNotify lastChange(ConfigRouteDeadlineTest.Fixture f) throws Exception {
        var changes=f.scene.packets.stream().filter(p->p.getOpcode()==PacketOpcodes.PlatformChangeRouteNotify).toList();
        assertFalse(changes.isEmpty(),"route change must actually be published");
        return PlatformChangeRouteNotify.parseFrom(changes.getLast().getData());
    }
    @Test void activeConfigSwitchPublishesAPausedNewRouteAndRetiresOldCallbacks() throws Exception {
        var f=new ConfigRouteDeadlineTest.Fixture(200);
        assertTrue(f.gadget.startPlatform());
        assertTrue(f.config.isStarted());assertTrue(f.config.isActive());
        var oldTasks=f.tasks();var oldIds=f.ids();
        int events=f.scene.manager.events.size();
        f.scene.now=100500;f.scene.packets.clear();
        assertEquals(0,f.lib.SetPlatformRouteId(GADGET,NEXT));
        var info=lastChange(f).getPlatform();
        assertEquals(NEXT,info.getRouteId());assertEquals(0,info.getStartIndex());
        assertFalse(info.getIsStarted(),"new path has not received StartPlatform");
        assertFalse(info.getIsActive(),"new dormant path must not advertise active old movement");
        assertEquals(f.scene.now,info.getStopSceneTime(),"stop uses the observed scene clock");
        assertFalse(f.config.isActive());assertFalse(f.config.isStarted());
        assertEquals(events,f.scene.manager.events.size(),"route change must not fake an arrival");
        assertTrue(f.config.getScheduledIndexes().isEmpty());
        for(int id:oldIds)assertNull(f.scene.scheduler.getTask(id));
        f.scene.now+=60000;oldTasks.forEach(ServerTask::run);f.polls(1);
        assertEquals(events,f.scene.manager.events.size());assertEquals(0,f.config.getStartIndex());
        // Native StartPlatform must still schedule the new route and reach it by actual deadlines.
        assertEquals(0,f.lib.StartPlatform(GADGET));assertTrue(f.config.isStarted());assertTrue(f.config.isActive());
        int newOrigin=f.config.getStartSceneTime();f.scene.now=newOrigin+10000;f.polls(5);
        var arrivals=f.scene.manager.events.stream().filter(e->e.type==EventType.EVENT_PLATFORM_ARRIVAL).toList();
        assertEquals(1,arrivals.size());assertEquals(NEXT,arrivals.getFirst().param2);assertEquals(2,arrivals.getFirst().param3);
        assertFalse(f.config.isStarted());assertFalse(f.config.isActive());
    }
    @Test void sameConfiguredRouteWhileRunningRemainsANoOp() throws Exception {
        var f=new ConfigRouteDeadlineTest.Fixture(200);assertTrue(f.gadget.startPlatform());
        var ids=f.ids();var packets=f.scene.packets.size();var start=f.config.getStartSceneTime();
        assertEquals(0,f.lib.SetPlatformRouteId(GADGET,OLD));
        assertEquals(ids,f.ids());assertEquals(packets,f.scene.packets.size());assertEquals(start,f.config.getStartSceneTime());
        assertTrue(f.config.isStarted());assertTrue(f.config.isActive());
    }
    @Test void pointArrayToSameAuthoredConfigIdStillPublishesTheChangeAndKeepsPosition() throws Exception {
        var f=new ConfigRouteDeadlineTest.Fixture(200);
        f.scene.array=new Gson().fromJson("""
        {"pointArrayId":41,"platformPointList":[{"pointId":2,"position":{"x":10,"y":0,"z":0},
        "rotation":{"x":0,"y":0,"z":0},"velocity":5,"time":0,"isReachEvent":true,"arriveRange":2}]}
        """,ScenePointArray.class);
        assertEquals(0,f.lib.SetPlatformPointArray(GADGET,41,new int[]{2},new LuaTable()));
        var array=assertInstanceOf(PointArrayRoute.class,f.gadget.getRouteConfig());
        f.scene.now=array.getStartSceneTime()+1000;
        assertEquals(5f,f.gadget.currentPlatformPosition().getX(),0.01f);
        f.scene.packets.clear();int events=f.scene.manager.events.size();
        assertEquals(0,f.lib.SetPlatformRouteId(GADGET,OLD));
        var replacement=assertInstanceOf(ConfigRoute.class,f.gadget.getRouteConfig());
        var info=lastChange(f).getPlatform();
        assertEquals(MovingPlatformType.MovingPlatformType_MOVING_PLATFORM_USE_CONFIG,info.getMovingPlatformType());
        assertEquals(OLD,info.getRouteId());assertFalse(info.getIsActive());assertFalse(info.getIsStarted());
        assertFalse(array.isStarted(),"old point array must not remain active after switch");
        assertEquals(5f,f.gadget.getPosition().getX(),0.01f);
        assertEquals(f.scene.now,info.getStopSceneTime());
        f.scene.now+=60000;f.polls(5);assertEquals(events,f.scene.manager.events.size());
        assertFalse(replacement.isStarted());assertEquals(0,replacement.getStartIndex());
    }
    @Test void missingGadgetMetadataRejectsConversionWithoutPartialMutation() throws Exception {
        var f=new ConfigRouteDeadlineTest.Fixture(200);
        f.gadget.setMetaGadget(null);f.gadget.setRouteConfig(null);
        assertNotEquals(0,f.lib.SetPlatformRouteId(GADGET,NEXT));
        assertNull(f.gadget.getRouteConfig());assertTrue(f.scene.packets.isEmpty());
    }
    @Test void switchFromDormantConfigDoesNotStartOrCreditAnything() throws Exception {
        var f=new ConfigRouteDeadlineTest.Fixture(200);
        assertEquals(0,f.lib.SetPlatformRouteId(GADGET,NEXT));
        var info=lastChange(f).getPlatform();
        assertFalse(info.getIsStarted());assertFalse(info.getIsActive());
        assertEquals(f.scene.now,info.getStopSceneTime());
        assertEquals(0,info.getStartIndex());assertTrue(f.scene.manager.events.isEmpty());
        assertTrue(f.config.getScheduledIndexes().isEmpty());
    }
}
