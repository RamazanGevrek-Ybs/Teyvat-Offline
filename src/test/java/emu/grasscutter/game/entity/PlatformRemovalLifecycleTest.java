package emu.grasscutter.game.entity;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.Gson;
import emu.grasscutter.Grasscutter;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.config.Configuration;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.binout.routes.*;
import emu.grasscutter.data.excels.GadgetData;
import emu.grasscutter.game.entity.gadget.platform.*;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.SceneType;
import emu.grasscutter.game.world.*;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.packet.PacketOpcodes;
import emu.grasscutter.net.proto.SceneEntityInfoOuterClass.SceneEntityInfo;
import emu.grasscutter.net.proto.SceneGadgetInfoOuterClass.SceneGadgetInfo;
import emu.grasscutter.scripts.SceneScriptManager;
import emu.grasscutter.scripts.constants.EventType;
import emu.grasscutter.scripts.data.*;
import emu.grasscutter.server.scheduler.ServerTask;
import emu.grasscutter.utils.JsonUtils;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

/** Actual route start/removal/scheduler, procedural route, real Scene.removeEntity.
 * Lua dispatch and network sends recorded, not executed. No actual map assets. */
@ExtendWith(ServerResourceFixture.class)
final class PlatformRemovalLifecycleTest {
    static final int GROUP=992801, CONFIG=1001, GADGET=992802, ROUTE=992803, ARRAY=992804;
    boolean oldScripts;int oldRate; GadgetData oldData;S scene;EntityGadget gadget;
    static final class S extends Scene {
        int now=100000;
        final Route route=new Route();
        final List<ScriptArgs> events=new ArrayList<>();final List<BasePacket> packets=new ArrayList<>();
        final SceneScriptManager manager;
        S(Player p){
            super(TestWorld.create(p),TestWorld.sceneData(992805,SceneType.SCENE_WORLD));
            manager=new SceneScriptManager(this){
                @Override public Future<?> callEvent(ScriptArgs e){events.add(e);return CompletableFuture.completedFuture(null);}
            };
            RoutePoint[] points=new RoutePoint[3];
            for(int i=0;i<3;i++){points[i]=new RoutePoint();points[i].setPos(new Position(2*(i+1),0,0));points[i].setTargetVelocity(2);}
            points[2].setHasReachEvent(true);route.setPoints(points);
        }
        @Override public int getSceneTime(){return now;}
        @Override public SceneScriptManager getScriptManager(){return manager;}
        @Override public Route getSceneRouteById(int id){return id==ROUTE?route:null;}
        @Override public void broadcastPacket(BasePacket p){packets.add(p);}
        EntityGadget gadget(){
            EntityGadget g=new EntityGadget(this,GADGET,new Position(),new Position()){
                @Override public SceneEntityInfo toProto(){
                    return SceneEntityInfo.newBuilder().setEntityId(getId()).setGadget(
                        SceneGadgetInfo.newBuilder().setPlatform(getPlatformInfo())).build();
                }
            };
            var meta=new SceneGadget();meta.config_id=CONFIG;meta.gadget_id=GADGET;meta.route_id=ROUTE;meta.start_route=false;meta.rot=new Position();g.setMetaGadget(meta);
            g.setGroupId(GROUP);g.setConfigId(CONFIG);g.setRouteConfig(new ConfigRoute(meta));
            getEntities().put(g.getId(),g);return g;
        }
    }
    @BeforeEach void setup(){
        oldScripts=Grasscutter.getConfig().server.game.enableScriptInBigWorld;
        Grasscutter.getConfig().server.game.enableScriptInBigWorld=false;
        oldRate=Configuration.GAME_INFO.tickRateMs;Configuration.GAME_INFO.tickRateMs=200;
        oldData=GameData.getGadgetDataMap().put(GADGET,JsonUtils.decode("{id:"+GADGET+",type:'Gadget'}",GadgetData.class));
        Player p=new Player();p.setUid(992811);scene=new S(p);p.setScene(scene);gadget=scene.gadget();
    }
    @AfterEach void restore(){
        Grasscutter.getConfig().server.game.enableScriptInBigWorld=oldScripts;Configuration.GAME_INFO.tickRateMs=oldRate;
        if(oldData==null)GameData.getGadgetDataMap().remove(GADGET);else GameData.getGadgetDataMap().put(GADGET,oldData);
    }
    List<ScriptArgs> arrivals(){return scene.events.stream().filter(e->e.type==EventType.EVENT_PLATFORM_ARRIVAL).toList();}
    void tick(int n){for(int i=0;i<n;i++)scene.getScheduler().runTasks();}
    void remove(){scene.removeEntity(gadget);assertNull(scene.getEntityById(gadget.getId()));}
    List<ServerTask> configuredTasks(ConfigRoute r){return r.getScheduledIndexes().stream().map(scene.getScheduler()::getTask).toList();}
    @Test void ordinaryRemovedActorCannotPublishArrivalIntoReplacementGroup() {
        assertTrue(gadget.startPlatform());var r=(ConfigRoute)gadget.getRouteConfig();
        var tasks=configuredTasks(r);var ids=List.copyOf(r.getScheduledIndexes());var originalPos=gadget.getPosition().clone();
        remove();var replacement=scene.gadget();int before=scene.events.size();int packetCount=scene.packets.size();
        scene.now=r.getStartSceneTime()+60000;tasks.forEach(ServerTask::run);tick(5);
        assertAll(()->assertTrue(arrivals().isEmpty()),()->assertEquals(before,scene.events.size()),
            ()->assertEquals(packetCount,scene.packets.size()),()->assertEquals(originalPos.getX(),gadget.getPosition().getX()),
            ()->assertFalse(r.isStarted()),()->assertFalse(r.isActive()),()->assertTrue(r.getScheduledIndexes().isEmpty()),
            ()->ids.forEach(id->assertNull(scene.getScheduler().getTask(id))),
            ()->assertSame(replacement,scene.getEntityByConfigId(CONFIG,GROUP)));
        assertTrue(replacement.startPlatform());scene.now=replacement.getRouteConfig().getStartSceneTime()+10000;tick(5);
        assertEquals(1,arrivals().size());assertEquals(CONFIG,arrivals().getFirst().param1);assertEquals(ROUTE,arrivals().getFirst().param2);
    }
    @Test void normalStillPresentPlatformCompletesOnlyThroughRealRouteClock() {
        assertTrue(gadget.startPlatform());var r=(ConfigRoute)gadget.getRouteConfig();scene.now=r.getStartSceneTime()+1000;tick(5);assertTrue(arrivals().isEmpty());
        scene.now=r.getStartSceneTime()+10000;tick(5);assertEquals(1,arrivals().size());assertEquals(2,arrivals().getFirst().param3);
    }
    @Test void removedPointArrayDoesNotEmitReachOrStopPacket() {
        var p=new Gson().fromJson("{pointId:9,position:{x:10,y:0,z:0},rotation:{x:0,y:0,z:0},velocity:5,time:0,isReachEvent:true}",ScenePointArray.Point.class);
        var r=new PointArrayRoute(ARRAY,List.of(p),0,true,new Position(),new Position());gadget.startPointArray(r);
        remove();int packets=scene.packets.size(),events=scene.events.size();scene.now=r.getStartSceneTime()+10000;tick(5);
        assertAll(()->assertFalse(r.isStarted()),()->assertFalse(r.isActive()),()->assertTrue(arrivals().isEmpty()),
            ()->assertEquals(events,scene.events.size()),()->assertEquals(packets,scene.packets.size()),()->assertEquals(0f,gadget.getPosition().getX()));
    }
    @Test void legacySpeedLevelCallbackRetainedBeforeRemovalCannotAdvance() {
        scene.route.getPoints()[1].setTargetVelocity(0);
        assertTrue(gadget.startPlatform());var r=(ConfigRoute)gadget.getRouteConfig();
        var tasks=configuredTasks(r);var ids=List.copyOf(r.getScheduledIndexes());remove();
        int events=scene.events.size(),packets=scene.packets.size();scene.now+=60000;
        tasks.forEach(ServerTask::run);tick(5);
        assertAll(()->assertFalse(r.isStarted()),()->assertFalse(r.isActive()),()->assertTrue(arrivals().isEmpty()),
            ()->assertEquals(events,scene.events.size()),()->assertEquals(packets,scene.packets.size()),()->assertEquals(0f,gadget.getPosition().getX()),
            ()->ids.forEach(id->assertNull(scene.getScheduler().getTask(id))));
    }
}
